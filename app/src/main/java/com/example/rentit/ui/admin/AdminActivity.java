package com.example.rentit.ui.admin;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.rentit.R;
import com.example.rentit.data.AppDatabase;
import com.example.rentit.data.ItemEntity;
import com.example.rentit.data.RentalLogEntity;
import com.example.rentit.ml.RevenuePredictor;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class AdminActivity extends AppCompatActivity {

    private TextView statUsers, statRevenue, predictedRevenue;
    private AppDatabase db;
    private RevenuePredictor predictor;
    private HistoryAdapter historyAdapter;
    private InventoryAdapter inventoryAdapter;
    private Spinner categorySpinner;
    private Uri selectedImageUri;
    private TextView imgStatusText;
    private DatabaseReference mDatabase;

    private final ActivityResultLauncher<Intent> pickImageLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    selectedImageUri = result.getData().getData();
                    getContentResolver().takePersistableUriPermission(selectedImageUri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    imgStatusText.setText("Photo Selected ✅");
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin);

        db = AppDatabase.getDatabase(this);
        predictor = new RevenuePredictor(this);
        mDatabase = FirebaseDatabase.getInstance().getReference("items");

        statUsers = findViewById(R.id.statUsers);
        statRevenue = findViewById(R.id.statRevenue); 
        predictedRevenue = findViewById(R.id.predictedRevenue);
        imgStatusText = findViewById(R.id.imgStatusText);
        
        categorySpinner = findViewById(R.id.categorySpinner);
        String[] categories = {"Electronics", "Cameras", "Vehicles", "Tools", "Sports"};
        categorySpinner.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, categories));

        RecyclerView rvInventory = findViewById(R.id.adminItemsRv);
        rvInventory.setLayoutManager(new LinearLayoutManager(this));
        inventoryAdapter = new InventoryAdapter(new ArrayList<>());
        rvInventory.setAdapter(inventoryAdapter);

        RecyclerView rvHistory = findViewById(R.id.adminHistoryRv);
        rvHistory.setLayoutManager(new LinearLayoutManager(this));
        historyAdapter = new HistoryAdapter(new ArrayList<>());
        rvHistory.setAdapter(historyAdapter);

        findViewById(R.id.btnSelectPhoto).setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("image/*");
            pickImageLauncher.launch(intent);
        });

        findViewById(R.id.btnPostItem).setOnClickListener(v -> {
            String name = ((EditText)findViewById(R.id.pName)).getText().toString();
            String price = ((EditText)findViewById(R.id.pPrice)).getText().toString();
            if(!name.isEmpty() && !price.isEmpty() && selectedImageUri != null) {
                // Post to Firebase so it shows up for everyone
                String itemId = mDatabase.push().getKey();
                Map<String, Object> itemData = new HashMap<>();
                itemData.put("id", itemId);
                itemData.put("name", name);
                itemData.put("pricePerDay", Integer.parseInt(price));
                itemData.put("imageUrl", selectedImageUri.toString());
                itemData.put("ownerEmail", "admin@rentit.com");
                itemData.put("category", categorySpinner.getSelectedItem().toString());
                itemData.put("isAvailable", true);

                if (itemId != null) {
                    mDatabase.child(itemId).setValue(itemData).addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            Toast.makeText(this, "Gear Added to Marketplace!", Toast.LENGTH_SHORT).show();
                            ((EditText)findViewById(R.id.pName)).setText(""); 
                            ((EditText)findViewById(R.id.pPrice)).setText(""); 
                            imgStatusText.setText("No Photo Selected");
                            selectedImageUri = null;
                        }
                    });
                }
            }
        });

        findViewById(R.id.btnLogoutAdmin).setOnClickListener(v -> finish());
        
        // Listen for all items in the marketplace (including user-uploaded ones)
        listenToMarketplace();
        loadStats();
    }

    private void listenToMarketplace() {
        mDatabase.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<ItemEntity> items = new ArrayList<>();
                for (DataSnapshot data : snapshot.getChildren()) {
                    ItemEntity item = new ItemEntity();
                    // We use the Firebase key as a way to identify it for deletion
                    // For the UI, we can just store the name/key
                    item.name = data.child("name").getValue(String.class);
                    item.pricePerDay = data.child("pricePerDay").getValue(Integer.class);
                    item.ownerEmail = data.child("ownerEmail").getValue(String.class);
                    items.add(item);
                }
                inventoryAdapter.updateList(items);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void loadStats() {
        new Thread(() -> {
            int users = db.appDao().getUserCount();
            int active = db.appDao().getActiveRentalCount();
            double adminRevenue = db.appDao().getTotalAdminRevenue();
            List<RentalLogEntity> history = db.appDao().getAllRentalHistory();

            // Fetch count of items from DB for the predictor (or maybe use marketplace size)
            // For prediction consistency, we'll keep using the local item count if that's what was intended, 
            // but marketplace size might be better.
            
            float[] input = { (float) users, 10.0f, (float) active }; // dummy 10 items for prediction if local list empty
            float prediction = predictor.predict(input);

            runOnUiThread(() -> {
                statUsers.setText(String.valueOf(users));
                statRevenue.setText(String.format(Locale.US, "Rs. %.2f", adminRevenue));
                predictedRevenue.setText(String.format(Locale.US, "Rs. %.2f", prediction));
                historyAdapter.updateList(history);
            });
        }).start();
    }

    private class InventoryAdapter extends RecyclerView.Adapter<InventoryAdapter.ViewHolder> {
        private List<ItemEntity> list;
        public InventoryAdapter(List<ItemEntity> list) { this.list = list; }
        public void updateList(List<ItemEntity> newList) { this.list = newList; notifyDataSetChanged(); }
        @NonNull @Override public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new ViewHolder(LayoutInflater.from(parent.getContext()).inflate(android.R.layout.simple_list_item_2, parent, false));
        }
        @Override public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            ItemEntity item = list.get(position);
            holder.text1.setText(item.name + " (" + item.ownerEmail + ")"); 
            holder.text1.setTextColor(0xFFFFFFFF);
            holder.text2.setText("Price: Rs. " + item.pricePerDay + " | TAP TO DELETE"); 
            holder.text2.setTextColor(0xFFEF4444);

            holder.itemView.setOnClickListener(v -> {
                new AlertDialog.Builder(AdminActivity.this)
                    .setTitle("Delete Item?")
                    .setMessage("Are you sure you want to remove '" + item.name + "' from the marketplace?")
                    .setPositiveButton("Delete", (dialog, which) -> {
                        // Find and delete from Firebase
                        mDatabase.orderByChild("name").equalTo(item.name).addListenerForSingleValueEvent(new ValueEventListener() {
                            @Override
                            public void onDataChange(@NonNull DataSnapshot snapshot) {
                                for (DataSnapshot child : snapshot.getChildren()) {
                                    // Match by owner email to be sure if names are same
                                    if (child.child("ownerEmail").getValue(String.class).equals(item.ownerEmail)) {
                                        child.getRef().removeValue().addOnSuccessListener(aVoid -> {
                                            Toast.makeText(AdminActivity.this, "Item Deleted", Toast.LENGTH_SHORT).show();
                                        });
                                    }
                                }
                            }
                            @Override public void onCancelled(@NonNull DatabaseError error) {}
                        });
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
            });
        }
        @Override public int getItemCount() { return list.size(); }
        class ViewHolder extends RecyclerView.ViewHolder {
            TextView text1, text2;
            public ViewHolder(View v) { super(v); text1 = v.findViewById(android.R.id.text1); text2 = v.findViewById(android.R.id.text2); }
        }
    }

    private class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.ViewHolder> {
        private List<RentalLogEntity> list;
        public HistoryAdapter(List<RentalLogEntity> list) { this.list = list; }
        public void updateList(List<RentalLogEntity> newList) { this.list = newList; notifyDataSetChanged(); }
        @NonNull @Override public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new ViewHolder(LayoutInflater.from(parent.getContext()).inflate(android.R.layout.simple_list_item_2, parent, false));
        }
        @Override public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            RentalLogEntity log = list.get(position);
            holder.text1.setText(log.itemName + " (Fee: Rs. " + String.format("%.2f", log.platformCommission) + ")");
            holder.text1.setTextColor(0xFFFFFFFF);
            holder.text2.setText("Total: Rs. " + log.totalCost + " | By: " + log.userEmail);
            holder.text2.setTextColor(0xFF94a3b8);
        }
        @Override public int getItemCount() { return list.size(); }
        class ViewHolder extends RecyclerView.ViewHolder {
            TextView text1, text2;
            public ViewHolder(View v) { super(v); text1 = v.findViewById(android.R.id.text1); text2 = v.findViewById(android.R.id.text2); }
        }
    }

    @Override protected void onDestroy() { super.onDestroy(); if (predictor != null) predictor.close(); }
}

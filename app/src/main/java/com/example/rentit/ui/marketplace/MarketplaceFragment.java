package com.example.rentit.ui.marketplace;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.example.rentit.R;
import com.example.rentit.data.AppDatabase;
import com.example.rentit.data.ItemEntity;
import com.example.rentit.data.RentalLogEntity;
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

public class MarketplaceFragment extends Fragment {

    private ItemAdapter adapter;
    private final List<ItemEntity> allItems = new ArrayList<>();
    private final List<ItemEntity> displayList = new ArrayList<>();
    private String currentCategory = "All";
    private DatabaseReference mDatabase;
    private AppDatabase localDb;
    private String currentUserEmail;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_marketplace, container, false);
        mDatabase = FirebaseDatabase.getInstance().getReference("items");
        localDb = AppDatabase.getDatabase(requireContext());
        
        SharedPreferences prefs = requireActivity().getSharedPreferences("RentItPrefs", Context.MODE_PRIVATE);
        currentUserEmail = prefs.getString("userEmail", "");

        RecyclerView recyclerView = view.findViewById(R.id.marketplaceRecycler);
        recyclerView.setLayoutManager(new GridLayoutManager(getContext(), 2));
        
        adapter = new ItemAdapter(displayList, new ItemAdapter.OnItemClickListener() {
            @Override
            public void onRentClick(ItemEntity item) {
                if (item.ownerEmail != null && item.ownerEmail.equalsIgnoreCase(currentUserEmail)) {
                    Toast.makeText(getContext(), "You cannot rent your own gear!", Toast.LENGTH_SHORT).show();
                } else {
                    showProfessionalRentDialog(item);
                }
            }

            @Override
            public void onChatClick(ItemEntity item) {
                if (item.ownerEmail != null && item.ownerEmail.equalsIgnoreCase(currentUserEmail)) {
                    Toast.makeText(getContext(), "This is your own listing!", Toast.LENGTH_SHORT).show();
                } else {
                    Intent intent = new Intent(getActivity(), ChatActivity.class);
                    intent.putExtra("targetUser", item.ownerEmail);
                    intent.putExtra("itemId", String.valueOf(item.id)); 
                    startActivity(intent);
                }
            }
        });
        
        recyclerView.setAdapter(adapter);

        setupCategories(view);
        listenForCloudItems();
        return view;
    }

    private void setupCategories(View v) {
        View.OnClickListener listener = view -> {
            Button btn = (Button) view;
            currentCategory = btn.getText().toString();
            filterItems();
            LinearLayout container = v.findViewById(R.id.categoryContainer);
            for(int i=0; i<container.getChildCount(); i++){
                Button b = (Button) container.getChildAt(i);
                b.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_muted));
            }
            btn.setTextColor(ContextCompat.getColor(requireContext(), R.color.primary));
        };
        v.findViewById(R.id.catAll).setOnClickListener(listener);
        v.findViewById(R.id.catElectronics).setOnClickListener(listener);
        v.findViewById(R.id.catCameras).setOnClickListener(listener);
        v.findViewById(R.id.catVehicles).setOnClickListener(listener);
    }

    private void listenForCloudItems() {
        mDatabase.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                allItems.clear();
                for (DataSnapshot data : snapshot.getChildren()) {
                    ItemEntity item = new ItemEntity();
                    String cloudId = data.child("id").getValue(String.class);
                    if (cloudId != null) item.id = cloudId.hashCode(); 
                    
                    item.name = data.child("name").getValue(String.class);
                    Object priceObj = data.child("pricePerDay").getValue();
                    if (priceObj instanceof Long) item.pricePerDay = ((Long) priceObj).intValue();
                    else if (priceObj instanceof Integer) item.pricePerDay = (Integer) priceObj;
                    
                    item.imageUrl = data.child("imageUrl").getValue(String.class);
                    item.ownerEmail = data.child("ownerEmail").getValue(String.class);
                    item.category = data.child("category").getValue(String.class);
                    
                    Boolean available = data.child("isAvailable").getValue(Boolean.class);
                    item.isAvailable = (available != null) ? available : true;
                    
                    allItems.add(item);
                }
                filterItems();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                if (isAdded()) Log.e("Firebase", "Error: " + error.getMessage());
            }
        });
    }

    private void filterItems() {
        displayList.clear();
        if (currentCategory.equals("All")) displayList.addAll(allItems);
        else {
            for (ItemEntity item : allItems) {
                if (item.category != null && item.category.equalsIgnoreCase(currentCategory)) displayList.add(item);
            }
        }
        adapter.notifyDataSetChanged();
    }

    private void showProfessionalRentDialog(ItemEntity item) {
        if (getContext() == null) return;
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_rent_confirm, null);
        
        ImageView img = dialogView.findViewById(R.id.rentItemImage);
        TextView name = dialogView.findViewById(R.id.rentItemName);
        TextView price = dialogView.findViewById(R.id.rentItemPrice);
        EditText daysInput = dialogView.findViewById(R.id.rentDaysInput);
        Button confirmBtn = dialogView.findViewById(R.id.btnConfirmRent);

        Glide.with(this).load(item.imageUrl).into(img);
        name.setText(item.name);
        // CURRENCY CHANGE: PKR
        price.setText(String.format(Locale.US, "Rs. %d / day", item.pricePerDay));

        AlertDialog dialog = builder.setView(dialogView).create();
        if (dialog.getWindow() != null) dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        confirmBtn.setOnClickListener(v -> {
            String days = daysInput.getText().toString();
            if(!days.isEmpty()) {
                processRental(item, Integer.parseInt(days));
                dialog.dismiss();
            } else {
                Toast.makeText(getContext(), "Enter duration", Toast.LENGTH_SHORT).show();
            }
        });
        dialog.show();
    }

    private void processRental(ItemEntity item, int days) {
        if (getActivity() == null) return;
        SharedPreferences prefs = getActivity().getSharedPreferences("RentItPrefs", Context.MODE_PRIVATE);
        String myEmail = prefs.getString("userEmail", "");
        String myName = prefs.getString("userName", "Someone");

        mDatabase.orderByChild("name").equalTo(item.name).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                for (DataSnapshot child : snapshot.getChildren()) {
                    DatabaseReference ref = child.getRef();
                    ref.child("isAvailable").setValue(false);
                    ref.child("rentedBy").setValue(myEmail);
                    ref.child("rentDuration").setValue(days);
                    ref.child("rentedAt").setValue(System.currentTimeMillis());

                    int totalCost = item.pricePerDay * days;
                    double commission = totalCost * 0.10; 

                    new Thread(() -> {
                        RentalLogEntity log = new RentalLogEntity();
                        log.itemName = item.name;
                        log.userEmail = myEmail;
                        log.pricePerDay = item.pricePerDay;
                        log.duration = days;
                        log.totalCost = totalCost;
                        log.platformCommission = commission; 
                        log.returnedAt = System.currentTimeMillis();
                        localDb.appDao().insertRentalLog(log);
                    }).start();

                    String ownerEmailKey = item.ownerEmail.replace(".", "_");
                    DatabaseReference notifRef = FirebaseDatabase.getInstance().getReference("notifications").child(ownerEmailKey);
                    Map<String, Object> notif = new HashMap<>();
                    // CURRENCY CHANGE: PKR
                    notif.put("message", myName + " rented " + item.name + " (Rs. " + totalCost + ")");
                    notif.put("timestamp", System.currentTimeMillis());
                    notif.put("isRead", false);
                    notifRef.push().setValue(notif);
                }
                if(isAdded()) Toast.makeText(getContext(), "Gear Rented! Rs. Admin Fee Applied.", Toast.LENGTH_LONG).show();
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }
}

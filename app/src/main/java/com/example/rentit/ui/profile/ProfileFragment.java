package com.example.rentit.ui.profile;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.example.rentit.R;
import com.example.rentit.data.AppDatabase;
import com.example.rentit.data.ItemEntity;
import com.example.rentit.data.RentalLogEntity;
import com.example.rentit.ui.login.LoginActivity;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ProfileFragment extends Fragment {

    private RecyclerView historyRecycler, inventoryRecycler;
    private HistoryAdapter historyAdapter;
    private InventoryAdapter inventoryAdapter;
    private AppDatabase db;
    private ImageView profileImage;
    private SharedPreferences prefs;
    private Uri itemImageUri;
    private TextView imgStatusText;
    private String userEmail;
    private DatabaseReference mDatabase;

    private static final int PICK_PROFILE_IMAGE = 100;
    private static final int PICK_ITEM_IMAGE = 200;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_profile, container, false);
        db = AppDatabase.getDatabase(requireContext());
        prefs = requireActivity().getSharedPreferences("RentItPrefs", Context.MODE_PRIVATE);
        mDatabase = FirebaseDatabase.getInstance().getReference("items");

        userEmail = prefs.getString("userEmail", "");
        String fullName = prefs.getString("userName", "User");
        
        String googlePic = prefs.getString("userPhoto", "");
        String customPic = prefs.getString("profilePic_" + userEmail, "");

        profileImage = view.findViewById(R.id.profileImage);
        ((TextView)view.findViewById(R.id.profileGreeting)).setText("Hello, " + fullName + "!");
        ((TextView)view.findViewById(R.id.profileEmail)).setText(userEmail);

        if (!customPic.isEmpty()) Glide.with(this).load(customPic).circleCrop().into(profileImage);
        else if (!googlePic.isEmpty()) Glide.with(this).load(googlePic).circleCrop().into(profileImage);
        else profileImage.setImageResource(android.R.drawable.ic_menu_myplaces);

        view.findViewById(R.id.profilePicContainer).setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("image/*");
            startActivityForResult(intent, PICK_PROFILE_IMAGE);
        });

        historyRecycler = view.findViewById(R.id.historyRecycler);
        inventoryRecycler = view.findViewById(R.id.userInventoryRecycler);
        
        historyRecycler.setLayoutManager(new LinearLayoutManager(getContext()));
        inventoryRecycler.setLayoutManager(new LinearLayoutManager(getContext()));
        
        historyAdapter = new HistoryAdapter(new ArrayList<>());
        inventoryAdapter = new InventoryAdapter(new ArrayList<>());
        
        historyRecycler.setAdapter(historyAdapter);
        inventoryRecycler.setAdapter(inventoryAdapter);

        EditText itemName = view.findViewById(R.id.userItemName);
        EditText itemPrice = view.findViewById(R.id.userItemPrice);
        imgStatusText = view.findViewById(R.id.userImgStatusText);

        view.findViewById(R.id.btnUserSelectPhoto).setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("image/*");
            startActivityForResult(intent, PICK_ITEM_IMAGE);
        });

        view.findViewById(R.id.btnUserPostItem).setOnClickListener(v -> {
            String name = itemName.getText().toString();
            String price = itemPrice.getText().toString();
            if(!name.isEmpty() && !price.isEmpty() && itemImageUri != null) {
                String itemId = mDatabase.push().getKey();
                Map<String, Object> itemData = new HashMap<>();
                itemData.put("id", itemId);
                itemData.put("name", name);
                itemData.put("pricePerDay", Integer.parseInt(price));
                itemData.put("imageUrl", itemImageUri.toString());
                itemData.put("ownerEmail", userEmail);
                itemData.put("category", "User Listed");
                itemData.put("isAvailable", true);

                if (itemId != null) {
                    mDatabase.child(itemId).setValue(itemData).addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            Toast.makeText(getContext(), "Item Listed!", Toast.LENGTH_SHORT).show();
                            itemName.setText(""); itemPrice.setText("");
                            itemImageUri = null; imgStatusText.setText("No Photo Selected");
                            loadData();
                        }
                    });
                }
            }
        });

        view.findViewById(R.id.btnLogout).setOnClickListener(v -> logout());
        view.findViewById(R.id.btnDeleteAccount).setOnClickListener(v -> confirmDeleteAccount());

        loadData();
        return view;
    }

    private void confirmDeleteAccount() {
        new AlertDialog.Builder(requireContext())
            .setTitle("Delete Account?")
            .setMessage("This will permanently remove your account.")
            .setPositiveButton("DELETE", (d, w) -> {
                new Thread(() -> {
                    db.appDao().deleteUserAccount(userEmail);
                    if(isAdded()) requireActivity().runOnUiThread(this::logout);
                }).start();
            }).setNegativeButton("Cancel", null).show();
    }

    private void logout() {
        prefs.edit().putBoolean("isLoggedIn", false).apply();
        startActivity(new Intent(getActivity(), LoginActivity.class));
        requireActivity().finish();
    }

    private void loadData() {
        new Thread(() -> {
            List<RentalLogEntity> history = db.appDao().getHistoryByUser(userEmail);
            if (isAdded()) requireActivity().runOnUiThread(() -> historyAdapter.updateList(history));
        }).start();
        
        mDatabase.orderByChild("ownerEmail").equalTo(userEmail).get().addOnSuccessListener(snapshot -> {
            List<ItemEntity> myItems = new ArrayList<>();
            for (DataSnapshot data : snapshot.getChildren()) {
                ItemEntity item = new ItemEntity();
                item.name = data.child("name").getValue(String.class);
                item.pricePerDay = data.child("pricePerDay").getValue(Integer.class);
                item.ownerEmail = data.child("ownerEmail").getValue(String.class);
                myItems.add(item);
            }
            if(isAdded()) inventoryAdapter.updateList(myItems);
        });
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode == Activity.RESULT_OK && data != null) {
            Uri uri = data.getData();
            requireActivity().getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
            if (requestCode == PICK_PROFILE_IMAGE) {
                Glide.with(this).load(uri).circleCrop().into(profileImage);
                prefs.edit().putString("profilePic_" + userEmail, uri.toString()).apply();
            } else if (requestCode == PICK_ITEM_IMAGE) {
                itemImageUri = uri;
                imgStatusText.setText("Photo Selected ✅");
            }
        }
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
            holder.text1.setText(item.name); holder.text1.setTextColor(0xFFFFFFFF);
            holder.text2.setText("Price: Rs. " + item.pricePerDay + " | TAP TO DELETE"); holder.text2.setTextColor(0xFFEF4444);

            // --- DELETE LOGIC ---
            holder.itemView.setOnClickListener(v -> {
                new AlertDialog.Builder(requireContext())
                    .setTitle("Delete Listing?")
                    .setMessage("Remove " + item.name + " from the marketplace?")
                    .setPositiveButton("Remove", (dialog, which) -> {
                        // Delete from Firebase
                        mDatabase.orderByChild("name").equalTo(item.name).addListenerForSingleValueEvent(new com.google.firebase.database.ValueEventListener() {
                            @Override
                            public void onDataChange(@NonNull DataSnapshot snapshot) {
                                for (DataSnapshot child : snapshot.getChildren()) {
                                    if (child.child("ownerEmail").getValue(String.class).equals(userEmail)) {
                                        child.getRef().removeValue().addOnSuccessListener(aVoid -> {
                                            Toast.makeText(getContext(), "Listing Removed", Toast.LENGTH_SHORT).show();
                                            loadData(); // Refresh list
                                        });
                                    }
                                }
                            }
                            @Override public void onCancelled(@NonNull com.google.firebase.database.DatabaseError error) {}
                        });
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
            });
        }
        @Override public int getItemCount() { return list.size(); }
        static class ViewHolder extends RecyclerView.ViewHolder { TextView text1, text2; public ViewHolder(View v) { super(v); text1 = v.findViewById(android.R.id.text1); text2 = v.findViewById(android.R.id.text2); }}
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
            holder.text1.setText(log.itemName); holder.text1.setTextColor(0xFFFFFFFF);
            holder.text2.setText("Rs. " + log.totalCost + " | " + new SimpleDateFormat("dd/MM/yy", Locale.US).format(new Date(log.returnedAt)));
            holder.text2.setTextColor(0xFF94a3b8);
        }
        @Override public int getItemCount() { return list.size(); }
        static class ViewHolder extends RecyclerView.ViewHolder { TextView text1, text2; public ViewHolder(View v) { super(v); text1 = v.findViewById(android.R.id.text1); text2 = v.findViewById(android.R.id.text2); }}
    }
}

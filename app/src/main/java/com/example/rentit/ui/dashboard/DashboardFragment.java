package com.example.rentit.ui.dashboard;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.rentit.R;
import com.example.rentit.data.AppDatabase;
import com.example.rentit.data.ItemEntity;
import com.example.rentit.data.RentalLogEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class DashboardFragment extends Fragment {

    private AppDatabase db;
    private TextView activeCount, totalSpent;
    private RentalAdapter adapter;
    private String userEmail;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_dashboard, container, false);
        db = AppDatabase.getDatabase(requireContext());
        SharedPreferences prefs = requireActivity().getSharedPreferences("RentItPrefs", Context.MODE_PRIVATE);
        userEmail = prefs.getString("userEmail", "");

        // FIXED: Using IDs from fragment_dashboard.xml
        activeCount = view.findViewById(R.id.activeCount);
        totalSpent = view.findViewById(R.id.totalSpent);
        RecyclerView recyclerView = view.findViewById(R.id.rentalsRecycler);

        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new RentalAdapter(new ArrayList<>(), item -> showReturnDialog(item));
        recyclerView.setAdapter(adapter);

        loadDashboardData();
        return view;
    }

    private void loadDashboardData() {
        new Thread(() -> {
            List<ItemEntity> active = db.appDao().getAllItems(); 
            List<ItemEntity> userActive = new ArrayList<>();
            int totalCost = 0;
            for(ItemEntity item : active) {
                if(!item.isAvailable && item.rentedBy != null && item.rentedBy.equals(userEmail)) {
                    userActive.add(item);
                    totalCost += item.calculateTotalCost();
                }
            }
            
            final int finalTotalCost = totalCost;
            if (isAdded()) {
                requireActivity().runOnUiThread(() -> {
                    activeCount.setText(String.valueOf(userActive.size()));
                    totalSpent.setText(String.format(Locale.US, "Rs. %d", finalTotalCost));
                    adapter.updateList(userActive);
                });
            }
        }).start();
    }

    private void showReturnDialog(ItemEntity item) {
        int total = item.calculateTotalCost();
        new AlertDialog.Builder(requireContext())
            .setTitle("Return Gear")
            .setMessage(String.format(Locale.US, "Total Amount Paid: Rs. %d\n" +
                    "Are you sure you want to return this item?", total))
            .setPositiveButton("Confirm Return", (dialog, which) -> processReturn(item))
            .setNegativeButton("Cancel", null)
            .show();
    }

    private void processReturn(ItemEntity item) {
        new Thread(() -> {
            RentalLogEntity log = new RentalLogEntity();
            log.itemName = item.name;
            log.userEmail = userEmail;
            log.pricePerDay = item.pricePerDay;
            log.duration = item.rentDuration;
            log.totalCost = item.calculateTotalCost();
            log.returnedAt = System.currentTimeMillis();

            db.appDao().insertRentalLog(log);
            
            item.isAvailable = true;
            item.rentedBy = "";
            item.rentDuration = 0;
            item.rentedAt = 0;
            db.appDao().updateItem(item);

            loadDashboardData();
        }).start();
    }
}

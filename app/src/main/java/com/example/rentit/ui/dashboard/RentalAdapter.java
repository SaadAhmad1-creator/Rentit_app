package com.example.rentit.ui.dashboard;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.rentit.R;
import com.example.rentit.data.ItemEntity;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class RentalAdapter extends RecyclerView.Adapter<RentalAdapter.ViewHolder> {

    private List<ItemEntity> rentals;
    private OnReturnClickListener listener;

    public interface OnReturnClickListener { void onReturn(ItemEntity item); }

    public RentalAdapter(List<ItemEntity> rentals, OnReturnClickListener listener) {
        this.rentals = rentals;
        this.listener = listener;
    }

    // ADDED: Update List Method
    public void updateList(List<ItemEntity> newList) {
        this.rentals = newList;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.rental_row, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ItemEntity item = rentals.get(position);
        holder.name.setText(item.name);

        long now = System.currentTimeMillis();
        long dueDateMs = item.rentedAt + TimeUnit.DAYS.toMillis(item.rentDuration);

        boolean isOverdue = now > dueDateMs;
        int lateFee = 0;

        if (isOverdue) {
            long diffMs = now - dueDateMs;
            long diffDays = TimeUnit.MILLISECONDS.toDays(diffMs) + 1;
            lateFee = (int) (diffDays * 50); // Rs. 50 per day fine
            holder.status.setText("⚠️ OVERDUE (" + diffDays + " days)");
            holder.status.setTextColor(Color.parseColor("#ef4444"));
        } else {
            holder.status.setText("On Time");
            holder.status.setTextColor(Color.parseColor("#94a3b8"));
        }

        int totalCost = (item.pricePerDay * item.rentDuration) + lateFee;
        // CURRENCY CHANGE: Rs.
        holder.cost.setText("Rs. " + totalCost);

        holder.returnBtn.setOnClickListener(v -> listener.onReturn(item));
    }

    @Override
    public int getItemCount() { return rentals != null ? rentals.size() : 0; }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView name, status, cost;
        Button returnBtn;
        public ViewHolder(View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.rowName);
            status = itemView.findViewById(R.id.rowStatus);
            cost = itemView.findViewById(R.id.rowCost);
            returnBtn = itemView.findViewById(R.id.rowReturnBtn);
        }
    }
}

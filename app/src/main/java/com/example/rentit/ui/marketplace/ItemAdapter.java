package com.example.rentit.ui.marketplace;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.example.rentit.R;
import com.example.rentit.data.ItemEntity;
import java.util.List;

public class ItemAdapter extends RecyclerView.Adapter<ItemAdapter.ViewHolder> {

    private final List<ItemEntity> items;
    private final OnItemClickListener listener;

    public interface OnItemClickListener {
        void onRentClick(ItemEntity item);
        void onChatClick(ItemEntity item);
    }

    public ItemAdapter(List<ItemEntity> items, OnItemClickListener listener) {
        this.items = items;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_marketplace, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ItemEntity item = items.get(position);
        holder.name.setText(item.name);
        // CURRENCY CHANGE: Rs.
        holder.price.setText("Rs. " + item.pricePerDay + " / day");
        
        Glide.with(holder.itemView.getContext())
                .load(item.imageUrl)
                .placeholder(android.R.drawable.ic_menu_gallery)
                .into(holder.image);

        holder.btnRent.setOnClickListener(v -> listener.onRentClick(item));
        holder.btnChat.setOnClickListener(v -> listener.onChatClick(item));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView image;
        TextView name, price;
        Button btnRent, btnChat;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            image = itemView.findViewById(R.id.itemImage);
            name = itemView.findViewById(R.id.itemName);
            price = itemView.findViewById(R.id.itemPrice);
            btnRent = itemView.findViewById(R.id.btnRent);
            btnChat = itemView.findViewById(R.id.btnChat);
        }
    }
}

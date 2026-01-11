package com.example.rentit.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;
import java.util.concurrent.TimeUnit;

@Entity(tableName = "items")
public class ItemEntity {
    @PrimaryKey(autoGenerate = true)
    public int id;

    public String name;
    public String description; // Added for marketplace
    public String category;
    public int pricePerDay;
    public String imageUrl;
    public boolean isAvailable = true;
    public String ownerEmail = "admin@rentit.com"; // Who posted it
    public String rentedBy = ""; // email of the user
    public int rentDuration = 0; // Days rented for
    public long rentedAt = 0; // Timestamp (milliseconds)
    
    // Location Data for Search Near Me
    public double latitude = 0.0;
    public double longitude = 0.0;
    public String locationName = "Unknown";

    // WEBSITE LOGIC: Calculate Total Cost including Late Fees
    public int calculateTotalCost() {
        int baseCost = pricePerDay * rentDuration;

        // Calculate if it's overdue
        long now = System.currentTimeMillis();
        long dueDate = rentedAt + TimeUnit.DAYS.toMillis(rentDuration);

        if (now > dueDate) {
            long diffInMillis = now - dueDate;
            long lateDays = TimeUnit.MILLISECONDS.toDays(diffInMillis) + 1;

            // Matches website: $10 late fee per day
            baseCost += (lateDays * 10);
        }

        return baseCost;
    }

    // WEBSITE LOGIC: Check if item is overdue
    public boolean isOverdue() {
        if (isAvailable || rentedAt == 0) return false;
        long dueDate = rentedAt + TimeUnit.DAYS.toMillis(rentDuration);
        return System.currentTimeMillis() > dueDate;
    }
}

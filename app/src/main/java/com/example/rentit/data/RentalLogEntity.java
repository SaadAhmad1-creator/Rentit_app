package com.example.rentit.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "rental_history")
public class RentalLogEntity {
    @PrimaryKey(autoGenerate = true)
    public int id;

    public String itemName;
    public String userEmail;
    public int pricePerDay;
    public int duration;
    public int totalCost;
    public double platformCommission; // Admin's 10% cut
    public long returnedAt;
}

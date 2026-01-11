package com.example.rentit.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "users")
public class UserEntity {
    @PrimaryKey(autoGenerate = true)
    public int id;

    public String name;     // Use 'name' to match Profile greeting logic
    public String email;
    public String password;
}

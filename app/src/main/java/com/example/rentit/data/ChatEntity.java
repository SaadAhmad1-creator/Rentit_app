package com.example.rentit.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "messages")
public class ChatEntity {
    @PrimaryKey(autoGenerate = true)
    public int id;
    
    public String senderEmail;
    public String receiverEmail;
    public String message;
    public long timestamp;
    public int itemId; // Context of the conversation
}

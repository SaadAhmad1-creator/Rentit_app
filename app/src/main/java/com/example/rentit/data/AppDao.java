package com.example.rentit.data;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;
import java.util.List;

@Dao
public interface AppDao {
    @Insert
    void insertUser(UserEntity user);

    @Query("SELECT * FROM users WHERE email = :email")
    UserEntity getUserByEmail(String email);

    @Query("SELECT * FROM users WHERE email = :email AND password = :pass")
    UserEntity login(String email, String pass);

    @Query("SELECT COUNT(*) FROM users")
    int getUserCount();

    @Query("DELETE FROM users WHERE email = :email")
    void deleteUserAccount(String email);

    // ADDED: Delete All Users Method (used by SplashActivity)
    @Query("DELETE FROM users")
    void deleteAllFakeUsers();

    // ITEMS
    @Insert
    void insertItem(ItemEntity item);

    @Update
    void updateItem(ItemEntity item);

    @Delete
    void deleteItem(ItemEntity item);

    @Query("SELECT * FROM items WHERE isAvailable = 1")
    List<ItemEntity> getAllItems();

    @Query("SELECT COUNT(*) FROM items WHERE isAvailable = 0")
    int getActiveRentalCount();

    // RENTAL HISTORY
    @Insert
    void insertRentalLog(RentalLogEntity log);

    @Query("SELECT * FROM rental_history ORDER BY returnedAt DESC")
    List<RentalLogEntity> getAllRentalHistory();

    @Query("SELECT * FROM rental_history WHERE userEmail = :email ORDER BY returnedAt DESC")
    List<RentalLogEntity> getHistoryByUser(String email);

    // REVENUE CALCULATION
    @Query("SELECT SUM(totalCost) FROM rental_history")
    int getTotalSales();

    @Query("SELECT SUM(platformCommission) FROM rental_history")
    double getTotalAdminRevenue();

    // CHAT
    @Insert
    void insertMessage(ChatEntity chat);

    @Query("SELECT * FROM messages WHERE (senderEmail = :u1 AND receiverEmail = :u2) OR (senderEmail = :u2 AND receiverEmail = :u1) ORDER BY timestamp ASC")
    List<ChatEntity> getConversation(String u1, String u2);

    @Query("SELECT * FROM messages WHERE senderEmail = :email OR receiverEmail = :email ORDER BY timestamp DESC")
    List<ChatEntity> getMessagesForUser(String email);

    @Query("DELETE FROM messages WHERE (senderEmail = :u1 AND receiverEmail = :u2) OR (senderEmail = :u2 AND receiverEmail = :u1)")
    void deleteConversation(String u1, String u2);
}

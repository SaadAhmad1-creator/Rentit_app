package com.example.rentit.api;

import android.content.Context;
import com.example.rentit.data.AppDatabase;
import com.example.rentit.data.ItemEntity;
import com.example.rentit.data.UserEntity;
import java.util.List;

public class LocalRepository {
    private AppDatabase db;

    public LocalRepository(Context context) {
        db = AppDatabase.getDatabase(context);
    }

    public UserEntity login(String email, String pass) {
        return db.appDao().login(email, pass);
    }

    public List<ItemEntity> getAllItems() {
        return db.appDao().getAllItems();
    }

    public void returnItem(ItemEntity item) {
        item.isAvailable = true;
        item.rentedBy = "";
        item.rentedAt = 0;
        item.rentDuration = 0;
        db.appDao().updateItem(item);
    }
}

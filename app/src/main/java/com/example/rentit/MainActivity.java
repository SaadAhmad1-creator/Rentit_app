package com.example.rentit;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import com.example.rentit.databinding.ActivityMainBinding;
import com.example.rentit.ui.dashboard.DashboardFragment;
import com.example.rentit.ui.marketplace.ChatListFragment;
import com.example.rentit.ui.marketplace.MarketplaceFragment;
import com.example.rentit.ui.profile.ProfileFragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private DatabaseReference notifRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        BottomNavigationView navView = binding.bottomNavigation;

        navView.setOnItemSelectedListener(item -> {
            Fragment selected = null;
            int id = item.getItemId();
            
            if (id == R.id.nav_dashboard) selected = new DashboardFragment();
            else if (id == R.id.nav_marketplace) selected = new MarketplaceFragment();
            else if (id == R.id.nav_chats) selected = new ChatListFragment(); // ADDED THIS LINE
            else if (id == R.id.nav_profile) selected = new ProfileFragment();

            if (selected != null) {
                getSupportFragmentManager().beginTransaction()
                    .replace(R.id.fragment_container, selected)
                    .commit();
                return true;
            }
            return false;
        });

        // Set default fragment
        if (savedInstanceState == null) {
            getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, new DashboardFragment())
                .commit();
        }

        // --- CLOUD NOTIFICATION LISTENER ---
        SharedPreferences prefs = getSharedPreferences("RentItPrefs", Context.MODE_PRIVATE);
        String myEmail = prefs.getString("userEmail", "");
        
        if (!myEmail.isEmpty()) {
            String myEmailKey = myEmail.replace(".", "_");
            notifRef = FirebaseDatabase.getInstance().getReference("notifications").child(myEmailKey);
            
            notifRef.limitToLast(1).addValueEventListener(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    for (DataSnapshot child : snapshot.getChildren()) {
                        Boolean isRead = child.child("isRead").getValue(Boolean.class);
                        if (isRead != null && !isRead) {
                            String message = child.child("message").getValue(String.class);
                            Toast.makeText(MainActivity.this, "🔔 " + message, Toast.LENGTH_LONG).show();
                            child.getRef().child("isRead").setValue(true);
                        }
                    }
                }
                @Override public void onCancelled(@NonNull DatabaseError error) {}
            });
        }
    }
}

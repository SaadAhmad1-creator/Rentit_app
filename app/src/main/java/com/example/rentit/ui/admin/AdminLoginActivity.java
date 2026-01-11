package com.example.rentit.ui.admin;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.rentit.R;

public class AdminLoginActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_login);

        EditText emailIn = findViewById(R.id.adminEmail);
        EditText passIn = findViewById(R.id.adminPassword);
        Button btnAuthorize = findViewById(R.id.btnAuthorize);

        btnAuthorize.setOnClickListener(v -> {
            String email = emailIn.getText().toString().trim();
            String pass = passIn.getText().toString().trim();

            // Matches your website credentials from admin_login.html
            if (email.equals("admin@rentit.com") && pass.equals("admin123")) {
                Toast.makeText(this, "System Authorized", Toast.LENGTH_SHORT).show();
                startActivity(new Intent(this, AdminActivity.class));
                finish();
            } else {
                Toast.makeText(this, "Unauthorized: Invalid Admin Credentials", Toast.LENGTH_SHORT).show();
            }
        });

        findViewById(R.id.btnBackToMarket).setOnClickListener(v -> finish());
    }
}

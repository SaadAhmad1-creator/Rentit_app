package com.example.rentit;

import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.util.Log;
import androidx.appcompat.app.AppCompatActivity;
import com.example.rentit.data.AppDatabase;
import com.example.rentit.ui.login.LoginActivity;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public class SplashActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        // LOGGING SHA-1 TO LOGCAT
        printHashKey();

        new Thread(() -> {
            try {
                AppDatabase.getDatabase(getApplicationContext()).appDao().deleteAllFakeUsers();
            } catch (Exception e) {
                Log.e("SplashActivity", "Error cleaning DB: " + e.getMessage());
            }
        }).start();

        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            startActivity(new Intent(SplashActivity.this, LoginActivity.class));
            finish();
        }, 2000);
    }

    public void printHashKey() {
        try {
            PackageInfo info = getPackageManager().getPackageInfo(getPackageName(), PackageManager.GET_SIGNATURES);
            for (Signature signature : info.signatures) {
                MessageDigest md = MessageDigest.getInstance("SHA1");
                md.update(signature.toByteArray());
                byte[] digest = md.digest();
                StringBuilder hexString = new StringBuilder();
                for (byte b : digest) {
                    String hex = Integer.toHexString(0xFF & b);
                    if (hex.length() == 1) hexString.append('0');
                    hexString.append(hex);
                    hexString.append(":");
                }
                String sha1 = hexString.toString().toUpperCase();
                if (sha1.endsWith(":")) sha1 = sha1.substring(0, sha1.length() - 1);
                Log.d("SHA1_FINGERPRINT", "YOUR_SHA1: " + sha1);
            }
        } catch (PackageManager.NameNotFoundException | NoSuchAlgorithmException e) {
            Log.e("SHA1_FINGERPRINT", "Error: " + e.getMessage());
        }
    }
}

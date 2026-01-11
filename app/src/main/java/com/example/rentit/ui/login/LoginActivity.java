package com.example.rentit.ui.login;

import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import com.example.rentit.MainActivity;
import com.example.rentit.R;
import com.example.rentit.data.AppDatabase;
import com.example.rentit.data.UserEntity;
import com.example.rentit.ui.admin.AdminLoginActivity;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;
import java.security.MessageDigest;

public class LoginActivity extends AppCompatActivity {

    private GoogleSignInClient mGoogleSignInClient;
    private AppDatabase db;
    private SharedPreferences prefs;

    private final ActivityResultLauncher<Intent> googleSignInLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(result.getData());
                    handleSignInResult(task);
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        prefs = getSharedPreferences("RentItPrefs", MODE_PRIVATE);
        if (prefs.getBoolean("isLoggedIn", false)) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_login);
        db = AppDatabase.getDatabase(this);
        
        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken("908938159038-ov1rc1depdn43gtnnon2sj58f3n8gd50.apps.googleusercontent.com")
                .requestEmail()
                .build();

        mGoogleSignInClient = GoogleSignIn.getClient(this, gso);

        findViewById(R.id.btnGoogleLogin).setOnClickListener(v -> {
            mGoogleSignInClient.signOut().addOnCompleteListener(task -> {
                Intent signInIntent = mGoogleSignInClient.getSignInIntent();
                googleSignInLauncher.launch(signInIntent);
            });
        });

        EditText emailIn = findViewById(R.id.loginEmail);
        EditText passIn = findViewById(R.id.loginPassword);
        Button btnLogin = findViewById(R.id.btnLogin);

        btnLogin.setOnClickListener(v -> {
            String email = emailIn.getText().toString().trim();
            String pass = passIn.getText().toString().trim();
            if (email.isEmpty() || pass.isEmpty()) return;
            new Thread(() -> {
                UserEntity user = db.appDao().login(email, pass);
                runOnUiThread(() -> {
                    if (user != null) loginSuccess(user.email, user.name, null);
                    else Toast.makeText(this, "Invalid Credentials", Toast.LENGTH_SHORT).show();
                });
            }).start();
        });

        findViewById(R.id.linkToSignup).setOnClickListener(v -> startActivity(new Intent(this, SignupActivity.class)));
        findViewById(R.id.btnAdminLogin).setOnClickListener(v -> startActivity(new Intent(this, AdminLoginActivity.class)));
    }

    private void handleSignInResult(Task<GoogleSignInAccount> completedTask) {
        try {
            GoogleSignInAccount account = completedTask.getResult(ApiException.class);
            if (account != null) {
                String email = account.getEmail();
                String name = account.getDisplayName();
                Uri photoUri = account.getPhotoUrl();
                String photoUrl = (photoUri != null) ? photoUri.toString() : null;

                new Thread(() -> {
                    UserEntity user = db.appDao().getUserByEmail(email);
                    runOnUiThread(() -> {
                        // FIX: If user exists, log them in immediately. If not, auto-create account for Google users.
                        if (user != null) {
                            loginSuccess(email, name, photoUrl);
                        } else {
                            // Automatically register Google users who don't exist yet
                            registerGoogleUser(email, name, photoUrl);
                        }
                    });
                }).start();
            }
        } catch (ApiException e) {
            int statusCode = e.getStatusCode();
            if (statusCode == 10 || statusCode == 12500) {
                String actualSha1 = getAppSha1();
                Toast.makeText(this, "Config Error (10). Verify this SHA-1 is in Firebase:\n" + actualSha1, Toast.LENGTH_LONG).show();
            } else if (statusCode == 12501) {
                Toast.makeText(this, "Sign in cancelled", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Google Error: " + statusCode, Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void registerGoogleUser(String email, String name, String photoUrl) {
        new Thread(() -> {
            UserEntity newUser = new UserEntity();
            newUser.name = name;
            newUser.email = email;
            newUser.password = "google_auth_user"; // Dummy password for Google users
            db.appDao().insertUser(newUser);
            runOnUiThread(() -> loginSuccess(email, name, photoUrl));
        }).start();
    }

    private String getAppSha1() {
        try {
            android.content.pm.PackageInfo info = getPackageManager().getPackageInfo(getPackageName(), android.content.pm.PackageManager.GET_SIGNATURES);
            for (android.content.pm.Signature signature : info.signatures) {
                MessageDigest md = MessageDigest.getInstance("SHA1");
                byte[] digest = md.digest(signature.toByteArray());
                StringBuilder hexString = new StringBuilder();
                for (byte b : digest) {
                    hexString.append(String.format("%02X:", b));
                }
                String result = hexString.toString();
                if (result.endsWith(":")) result = result.substring(0, result.length()-1);
                return result;
            }
        } catch (Exception e) { return "Error getting SHA-1"; }
        return "Not found";
    }

    private void loginSuccess(String email, String name, String photoUrl) {
        SharedPreferences.Editor editor = prefs.edit();
        editor.putBoolean("isLoggedIn", true);
        editor.putString("userEmail", email);
        editor.putString("userName", name);
        if (photoUrl != null) editor.putString("userPhoto", photoUrl);
        editor.apply();
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}

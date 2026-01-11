package com.example.rentit.ui.login;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.EditText;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import com.example.rentit.R;
import com.example.rentit.data.AppDatabase;
import com.example.rentit.data.UserEntity;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;

public class SignupActivity extends AppCompatActivity {

    private AppDatabase db;
    private GoogleSignInClient mGoogleSignInClient;
    private EditText nameIn, emailIn, passIn;

    private final ActivityResultLauncher<Intent> googleSignUpLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(result.getData());
                handleGoogleSignUpResult(task);
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_signup);

        db = AppDatabase.getDatabase(getApplicationContext());
        nameIn = findViewById(R.id.signupName);
        emailIn = findViewById(R.id.signupEmail);
        passIn = findViewById(R.id.signupPassword);

        // Check if we came from LoginActivity with Google info
        String preEmail = getIntent().getStringExtra("google_email");
        String preName = getIntent().getStringExtra("google_name");
        if (preEmail != null) emailIn.setText(preEmail);
        if (preName != null) nameIn.setText(preName);

        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestEmail()
                .build();
        mGoogleSignInClient = GoogleSignIn.getClient(this, gso);

        findViewById(R.id.btnSignup).setOnClickListener(v -> {
            String name = nameIn.getText().toString().trim();
            String email = emailIn.getText().toString().trim();
            String password = passIn.getText().toString().trim();

            if (name.isEmpty() || email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
                return;
            }
            registerNewUser(name, email, password);
        });

        findViewById(R.id.btnGoogleSignup).setOnClickListener(v -> {
            mGoogleSignInClient.signOut().addOnCompleteListener(task -> {
                Intent signInIntent = mGoogleSignInClient.getSignInIntent();
                googleSignUpLauncher.launch(signInIntent);
            });
        });

        if (findViewById(R.id.linkToLogin) != null) {
            findViewById(R.id.linkToLogin).setOnClickListener(v -> finish());
        }
    }

    private void handleGoogleSignUpResult(Task<GoogleSignInAccount> completedTask) {
        try {
            GoogleSignInAccount account = completedTask.getResult(ApiException.class);
            if (account != null) {
                emailIn.setText(account.getEmail());
                nameIn.setText(account.getDisplayName());
                Toast.makeText(this, "Google Info Loaded! Set a password to finish.", Toast.LENGTH_LONG).show();
            }
        } catch (ApiException e) {
            if (e.getStatusCode() != 12501) {
                Toast.makeText(this, "Google selection failed: " + e.getStatusCode(), Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void registerNewUser(String name, String email, String password) {
        new Thread(() -> {
            UserEntity existingUser = db.appDao().getUserByEmail(email);
            if (existingUser != null) {
                runOnUiThread(() -> Toast.makeText(this, "Account already exists!", Toast.LENGTH_SHORT).show());
            } else {
                UserEntity newUser = new UserEntity();
                newUser.name = name;
                newUser.email = email;
                newUser.password = password;
                db.appDao().insertUser(newUser);
                runOnUiThread(() -> {
                    Toast.makeText(this, "Success! Please login now.", Toast.LENGTH_SHORT).show();
                    finish();
                });
            }
        }).start();
    }
}

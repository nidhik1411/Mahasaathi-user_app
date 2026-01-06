package com.nidhi.mahasaathi_userside;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class Signup extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private EditText etName, etEmail, etPassword;
    private Button btnSignup, btnGotoLogin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_signup_acitivity);

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();

        // Bind UI
        etName = findViewById(R.id.et_name);
        etEmail = findViewById(R.id.et_email);
        etPassword = findViewById(R.id.et_password);
        btnSignup = findViewById(R.id.btn_signup);
        btnGotoLogin = findViewById(R.id.btn_goto_login);

        btnSignup.setOnClickListener(v -> doSignup());
        btnGotoLogin.setOnClickListener(v -> {
            startActivity(new Intent(Signup.this, MainActivity.class));
            finish();
        });
    }

    private void doSignup() {
        String name = etName.getText() == null ? "" : etName.getText().toString().trim();
        String email = etEmail.getText() == null ? "" : etEmail.getText().toString().trim();
        String password = etPassword.getText() == null ? "" : etPassword.getText().toString();

        if (TextUtils.isEmpty(name)) { etName.setError("Name required"); return; }
        if (TextUtils.isEmpty(email)) { etEmail.setError("Email required"); return; }
        if (TextUtils.isEmpty(password) || password.length() < 6) {
            etPassword.setError("Password must be 6+ characters");
            return;
        }

        btnSignup.setEnabled(false);

        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    btnSignup.setEnabled(true);
                    if (task.isSuccessful()) {
                        FirebaseUser user = mAuth.getCurrentUser();

                        // Optional: set display name
                        // UserProfileChangeRequest profile = new UserProfileChangeRequest.Builder()
                        //         .setDisplayName(name)
                        //         .build();
                        // user.updateProfile(profile);

                        Toast.makeText(this, "Signup successful!", Toast.LENGTH_SHORT).show();

                        // Navigate to SelfUID activity
                        startActivity(new Intent(Signup.this, SelfUID.class));
                        finish();

                    } else {
                        Toast.makeText(this,
                                "Signup failed: " + task.getException().getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }
}

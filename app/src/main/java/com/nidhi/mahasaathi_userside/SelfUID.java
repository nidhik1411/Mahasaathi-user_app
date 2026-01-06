package com.nidhi.mahasaathi_userside;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;

import java.util.HashMap;
import java.util.Map;

public class SelfUID extends AppCompatActivity {

    private EditText etUid;
    private Button btnSaveUid;
    private ProgressBar progressBar;
    private TextView tvNote;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_self_uid);

        etUid = findViewById(R.id.et_uid);
        btnSaveUid = findViewById(R.id.btn_save_uid);
        progressBar = findViewById(R.id.progress_bar);
        //tvNote = findViewById(R.id.tv_privacy_note);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        btnSaveUid.setOnClickListener(v -> saveUidToFirestore());
    }

    private void saveUidToFirestore() {
        String uidValue = etUid.getText().toString().trim();

        if (TextUtils.isEmpty(uidValue)) {
            etUid.setError("Please enter your RFID UID");
            etUid.requestFocus();
            return;
        }

        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) {
            Toast.makeText(this, "User not authenticated. Please login again.", Toast.LENGTH_LONG).show();
            return;
        }

        progressBar.setVisibility(View.VISIBLE);
        btnSaveUid.setEnabled(false);

        Map<String, Object> uidData = new HashMap<>();
        uidData.put("personal_uid", uidValue);
        uidData.put("uid_saved_at", Timestamp.now());
        uidData.put("family_members", new HashMap<>()); // can be expanded later

        db.collection("users")
                .document(user.getUid())
                .set(uidData, SetOptions.merge())
                .addOnSuccessListener(aVoid -> {
                    progressBar.setVisibility(View.GONE);
                    btnSaveUid.setEnabled(true);
                    Toast.makeText(SelfUID.this, "UID saved successfully!", Toast.LENGTH_SHORT).show();

                    // Move to next activity
                    startActivity(new Intent(SelfUID.this,HomeActivity.class));
                    finish();
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    btnSaveUid.setEnabled(true);
                    Toast.makeText(SelfUID.this, "Error saving UID: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }
}

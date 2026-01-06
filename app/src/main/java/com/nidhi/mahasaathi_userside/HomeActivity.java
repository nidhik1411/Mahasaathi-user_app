package com.nidhi.mahasaathi_userside;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class HomeActivity extends AppCompatActivity {

    private TextView tvWelcome;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        // Match the updated XML
        tvWelcome = findViewById(R.id.tv_welcome);

        // -----------------------------
        //  TILE CLICK EVENTS
        // -----------------------------

        // UID Tile
        findViewById(R.id.tile_uid).setOnClickListener(v ->
                startActivity(new Intent(HomeActivity.this, SelfUID.class)));

        // Family Linking
        findViewById(R.id.tile_family).setOnClickListener(v ->
                startActivity(new Intent(HomeActivity.this, familylink.class)));




        // Chat Assistant → ChatbotActivity
        findViewById(R.id.tile_chat).setOnClickListener(v ->
                startActivity(new Intent(HomeActivity.this, ChatbotActivity.class)));

        // -----------------------------
        //  USER INFO (WELCOME HEADER)
        // -----------------------------
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();

        if (user != null) {
            String name = user.getDisplayName();
            if (name == null || name.isEmpty()) {
                name = "Devotee";
            }
            tvWelcome.setText("Welcome, " + name + "!");
        } else {
            tvWelcome.setText("Welcome!");
        }
    }
}

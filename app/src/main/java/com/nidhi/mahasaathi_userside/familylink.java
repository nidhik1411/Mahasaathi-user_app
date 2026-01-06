package com.nidhi.mahasaathi_userside;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.EventListener;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * familylink activity with robust duplicate checks and realtime updates.
 */
public class familylink extends AppCompatActivity {

    private Button btnAddMember;
    private RecyclerView recyclerFamily;
    private FamilyAdapter familyAdapter;
    // Each item is a Map with keys: "name","relation","uid","added_at"
    private final List<Map<String, Object>> familyList = new ArrayList<>();

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private FirebaseUser currentUser;

    // ----- FIXED: previously missing fields -----
    private CollectionReference familyCollectionRef; // previously undefined
    private String personalUid = null;               // previously undefined
    // --------------------------------------------

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_familylink);

        btnAddMember = findViewById(R.id.btn_add_member);
        recyclerFamily = findViewById(R.id.recycler_family);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        currentUser = mAuth.getCurrentUser();

        if (currentUser == null) {
            Toast.makeText(this, "User not authenticated. Please login again.", Toast.LENGTH_LONG).show();
            // Optionally redirect to login
            finish();
            return;
        }

        // references - now initialized properly
        familyCollectionRef = db.collection("users").document(currentUser.getUid()).collection("family_members");

        recyclerFamily.setLayoutManager(new LinearLayoutManager(this));
        familyAdapter = new FamilyAdapter(this, familyList, db, currentUser.getUid());
        recyclerFamily.setAdapter(familyAdapter);

        btnAddMember.setOnClickListener(v -> showAddDialog());

        // load personal_uid and then start listening to family members
        fetchPersonalUidAndListen();
    }

    // fetch the current user's personal_uid (if one exists) and start a realtime listener for family_members
    private void fetchPersonalUidAndListen() {
        db.collection("users").document(currentUser.getUid()).get()
                .addOnSuccessListener(doc -> {
                    if (doc != null && doc.exists()) {
                        Object p = doc.get("personal_uid");
                        if (p != null) personalUid = p.toString().trim().toUpperCase();
                    }
                    startFamilySnapshotListener();
                })
                .addOnFailureListener(e -> {
                    // even if we fail to fetch personal_uid, continue and listen for family members
                    startFamilySnapshotListener();
                });
    }

    // Realtime listener for family members; keeps familyList in sync
    private void startFamilySnapshotListener() {
        familyCollectionRef.addSnapshotListener(new EventListener<QuerySnapshot>() {
            @Override
            public void onEvent(QuerySnapshot snapshots, FirebaseFirestoreException e) {
                if (e != null) {
                    Toast.makeText(familylink.this, "Error listening to family members: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    return;
                }
                familyList.clear();
                if (snapshots != null) {
                    for (DocumentSnapshot doc : snapshots.getDocuments()) {
                        Map<String, Object> data = doc.getData();
                        if (data != null) familyList.add(data);
                    }
                }
                familyAdapter.notifyDataSetChanged();
            }
        });
    }

    // -----------------------------
    // Show Dialog to Add Member
    // -----------------------------
    private void showAddDialog() {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_member, null);
        EditText etName = dialogView.findViewById(R.id.et_member_name);
        EditText etRelation = dialogView.findViewById(R.id.et_member_relation);
        EditText etUid = dialogView.findViewById(R.id.et_member_uid);
        Button btnSave = dialogView.findViewById(R.id.btn_save_member);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(dialogView)
                .create();

        btnSave.setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            String relation = etRelation.getText().toString().trim();
            String uid = etUid.getText().toString().trim().toUpperCase();

            if (TextUtils.isEmpty(name) || TextUtils.isEmpty(relation) || TextUtils.isEmpty(uid)) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
                return;
            }

            // Basic UID format validation (alphanumeric + optional ":" or "-")
            if (!uid.matches("[A-Za-z0-9:\\-]+")) {
                Toast.makeText(this, "Invalid UID format. Use letters, numbers, ':' or '-'.", Toast.LENGTH_LONG).show();
                return;
            }

            // Local duplicate check (already linked in this user's family)
            for (Map<String, Object> m : familyList) {
                Object existingUidObj = m.get("uid");
                if (existingUidObj != null && uid.equals(existingUidObj.toString().trim().toUpperCase())) {
                    Toast.makeText(this, "This UID is already linked to your family.", Toast.LENGTH_LONG).show();
                    return;
                }
            }

            // Prevent linking your own personal UID as a family member
            if (personalUid != null && personalUid.equals(uid)) {
                Toast.makeText(this, "This UID is your own personal UID. Please do not link yourself.", Toast.LENGTH_LONG).show();
                return;
            }

            // Disable save button while validating/saving
            btnSave.setEnabled(false);
            btnSave.setText("Checking...");

            // Validate globally and save
            validateAndSave(uid, name, relation, dialog, btnSave);
        });

        dialog.show();
    }

    // -----------------------------
    // Validate UID before saving (global check)
    // -----------------------------
    private void validateAndSave(String uid, String name, String relation, AlertDialog dialog, Button btnSave) {
        String userId = currentUser.getUid();

        db.collection("rfid_registry").document(uid).get()
                .addOnCompleteListener(task -> {
                    btnSave.setEnabled(true);
                    btnSave.setText("Save");
                    if (task.isSuccessful()) {
                        DocumentSnapshot doc = task.getResult();
                        if (doc != null && doc.exists()) {
                            // Already in registry: check ownership
                            Object ownerObj = doc.get("user_owner");
                            String owner = ownerObj == null ? null : ownerObj.toString();
                            if (owner != null && owner.equals(userId)) {
                                Toast.makeText(this, "This UID is already linked to your account.", Toast.LENGTH_LONG).show();
                            } else {
                                Toast.makeText(this, "This UID is already registered to another account.", Toast.LENGTH_LONG).show();
                            }
                        } else {
                            // Not found globally — safe to save
                            saveMemberToFirestore(uid, name, relation, userId, dialog);
                        }
                    } else {
                        // SAFE null check for exception message (previously caused "cannot resolve getMessage" in some IDE configs)
                        String err = "unknown";
                        if (task.getException() != null && task.getException().getMessage() != null) {
                            err = task.getException().getMessage();
                        }
                        Toast.makeText(this, "Error checking UID: " + err, Toast.LENGTH_LONG).show();
                    }
                });
    }

    // -----------------------------
    // Save Data to Firestore
    // -----------------------------
    private void saveMemberToFirestore(String uid, String name, String relation, String userId, AlertDialog dialog) {
        Map<String, Object> memberData = new HashMap<>();
        memberData.put("name", name);
        memberData.put("relation", relation);
        memberData.put("uid", uid);
        memberData.put("added_at", Timestamp.now());

        // Save inside user’s subcollection using the UID as document id (idempotent)
        familyCollectionRef.document(uid)
                .set(memberData)
                .addOnSuccessListener(aVoid -> {
                    // Save globally for tracking (set owner & info)
                    Map<String, Object> registryData = new HashMap<>();
                    registryData.put("user_owner", userId);
                    registryData.put("name", name);
                    registryData.put("relation", relation);
                    registryData.put("added_at", Timestamp.now());

                    db.collection("rfid_registry").document(uid).set(registryData)
                            .addOnSuccessListener(aVoid2 -> {
                                Toast.makeText(this, "Member added successfully!", Toast.LENGTH_SHORT).show();
                                dialog.dismiss();
                                // familyList will refresh automatically via snapshot listener
                            })
                            .addOnFailureListener(e -> {
                                Toast.makeText(this, "Saved locally but failed to update registry: " + e.getMessage(), Toast.LENGTH_LONG).show();
                                dialog.dismiss();
                            });

                })
                .addOnFailureListener(e -> Toast.makeText(this, "Error saving member: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }
}

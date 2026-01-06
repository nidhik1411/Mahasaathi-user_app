package com.nidhi.mahasaathi_userside;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.List;
import java.util.Map;

public class FamilyAdapter extends RecyclerView.Adapter<FamilyAdapter.ViewHolder> {

    private final Context context;
    private final List<Map<String, Object>> familyList;
    private final FirebaseFirestore db;
    private final String userId;

    public FamilyAdapter(Context context, List<Map<String, Object>> familyList, FirebaseFirestore db, String userId) {
        this.context = context;
        this.familyList = familyList;
        this.db = db;
        this.userId = userId;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_family_member, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {

        Map<String, Object> member = familyList.get(position);

        String name = member.get("name") + "";
        String relation = member.get("relation") + "";
        String uid = member.get("uid") + "";

        holder.tvName.setText(name);
        holder.tvRelation.setText(relation);
        holder.tvUid.setText(uid);




        // DELETE BUTTON
        holder.btnDelete.setOnClickListener(v -> deleteMember(uid, position));

        // MISSING BUTTON
        holder.btnMissing.setOnClickListener(v -> showMissingConfirmDialog(uid, name, relation));
    }

    @Override
    public int getItemCount() {
        return familyList.size();
    }

    // -------------------------
    // DELETE MEMBER
    // -------------------------
    private void deleteMember(String uid, int position) {
        new AlertDialog.Builder(context)
                .setTitle("Remove Member?")
                .setMessage("Are you sure you want to remove this family member?")
                .setPositiveButton("Yes", (d, w) -> {
                    db.collection("users").document(userId)
                            .collection("family_members").document(uid)
                            .delete()
                            .addOnSuccessListener(aVoid -> {

                                db.collection("rfid_registry").document(uid).delete();

                                familyList.remove(position);
                                notifyItemRemoved(position);

                                Toast.makeText(context, "Member removed", Toast.LENGTH_SHORT).show();
                            })
                            .addOnFailureListener(e ->
                                    Toast.makeText(context, "Error deleting: " + e.getMessage(), Toast.LENGTH_SHORT).show());
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // -------------------------
    // MISSING PERSON REPORT
    // -------------------------
    private void showMissingConfirmDialog(String uid, String name, String relation) {

        new AlertDialog.Builder(context)
                .setTitle("Mark as Missing")
                .setMessage("Are you sure you want to report " + name + " as missing?")
                .setPositiveButton("Report", (d, w) -> sendMissingReport(uid, name, relation))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void sendMissingReport(String uid, String name, String relation) {

        Map<String, Object> report = new java.util.HashMap<>();
        report.put("uid", uid);
        report.put("name", name);
        report.put("relation", relation);
        report.put("reported_by", userId);
        report.put("reported_at", Timestamp.now());

        db.collection("missing_reports").document(uid)
                .set(report)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(context, "Missing report submitted!", Toast.LENGTH_LONG).show();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(context, "Error reporting missing: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvName, tvRelation, tvUid;
        ImageButton btnDelete, btnTrack, btnMissing;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tv_name);
            tvRelation = itemView.findViewById(R.id.tv_relation);
            tvUid = itemView.findViewById(R.id.tv_uid);
            btnDelete = itemView.findViewById(R.id.btn_delete);

            btnMissing = itemView.findViewById(R.id.btn_missing);
        }
    }
}

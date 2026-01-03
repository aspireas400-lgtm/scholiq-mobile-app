package com.scholiq.activity.common.pickuptransport.view;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.scholiq.R;
import com.scholiq.dto.transport.PickupAuthorization;

import java.util.List;

public class PickupAuthorizationAdapter extends RecyclerView.Adapter<PickupAuthorizationAdapter.ViewHolder> {

    private List<PickupAuthorization> authorizations;

    public PickupAuthorizationAdapter(List<PickupAuthorization> authorizations) {
        this.authorizations = authorizations;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_pickup_authorization, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        PickupAuthorization authorization = authorizations.get(position);

        // Student details
        holder.tvStudentName.setText(authorization.getStudentName());
        holder.tvRollNumber.setText("Roll No: " + authorization.getRollNumber());
        holder.tvClass.setText(authorization.getClassName() + " - " + authorization.getSection());
        holder.tvClassTeacher.setText("Class Teacher: " + authorization.getClassTeacher());

        // Parent details
        holder.tvFatherName.setText("Father: " + (authorization.getFatherName() != null ? authorization.getFatherName() : "N/A"));
        holder.tvMotherName.setText("Mother: " + (authorization.getMotherName() != null ? authorization.getMotherName() : "N/A"));
        holder.tvGuardianName.setText("Guardian: " + (authorization.getGuardianName() != null ? authorization.getGuardianName() : "N/A"));
        holder.tvParentContactNumber.setText("Parent: " + (authorization.getParentContactNumber() != null ? authorization.getParentContactNumber() : "N/A"));

        // Authorized person details
        holder.tvAuthorizedPersonName.setText(authorization.getAuthorizedPersonName());
        holder.tvRelationship.setText("Relationship: " + authorization.getRelationship());
        holder.tvContactNumber.setText("Contact: " + authorization.getContactNumber());
        holder.tvIdProofType.setText(authorization.getIdProofType());
        holder.tvIdProofNumber.setText("ID: " + authorization.getIdProofNumber());

        // Set photo if available
        if (authorization.getPhoto() != null && authorization.getPhoto().length > 0) {
            Bitmap bitmap = BitmapFactory.decodeByteArray(authorization.getPhoto(), 0, authorization.getPhoto().length);
            holder.ivPhoto.setImageBitmap(bitmap);
            holder.ivPhoto.setVisibility(View.VISIBLE);
        } else {
            holder.ivPhoto.setImageResource(R.drawable.ic_person_placeholder); // Add a placeholder image
            holder.ivPhoto.setVisibility(View.VISIBLE);
        }
    }

    @Override
    public int getItemCount() {
        return authorizations.size();
    }

    public void updateData(List<PickupAuthorization> newAuthorizations) {
        this.authorizations = newAuthorizations;
        notifyDataSetChanged();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvStudentName, tvRollNumber, tvClass, tvClassTeacher;
        TextView tvFatherName, tvMotherName, tvGuardianName, tvParentContactNumber;
        TextView tvAuthorizedPersonName, tvRelationship, tvContactNumber, tvIdProofType, tvIdProofNumber;
        ImageView ivPhoto;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);

            // Student details
            tvStudentName = itemView.findViewById(R.id.tvStudentName);
            tvRollNumber = itemView.findViewById(R.id.tvRollNumber);
            tvClass = itemView.findViewById(R.id.tvClass);
            tvClassTeacher = itemView.findViewById(R.id.tvClassTeacher);

            // Parent details
            tvFatherName = itemView.findViewById(R.id.tvFatherName);
            tvMotherName = itemView.findViewById(R.id.tvMotherName);
            tvGuardianName = itemView.findViewById(R.id.tvGuardianName);
            tvParentContactNumber = itemView.findViewById(R.id.tvParentContactNumber);

            // Authorized person details
            tvAuthorizedPersonName = itemView.findViewById(R.id.tvAuthorizedPersonName);
            tvRelationship = itemView.findViewById(R.id.tvRelationship);
            tvContactNumber = itemView.findViewById(R.id.tvContactNumber);
            tvIdProofType = itemView.findViewById(R.id.tvIdProofType);
            tvIdProofNumber = itemView.findViewById(R.id.tvIdProofNumber);

            // Photo
            ivPhoto = itemView.findViewById(R.id.ivPhoto);
        }
    }
}
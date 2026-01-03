package com.scholiq.activity.common.studyMaterial;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.text.format.DateUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.content.FileProvider;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;
import com.scholiq.R;
import com.scholiq.dto.StudyMaterial;

import java.io.File;
import java.io.FileOutputStream;
import java.util.List;

public class StudyMaterialAdapter extends RecyclerView.Adapter<StudyMaterialAdapter.ViewHolder> {
    private final Context context;
    private final List<StudyMaterial> studyMaterials;

    public StudyMaterialAdapter(Context context, List<StudyMaterial> studyMaterials) {
        this.context = context;
        this.studyMaterials = studyMaterials;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_study_material, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        StudyMaterial material = studyMaterials.get(position);

        // Set title with proper styling
        holder.titleTextView.setText(material.getTitle());
        
        // Set subject and type in chips
        holder.subjectChip.setText(material.getSubject());
        holder.typeChip.setText(material.getType());
        
        // Set description
        if (material.getDescription() != null && !material.getDescription().isEmpty()) {
            holder.descriptionTextView.setText(material.getDescription());
            holder.descriptionTextView.setVisibility(View.VISIBLE);
        } else {
            holder.descriptionTextView.setVisibility(View.GONE);
        }

        // Set metadata info
        String metadataText = String.format("By %s • %s", 
            material.getStaffName(),
            material.getCreationDateTime() != null ? 
                DateUtils.getRelativeTimeSpanString(material.getCreationDateTime().getTime()) : "");
        holder.metadataTextView.setText(metadataText);

        // Handle file preview
        if (material.getFileContent() != null && material.getFileContent().length > 0) {
            if (isPdfFile(material)) {
                holder.filePreviewImage.setImageResource(R.drawable.ic_pdf);
                holder.filePreviewImage.setVisibility(View.VISIBLE);
            } else if (isImageFile(material)) {
                Bitmap bitmap = BitmapFactory.decodeByteArray(material.getFileContent(), 0, material.getFileContent().length);
                holder.filePreviewImage.setImageBitmap(bitmap);
                holder.filePreviewImage.setVisibility(View.VISIBLE);
            } else {
                holder.filePreviewImage.setVisibility(View.GONE);
            }
        } else {
            holder.filePreviewImage.setVisibility(View.GONE);
        }

        // Set up download button
        holder.downloadButton.setOnClickListener(v -> handleDownload(material));

        // Set up card click
        holder.cardView.setOnClickListener(v -> handleCardClick(material));
    }

    private boolean isPdfFile(StudyMaterial material) {
        return material.getFileExtension() != null && 
               material.getFileExtension().toLowerCase().endsWith("pdf");
    }

    private boolean isImageFile(StudyMaterial material) {
        if (material.getFileExtension() == null) return false;
        String ext = material.getFileExtension().toLowerCase();
        return ext.endsWith("jpg") || ext.endsWith("jpeg") || 
               ext.endsWith("png") || ext.endsWith("gif");
    }

    private void handleDownload(StudyMaterial material) {
        try {
            if (material.getFileContent() == null || material.getFileContent().length == 0) {
                Toast.makeText(context, "No file content available", Toast.LENGTH_SHORT).show();
                return;
            }

            String fileName = material.getFileName() != null ? 
                            material.getFileName() : 
                            "study_material_" + material.getId() + "." + material.getFileExtension();

            // Create directory if it doesn't exist
            File cacheDir = new File(context.getCacheDir(), "study_materials");
            if (!cacheDir.exists()) {
                cacheDir.mkdirs();
            }

            // Save file
            File file = new File(cacheDir, fileName);
            try (FileOutputStream fos = new FileOutputStream(file)) {
                fos.write(material.getFileContent());
            }

            // Get content URI using FileProvider
            Uri contentUri = FileProvider.getUriForFile(
                context,
                "com.scholiq.fileprovider",
                file
            );

            // Create and configure intent
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            
            // Set the correct MIME type
            String mimeType;
            if (isPdfFile(material)) {
                mimeType = "application/pdf";
            } else if (isImageFile(material)) {
                mimeType = "image/*";
            } else {
                mimeType = "*/*";
            }
            
            intent.setDataAndType(contentUri, mimeType);

            // Verify that there's an app to handle this intent
            if (intent.resolveActivity(context.getPackageManager()) != null) {
                context.startActivity(intent);
            } else {
                Toast.makeText(context, "No app found to open this type of file", Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(context, "Error opening file: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void handleCardClick(StudyMaterial material) {
        // Handle card click - could show more details, open in full screen, etc.
        if (material.getSolutionUrl() != null && !material.getSolutionUrl().isEmpty()) {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(material.getSolutionUrl()));
            context.startActivity(intent);
        }
    }

    @Override
    public int getItemCount() {
        return studyMaterials.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final MaterialCardView cardView;
        final TextView titleTextView;
        final Chip subjectChip;
        final Chip typeChip;
        final TextView descriptionTextView;
        final TextView metadataTextView;
        final ImageView filePreviewImage;
        final MaterialButton downloadButton;

        ViewHolder(View itemView) {
            super(itemView);
            cardView = (MaterialCardView) itemView;
            titleTextView = itemView.findViewById(R.id.titleTextView);
            subjectChip = itemView.findViewById(R.id.subjectChip);
            typeChip = itemView.findViewById(R.id.typeChip);
            descriptionTextView = itemView.findViewById(R.id.descriptionTextView);
            metadataTextView = itemView.findViewById(R.id.metadataTextView);
            filePreviewImage = itemView.findViewById(R.id.fileImageView);
            downloadButton = itemView.findViewById(R.id.downloadButton);
        }
    }
}


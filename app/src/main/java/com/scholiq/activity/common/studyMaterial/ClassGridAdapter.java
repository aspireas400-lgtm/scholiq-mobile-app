package com.scholiq.activity.common.studyMaterial;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;
import com.scholiq.R;
import com.scholiq.dto.StudyMaterial;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ClassGridAdapter extends RecyclerView.Adapter<ClassGridAdapter.ViewHolder> {
    private final List<String> classNames;
    private final Map<String, Map<String, List<StudyMaterial>>> materialsMap;
    private final ClassSelectionListener listener;

    public interface ClassSelectionListener {
        void onClassSelected(String className, Map<String, List<StudyMaterial>> subjectsMap);
    }

    public ClassGridAdapter(Map<String, Map<String, List<StudyMaterial>>> materialsMap,
                          ClassSelectionListener listener) {
        this.materialsMap = materialsMap;
        this.listener = listener;
        this.classNames = new ArrayList<>(materialsMap.keySet());
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_class_grid, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        String className = classNames.get(position);
        Map<String, List<StudyMaterial>> subjectsMap = materialsMap.get(className);

        holder.classNameText.setText(className);
        
        // Count total materials
        int totalMaterials = 0;
        if (subjectsMap != null) {
            for (List<StudyMaterial> materials : subjectsMap.values()) {
                if (materials != null) {
                    totalMaterials += materials.size();
                }
            }
        }
        
        // Set subjects count
        int subjectsCount = subjectsMap != null ? subjectsMap.size() : 0;
        holder.subjectsCountText.setText(
            holder.itemView.getContext().getString(
                R.string.subjects_count_format, 
                subjectsCount,
                totalMaterials
            )
        );

        // Handle click
        holder.cardView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onClassSelected(className, subjectsMap);
            }
        });
    }

    @Override
    public int getItemCount() {
        return classNames.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final MaterialCardView cardView;
        final TextView classNameText;
        final TextView subjectsCountText;

        ViewHolder(View itemView) {
            super(itemView);
            cardView = (MaterialCardView) itemView;
            classNameText = itemView.findViewById(R.id.classNameText);
            subjectsCountText = itemView.findViewById(R.id.subjectsCountText);
        }
    }
} 
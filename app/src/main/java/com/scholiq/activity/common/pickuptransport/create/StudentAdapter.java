package com.scholiq.activity.common.pickuptransport.create;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import com.scholiq.dto.SchoolDetails;

import java.util.List;

public class StudentAdapter extends ArrayAdapter<SchoolDetails> {
    public StudentAdapter(Context context, List<SchoolDetails> students) {
        super(context, android.R.layout.simple_dropdown_item_1line, students);
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        View view = super.getView(position, convertView, parent);
        TextView text = (TextView) view.findViewById(android.R.id.text1);

        SchoolDetails student = getItem(position);
        if (student != null && student.getName() != null) {
            text.setText(student.getName());
        }
        return view;
    }
}
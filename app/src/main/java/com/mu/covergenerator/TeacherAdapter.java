package com.mu.covergenerator;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.util.List;

public class TeacherAdapter extends ArrayAdapter<Teacher> {
    private Context context;
    private List<Teacher> teachers;
    private String searchQuery = "";

    public TeacherAdapter(@NonNull Context context, @NonNull List<Teacher> teachers) {
        super(context, 0, teachers);
        this.context = context;
        this.teachers = teachers;
    }


    public void setSearchQuery(String query) {
        this.searchQuery = query != null ? query.trim().toLowerCase() : "";
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(R.layout.item_teacher, parent, false);
        }

        Teacher teacher = getItem(position);

        if (teacher != null) {
            TextView tvName = convertView.findViewById(R.id.tv_teacher_name);
            TextView tvDesig = convertView.findViewById(R.id.tv_teacher_desig);
            TextView tvCourseTitle = convertView.findViewById(R.id.tv_course_title);
            TextView tvCourseCode = convertView.findViewById(R.id.tv_course_code);


            String name = teacher.getName() != null ? teacher.getName() : "";
            tvName.setText(getHighlightedText(name, searchQuery));

            String desig = teacher.getDesignation() != null ? teacher.getDesignation() : "";
            tvDesig.setText("(" + desig + ")");


            String courseTitle = teacher.getDefaultCourseTitle() != null ? teacher.getDefaultCourseTitle() : "";
            if (!courseTitle.trim().isEmpty()) {
                tvCourseTitle.setVisibility(View.VISIBLE);
                tvCourseTitle.setText(getHighlightedText(courseTitle, searchQuery));
            } else {
                tvCourseTitle.setVisibility(View.GONE);
            }


            String courseCode = teacher.getDefaultCourseCode() != null ? teacher.getDefaultCourseCode() : "";
            tvCourseCode.setText(getHighlightedText(courseCode, searchQuery));
        }

        return convertView;
    }


    private CharSequence getHighlightedText(String fullText, String query) {
        if (query.isEmpty() || fullText.isEmpty()) {
            return fullText;
        }

        SpannableString spannable = new SpannableString(fullText);
        String lowerFullText = fullText.toLowerCase();

        int startPos = lowerFullText.indexOf(query);
        if (startPos != -1) {
            int endPos = startPos + query.length();

            int highlightColor = Color.parseColor("#007AFF");
            spannable.setSpan(new ForegroundColorSpan(highlightColor), startPos, endPos, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);


            spannable.setSpan(new StyleSpan(Typeface.BOLD), startPos, endPos, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        }

        return spannable;
    }
}
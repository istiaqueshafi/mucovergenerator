package com.mu.covergenerator;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.mu.covergenerator.db.CoverHistoryDao;
import com.mu.covergenerator.db.CoverHistoryDao.CoverRecord;
import com.mu.covergenerator.db.CoverHistoryDao.Stats;

import java.util.ArrayList;
import java.util.List;


public class HistoryActivity extends AppCompatActivity {

    private CoverHistoryDao dao;
    private final List<CoverRecord> items = new ArrayList<>();
    private HistoryAdapter adapter;

    private TextView tvSummary, tvEmpty;
    private EditText etSearch;
    private ListView lvHistory;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        dao = new CoverHistoryDao(this);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        tvSummary = findViewById(R.id.tv_history_summary);
        tvEmpty = findViewById(R.id.tv_history_empty);
        etSearch = findViewById(R.id.et_history_search);
        lvHistory = findViewById(R.id.lv_history);

        adapter = new HistoryAdapter();
        lvHistory.setAdapter(adapter);

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { reload(); }
            @Override public void afterTextChanged(Editable s) {}
        });

        lvHistory.setOnItemLongClickListener((parent, view, position, id) -> {
            confirmDelete(items.get(position));
            return true;
        });

        reload();
    }

    private void reload() {
        items.clear();
        items.addAll(dao.getHistory(etSearch.getText().toString()));
        adapter.notifyDataSetChanged();

        boolean empty = items.isEmpty();
        lvHistory.setVisibility(empty ? View.GONE : View.VISIBLE);
        tvEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);

        tvSummary.setText(buildSummary(dao.getStats()));
    }

    private String buildSummary(Stats s) {
        StringBuilder sb = new StringBuilder();
        sb.append("📊 Total covers: ").append(s.total)
                .append("   •   This month: ").append(s.thisMonth).append('\n');
        sb.append("📄 PDF: ").append(s.pdf)
                .append("   🖼 PNG: ").append(s.png)
                .append("   📤 Shared: ").append(s.share);
        if (!s.topTeacher.isEmpty()) {
            sb.append("\n👨‍🏫 Most used teacher: ").append(s.topTeacher)
                    .append(" (").append(s.topTeacherCount).append(')');
        }
        if (!s.topCourse.isEmpty()) {
            sb.append("\n📘 Most used course: ").append(s.topCourse)
                    .append(" (").append(s.topCourseCount).append(')');
        }
        if (!s.perDepartment.isEmpty()) {
            sb.append("\n🏫 By department: ").append(android.text.TextUtils.join("  |  ", s.perDepartment));
        }
        return sb.toString();
    }

    private void confirmDelete(CoverRecord record) {
        new AlertDialog.Builder(this)
                .setTitle("Delete this record?")
                .setMessage(titleOf(record) + "\n" + record.studentName)
                .setPositiveButton("Delete", (d, w) -> {
                    if (dao.delete(record.coverId)) {
                        Toast.makeText(this, "Deleted", Toast.LENGTH_SHORT).show();
                        reload();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private static String titleOf(CoverRecord r) {
        StringBuilder sb = new StringBuilder(r.reportType);
        if (r.reportNo != null && !r.reportNo.isEmpty()) sb.append(' ').append(r.reportNo);
        String course = !r.courseCode.isEmpty() ? r.courseCode : r.courseTitle;
        if (!course.isEmpty()) sb.append("  •  ").append(course);
        return sb.toString();
    }

    private class HistoryAdapter extends ArrayAdapter<CoverRecord> {
        HistoryAdapter() {
            super(HistoryActivity.this, 0, items);
        }

        @NonNull
        @Override
        public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
            if (convertView == null) {
                convertView = LayoutInflater.from(getContext()).inflate(R.layout.item_history, parent, false);
            }
            CoverRecord r = items.get(position);

            ((TextView) convertView.findViewById(R.id.tv_h_title)).setText(titleOf(r));

            String student = r.studentName + " (" + r.studentId + ")";
            if (r.batch != null && !r.batch.isEmpty()) student += "  •  Batch " + r.batch;
            if (r.members != null && !r.members.isEmpty()) student += "\nGroup: " + r.members;
            ((TextView) convertView.findViewById(R.id.tv_h_student)).setText(student);

            TextView tvTeacher = convertView.findViewById(R.id.tv_h_teacher);
            if (r.teacherName.isEmpty()) {
                tvTeacher.setVisibility(View.GONE);
            } else {
                tvTeacher.setVisibility(View.VISIBLE);
                tvTeacher.setText("Teacher: " + r.teacherName);
            }

            ((TextView) convertView.findViewById(R.id.tv_h_meta))
                    .setText(r.outputFormat + "  •  " + r.generatedAt);
            return convertView;
        }
    }
}

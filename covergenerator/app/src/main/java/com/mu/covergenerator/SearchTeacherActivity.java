package com.mu.covergenerator;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.recyclerview.widget.RecyclerView;


import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.mu.covergenerator.db.TeacherDao;

import java.util.ArrayList;
import java.util.List;

public class SearchTeacherActivity extends AppCompatActivity {
    private LinearLayout emptyStateView;
    private RecyclerView rvTeachers;
    private RecyclerView rvChips;
    private EditText etSearch;
    private Spinner spinnerDept;
    private ListView lvTeachers;

    private List<Teacher> filteredTeachersList = new ArrayList<>();
    private TeacherAdapter teacherAdapter;
    private GestureDetector swipeGestureDetector;

    // SQLite (DBMS layer)
    private TeacherDao teacherDao;
    private ListenerRegistration teachersListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_search_teacher); // setContentView

        teacherDao = new TeacherDao(this);


        etSearch = findViewById(R.id.et_search_teacher_page);
        spinnerDept = findViewById(R.id.spinner_department_page);
        lvTeachers = findViewById(R.id.lv_teachers_page);
        emptyStateView = findViewById(R.id.empty_state_view);


        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        View btnBack = findViewById(R.id.btn_back);
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }


        teacherAdapter = new TeacherAdapter(this, filteredTeachersList);
        lvTeachers.setAdapter(teacherAdapter);


        etSearch.requestFocus();
        etSearch.postDelayed(() -> {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.showSoftInput(etSearch, InputMethodManager.SHOW_IMPLICIT);
            }
        }, 100);


        setupDepartmentSpinner();
        loadTeachersFromFirestore();
        filterTeachers();
        setupSwipeGesture();


        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterTeachers();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });


        lvTeachers.setOnItemClickListener((parent, view, position, id) -> {
            Teacher selectedTeacher = filteredTeachersList.get(position);

            Intent resultIntent = new Intent();
            resultIntent.putExtra("teacher_name", selectedTeacher.getName());
            resultIntent.putExtra("teacher_designation", selectedTeacher.getDesignation());
            resultIntent.putExtra("teacher_dept", selectedTeacher.getDepartment());
            resultIntent.putExtra("course_title", selectedTeacher.getDefaultCourseTitle());
            resultIntent.putExtra("course_code", selectedTeacher.getDefaultCourseCode());

            setResult(RESULT_OK, resultIntent);
            finish();
        });
    }

    private void setupSwipeGesture() {
        swipeGestureDetector = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onFling(MotionEvent e1, MotionEvent e2, float velocityX, float velocityY) {
                if (e1 == null || e2 == null) return false;

                float dx = e2.getX() - e1.getX();
                float dy = e2.getY() - e1.getY();

                int minDistance = Math.round(100 * getResources().getDisplayMetrics().density);
                int maxOffPath = Math.round(150 * getResources().getDisplayMetrics().density);
                int minVelocity = Math.round(150 * getResources().getDisplayMetrics().density);

                if (Math.abs(dy) > maxOffPath) {
                    return false;
                }


                if (dx > minDistance && Math.abs(velocityX) > minVelocity) {
                    if (!isFinishing()) {
                        finish();
                    }
                    return true;
                }
                return false;
            }
        });
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        if (swipeGestureDetector != null) {
            swipeGestureDetector.onTouchEvent(ev);
        }
        return super.dispatchTouchEvent(ev);
    }

    @Override
    public void finish() {
        super.finish();
        overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right);
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void loadTeachersFromFirestore() {
        teachersListener = FirebaseFirestore.getInstance()
                .collection("Teachers")
                .addSnapshotListener((value, error) -> {
                    if (error != null || value == null) return;

                    List<Teacher> cloudTeachers = new ArrayList<>();
                    for (DocumentSnapshot doc : value.getDocuments()) {
                        String name = doc.getString("name");
                        if (name == null) continue;

                        String desig = doc.getString("designation");
                        String dept = doc.getString("department");
                        String courseTitle = doc.getString("courseTitle");
                        String courseCode = doc.getString("courseCode");

                        cloudTeachers.add(new Teacher(
                                name,
                                desig != null ? desig : "",
                                dept != null ? dept : "",
                                courseTitle != null ? courseTitle : "",
                                courseCode != null ? courseCode : ""
                        ));
                    }

                    // Firebase -> SQLite, then re-run the SQL search
                    teacherDao.syncFromCloud(cloudTeachers);
                    filterTeachers();
                });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (teachersListener != null) {
            teachersListener.remove();
        }
    }

    private void setupDepartmentSpinner() {
        String[] depts = {"All Departments", "CSE", "EEE", "Business Administration", "Law and Justice", "English"};
        spinnerDept.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, depts));

        spinnerDept.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                filterTeachers();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void filterTeachers() {
        if (spinnerDept.getSelectedItem() == null) return;

        String dept = spinnerDept.getSelectedItem().toString().trim();
        String query = etSearch.getText().toString().trim();


        List<Teacher> result = teacherDao.search(dept, query);
        filteredTeachersList.clear();
        filteredTeachersList.addAll(result);

        if (teacherAdapter != null) {
            teacherAdapter.setSearchQuery(query.toLowerCase());
            teacherAdapter.notifyDataSetChanged();
        }


        if (lvTeachers != null && emptyStateView != null) {
            if (filteredTeachersList.isEmpty()) {
                lvTeachers.setVisibility(View.GONE);
                emptyStateView.setVisibility(View.VISIBLE);
            } else {
                lvTeachers.setVisibility(View.VISIBLE);
                emptyStateView.setVisibility(View.GONE);
            }
        }
    } }
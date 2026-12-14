package com.mu.covergenerator;  //shafi

import android.Manifest;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.io.IOException;
import android.os.Environment;
import android.content.Intent;
import android.app.DatePickerDialog;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.GestureDetector;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Filter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.text.InputType;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.RelativeSizeSpan;
import android.text.style.StyleSpan;
import android.text.style.SuperscriptSpan;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.mu.covergenerator.db.CoverHistoryDao;
import com.mu.covergenerator.db.TeacherDao;

import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends AppCompatActivity implements NavigationView.OnNavigationItemSelectedListener {
    private View bottomNavigation;
    private static final int PERMISSION_REQUEST_CODE = 100;

    private DrawerLayout drawerLayout;
    private NavigationView navigationView;
    private View printableCoverLayout;


    private static final String TYPE_PROPOSAL = "Project Proposal";
    private static final int MAX_EXTRA_MEMBERS = 5;
    private View cardClassicCover, cardProposalCover, proposalCoverLayout, cardGroupMembers;
    private LinearLayout llExtraMembers, pvMembers;
    private AutoCompleteTextView etStudentDept;
    private EditText etStudentSection;
    private TextView pvCourseTitle, pvCourseCode, pvProjectTitle, pvTeacherName, pvTeacherDesigDept,
            pvBatchSection, pvStudentDept, pvSubmitted;
    private String defaultTopicHint = "";
    private boolean restoringGroup = false;

    private androidx.activity.result.ActivityResultLauncher<Intent> searchTeacherLauncher;
    private AutoCompleteTextView autoReportType;
    private EditText etAssignmentNumber, etCourseTitle, etCourseCode;
    private EditText etTeacherName, etTeacherDesignation, etTeacherDept;
    private EditText etStudentName, etStudentId, etStudentBatch;
    private EditText etAssignmentTopic;
    private EditText etExperimentName;
    private EditText etSubmissionDate;
    private EditText etSearchTeacher;

    private TextView tvAssignmentNumber, tvCourseTitle, tvCourseCode;
    private TextView tvTeacherName, tvTeacherDesignation, tvTeacherDept;
    private TextView tvStudentName, tvStudentId, tvStudentDept, tvStudentBatch;
    private TextView tvAssignmentTopic;
    private TextView tvPreviewExperiment;
    private TextView tvSubmissionDate;

    private Spinner spinnerDept;
    private ListView lvTeachers;

    private List<Teacher> filteredTeachersList = new ArrayList<>();

    private TeacherAdapter teacherAdapter;

    // SQLite (DBMS layer)
    private TeacherDao teacherDao;
    private CoverHistoryDao historyDao;

    private GestureDetector swipeGestureDetector;
    private boolean isSwipeNavigating = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(
                androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_NO
        );

        super.onCreate(savedInstanceState);



        setContentView(R.layout.activity_main);
        bottomNavigation = findViewById(R.id.bottom_navigation);

        View rootView = findViewById(android.R.id.content);
        rootView.getViewTreeObserver().addOnGlobalLayoutListener(() -> {
            Rect r = new Rect();
            rootView.getWindowVisibleDisplayFrame(r);
            int screenHeight = rootView.getRootView().getHeight();
            int keypadHeight = screenHeight - r.bottom;


            if (keypadHeight > screenHeight * 0.15) {
                if (bottomNavigation != null && bottomNavigation.getVisibility() != View.GONE) {
                    bottomNavigation.setVisibility(View.GONE);
                }
            } else {

                if (bottomNavigation != null && bottomNavigation.getVisibility() != View.VISIBLE) {
                    bottomNavigation.setVisibility(View.VISIBLE);
                }
            }
        });


        searchTeacherLauncher = registerForActivityResult(
                new androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                        Intent data = result.getData();
                        String name = data.getStringExtra("teacher_name");
                        String desig = data.getStringExtra("teacher_designation");
                        String dept = data.getStringExtra("teacher_dept");
                        String courseTitle = data.getStringExtra("course_title");
                        String courseCode = data.getStringExtra("course_code");

                        if (name != null) etTeacherName.setText(name);
                        if (desig != null) etTeacherDesignation.setText(desig);
                        if (dept != null) etTeacherDept.setText("Department of " + dept);
                        if (courseTitle != null) etCourseTitle.setText(courseTitle);
                        if (courseCode != null) etCourseCode.setText(courseCode);

                    }
                }
        );

        checkAndRequestPermissions();

        drawerLayout = findViewById(R.id.drawer_layout);
        printableCoverLayout = findViewById(R.id.printable_cover_layout);

        cardClassicCover = findViewById(R.id.card_classic_cover);
        cardProposalCover = findViewById(R.id.card_proposal_cover);
        proposalCoverLayout = findViewById(R.id.printable_proposal_layout);
        cardGroupMembers = findViewById(R.id.card_group_members);
        llExtraMembers = findViewById(R.id.ll_extra_members);
        etStudentDept = findViewById(R.id.et_student_dept);
        etStudentSection = findViewById(R.id.et_student_section);
        pvMembers = findViewById(R.id.pv_members);
        pvCourseTitle = findViewById(R.id.pv_course_title);
        pvCourseCode = findViewById(R.id.pv_course_code);
        pvProjectTitle = findViewById(R.id.pv_project_title);
        pvTeacherName = findViewById(R.id.pv_teacher_name);
        pvTeacherDesigDept = findViewById(R.id.pv_teacher_desig_dept);
        pvBatchSection = findViewById(R.id.pv_batch_section);
        pvStudentDept = findViewById(R.id.pv_student_dept);
        pvSubmitted = findViewById(R.id.pv_submitted);

        navigationView = findViewById(R.id.navigation_view);
        if (navigationView != null) {
            navigationView.setNavigationItemSelectedListener(this);
        }



        BottomNavigationView bottomNavigationView = findViewById(R.id.bottom_navigation);
        if (bottomNavigationView != null) {
            bottomNavigationView.setOnItemSelectedListener(item -> {
                int itemId = item.getItemId();

                if (itemId == R.id.nav_home) {
                    if (drawerLayout != null && drawerLayout.isDrawerOpen(GravityCompat.START)) {
                        drawerLayout.closeDrawer(GravityCompat.START);
                    }
                    return true;

                } else if (itemId == R.id.nav_search) {
                    Intent intent = new Intent(MainActivity.this, SearchTeacherActivity.class);
                    searchTeacherLauncher.launch(intent);
                    overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left);
                    return true;

                } else if (itemId == R.id.nav_download) {
                    showDownloadBottomSheet();
                    return true;


                } else if (itemId == R.id.nav_settings) {
                    Intent intent = new Intent(MainActivity.this, SettingsActivity.class);
                    startActivity(intent);
                    return true;
                }

                return false;
            });

        }

        autoReportType = findViewById(R.id.auto_complete_report_type);
        etAssignmentNumber = findViewById(R.id.et_assignment_number);
        etCourseTitle = findViewById(R.id.et_course_title);
        etCourseCode = findViewById(R.id.et_course_code);
        etTeacherName = findViewById(R.id.et_teacher_name);
        etTeacherDesignation = findViewById(R.id.et_teacher_designation);
        etTeacherDept = findViewById(R.id.et_teacher_department);
        etStudentName = findViewById(R.id.et_student_name);
        etStudentId = findViewById(R.id.et_student_id);
        etStudentBatch = findViewById(R.id.et_student_batch);
        etAssignmentTopic = findViewById(R.id.et_assignment_topic);
        etExperimentName = findViewById(R.id.et_experiment_name);
        etSubmissionDate = findViewById(R.id.et_submission_date);
        etSearchTeacher = findViewById(R.id.et_search_teacher);

        tvAssignmentNumber = findViewById(R.id.tv_assignment_number);
        tvCourseTitle = findViewById(R.id.tv_preview_course_title);
        tvCourseCode = findViewById(R.id.tv_preview_course_code);
        tvTeacherName = findViewById(R.id.tv_preview_teacher_name);
        tvTeacherDesignation = findViewById(R.id.tv_preview_teacher_designation);
        tvTeacherDept = findViewById(R.id.tv_preview_teacher_dept);
        tvStudentName = findViewById(R.id.tv_preview_student_name);
        tvStudentId = findViewById(R.id.tv_preview_student_id);
        tvStudentDept = findViewById(R.id.tv_preview_student_dept);
        tvStudentBatch = findViewById(R.id.tv_preview_student_batch);
        tvAssignmentTopic = findViewById(R.id.tv_assignment_topic);
        tvPreviewExperiment = findViewById(R.id.tv_preview_experiment);
        tvSubmissionDate = findViewById(R.id.tv_submission_date);

        spinnerDept = findViewById(R.id.spinner_department);
        lvTeachers = findViewById(R.id.lv_teachers);

        ImageButton btnOpenDrawer = findViewById(R.id.btn_open_drawer);

        teacherDao = new TeacherDao(this);
        historyDao = new CoverHistoryDao(this);

        setupReportTypeSpinner();
        setupTeacherList();
        setupTextWatchers();
        setupStudentDeptDropdown();
        setupDepartmentSpinner();
        setupTeacherSearch();
        setupDatePicker();
        setupClassicTemplate();
        setupProposalTemplate();
        setupAssignmentTemplate2();
        setupLabReportTemplate2();
        setupSwipeGesture();
        loadSavedTemplate();
        loadTeachersFromFirebase();

        if (btnOpenDrawer != null) {
            btnOpenDrawer.setOnClickListener(v ->
                    drawerLayout.openDrawer(GravityCompat.START)
            );
        }

        View btnCloseDrawer = findViewById(R.id.btn_close_drawer);
        if (btnCloseDrawer != null) {
            btnCloseDrawer.setOnClickListener(v ->
                    drawerLayout.closeDrawer(GravityCompat.START)
            );
        }

        View btnRequestTeacher = findViewById(R.id.btn_request_teacher);
        if (btnRequestTeacher != null) {
            btnRequestTeacher.setOnClickListener(v -> {
                drawerLayout.closeDrawer(GravityCompat.START);
                showAddTeacherDialog();
            });
        }

        View btnHistory = findViewById(R.id.btn_open_history);
        if (btnHistory != null) {
            btnHistory.setOnClickListener(v -> {
                drawerLayout.closeDrawer(GravityCompat.START);
                startActivity(new Intent(MainActivity.this, HistoryActivity.class));
            });
        }

        View btnAdminPanel = findViewById(R.id.btn_admin_panel);
        if (btnAdminPanel != null) {
            btnAdminPanel.setOnClickListener(v -> showAdminLoginDialog());
        }



        TextView btnSaveTemplate = findViewById(R.id.btn_save_template);
        if (btnSaveTemplate != null) {
            btnSaveTemplate.setOnClickListener(v -> saveCustomTemplate());
        }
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


                if (dx < -minDistance && Math.abs(velocityX) > minVelocity) {
                    if (drawerLayout != null && drawerLayout.isDrawerOpen(GravityCompat.START)) {
                        drawerLayout.closeDrawer(GravityCompat.START);
                        return true;
                    }
                    if (!isSwipeNavigating) {
                        isSwipeNavigating = true;
                        Intent intent = new Intent(MainActivity.this, SearchTeacherActivity.class);
                        searchTeacherLauncher.launch(intent);
                        overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left);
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
    protected void onResume() {
        super.onResume();
        isSwipeNavigating = false;
    }


    @Override
    public void onBackPressed() {
        if (drawerLayout != null && drawerLayout.isDrawerOpen(GravityCompat.START)) {
            drawerLayout.closeDrawer(GravityCompat.START);
        } else {
            super.onBackPressed();
        }
    }

    private void openDrawerAndFocusSearch() {
        if (drawerLayout != null) {
            drawerLayout.openDrawer(GravityCompat.START);
        }
        if (etSearchTeacher != null) {
            etSearchTeacher.requestFocus();
            etSearchTeacher.postDelayed(() -> {
                InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
                if (imm != null) {
                    imm.showSoftInput(etSearchTeacher, InputMethodManager.SHOW_IMPLICIT);
                }
            }, 200);
        }
    }


    @Override
    public boolean onNavigationItemSelected(@NonNull MenuItem item) {
        int itemId = item.getItemId();

        if (itemId == R.id.nav_search) {
            if (drawerLayout != null) {
                drawerLayout.closeDrawer(GravityCompat.START);
            }
            Intent intent = new Intent(MainActivity.this, SearchTeacherActivity.class);
            startActivity(intent);
            return true;
        } else if (itemId == R.id.nav_download) {
            if (drawerLayout != null) {
                drawerLayout.closeDrawer(GravityCompat.START);
            }
            showDownloadBottomSheet();
            return true;
        }
        if (drawerLayout != null) {
            drawerLayout.closeDrawer(GravityCompat.START);
        }
        return true;
    }

    private void showDownloadBottomSheet() {
        com.google.android.material.bottomsheet.BottomSheetDialog bottomSheetDialog =
                new com.google.android.material.bottomsheet.BottomSheetDialog(this);

        View sheetView = getLayoutInflater().inflate(R.layout.bottom_sheet_download, null);
        bottomSheetDialog.setContentView(sheetView);

        View btnPdf = sheetView.findViewById(R.id.btn_bs_download_pdf);
        View btnPng = sheetView.findViewById(R.id.btn_bs_download_png);
        View btnShare = sheetView.findViewById(R.id.btn_bs_share);

        btnPdf.setOnClickListener(v -> {
            bottomSheetDialog.dismiss();
            onPdfClick(v);
        });

        btnPng.setOnClickListener(v -> {
            bottomSheetDialog.dismiss();
            onPngClick(v);
        });

        btnShare.setOnClickListener(v -> {
            bottomSheetDialog.dismiss();
            shareCoverViaWhatsApp();
        });

        bottomSheetDialog.show();
    }

    private void shareCoverViaWhatsApp() {
        try {
            Bitmap bitmap = getActiveCoverBitmap();
            String fileName = "MU_Cover_" + System.currentTimeMillis() + ".png";

            ContentValues values = new ContentValues();
            values.put(MediaStore.Images.Media.DISPLAY_NAME, fileName);
            values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");

            Uri imageUri = getContentResolver().insert(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    values
            );

            if (imageUri == null) {
                Toast.makeText(this, "Unable to create image", Toast.LENGTH_SHORT).show();
                return;
            }

            OutputStream outputStream = getContentResolver().openOutputStream(imageUri);
            if (outputStream == null) {
                Toast.makeText(this, "Unable to save image", Toast.LENGTH_SHORT).show();
                return;
            }

            bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream);
            outputStream.close();
            logCoverToDatabase(CoverHistoryDao.FORMAT_SHARE);

            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("image/png");
            shareIntent.putExtra(Intent.EXTRA_STREAM, imageUri);
            shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            shareIntent.setPackage("com.whatsapp");

            if (shareIntent.resolveActivity(getPackageManager()) != null) {
                startActivity(shareIntent);
            } else {
                Intent fallbackIntent = new Intent(Intent.ACTION_SEND);
                fallbackIntent.setType("image/png");
                fallbackIntent.putExtra(Intent.EXTRA_STREAM, imageUri);
                fallbackIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

                startActivity(Intent.createChooser(fallbackIntent, "Share Cover Page"));
            }

        } catch (Exception e) {
            Toast.makeText(this, "Unable to share image", Toast.LENGTH_LONG).show();
            e.printStackTrace();
        }
    }

    private void showAdminLoginDialog() {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_admin_login, null);

        EditText etEmail = dialogView.findViewById(R.id.et_admin_email);
        EditText etPassword = dialogView.findViewById(R.id.et_admin_password);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Admin Login")
                .setView(dialogView)
                .setPositiveButton("Login", null)
                .setNegativeButton("Cancel", null)
                .create();

        dialog.setOnShowListener(dialogInterface -> {
            Button loginButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE);

            loginButton.setOnClickListener(v -> {
                String email = etEmail.getText().toString().trim();
                String password = etPassword.getText().toString();

                if (email.isEmpty()) {
                    etEmail.setError("Enter your email");
                    return;
                }

                if (password.isEmpty()) {
                    etPassword.setError("Enter your password");
                    return;
                }

                loginButton.setEnabled(false);
                loginButton.setText("Signing in...");

                FirebaseAuth.getInstance()
                        .signInWithEmailAndPassword(email, password)
                        .addOnCompleteListener(task -> {
                            if (task.isSuccessful()) {
                                dialog.dismiss();
                                startActivity(new Intent(MainActivity.this, AdminActivity.class));
                            } else {
                                loginButton.setEnabled(true);
                                loginButton.setText("Login");

                                String errorMessage = task.getException() != null
                                        ? task.getException().getMessage()
                                        : "Login failed";

                                Toast.makeText(MainActivity.this, errorMessage, Toast.LENGTH_LONG).show();
                            }
                        });
            });
        });

        dialog.show();
    }

    private void loadTeachersFromFirebase() {
        FirebaseFirestore.getInstance()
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

                    // Firebase -> SQLite
                    teacherDao.syncFromCloud(cloudTeachers);
                    filterTeachers();
                });
    }

    private void showAddTeacherDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_add_teacher, null);

        builder.setView(dialogView);

        EditText etName = dialogView.findViewById(R.id.et_req_teacher_name);
        EditText etDesig = dialogView.findViewById(R.id.et_req_teacher_designation);
        EditText etDept = dialogView.findViewById(R.id.et_req_teacher_dept);
        EditText etCourse = dialogView.findViewById(R.id.et_req_course_title);
        EditText etCode = dialogView.findViewById(R.id.et_req_course_code);

        builder.setTitle("New Faculty Request")
                .setPositiveButton("Submit", (dialog, which) -> {
                    String name = etName.getText().toString().trim();
                    String desig = etDesig.getText().toString().trim();
                    String dept = etDept.getText().toString().trim();
                    String course = etCourse.getText().toString().trim();
                    String code = etCode.getText().toString().trim();

                    if (!name.isEmpty() && !dept.isEmpty()) {
                        sendTeacherRequestToFirebase(name, desig, dept, course, code);
                    } else {
                        Toast.makeText(this, "Please enter the faculty name and department", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss());

        builder.create().show();
    }

    private void sendTeacherRequestToFirebase(String name, String desig, String dept, String course, String code) {
        // Quick SQL check first, so a duplicate is caught even without internet
        if (teacherDao.isAssigned(name, code)) {
            Toast.makeText(this, "This teacher is already assigned to this course!", Toast.LENGTH_LONG).show();
            return;
        }

        FirebaseFirestore db = FirebaseFirestore.getInstance();

        db.collection("Teachers")
                .whereEqualTo("name", name)
                .whereEqualTo("courseCode", code)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (!querySnapshot.isEmpty()) {
                        Toast.makeText(this, "This teacher is already assigned to this course!", Toast.LENGTH_LONG).show();
                        return;
                    }

                    Map<String, Object> teacherMap = new HashMap<>();
                    teacherMap.put("name", name);
                    teacherMap.put("designation", desig);
                    teacherMap.put("department", dept);
                    teacherMap.put("courseTitle", course);
                    teacherMap.put("courseCode", code);
                    teacherMap.put("status", "pending");

                    db.collection("TeacherRequests")
                            .add(teacherMap)
                            .addOnSuccessListener(documentReference -> {
                                Toast.makeText(this, "Teacher request submitted successfully!", Toast.LENGTH_LONG).show();
                            })
                            .addOnFailureListener(e -> {
                                Toast.makeText(this, "Failed to submit request: " + e.getMessage(), Toast.LENGTH_LONG).show();
                            });
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Unable to check existing teachers: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }


    //  Project Proposal (group cover) template


    private boolean isProposalMode() {
        return TYPE_PROPOSAL.equals(autoReportType.getText().toString().trim());
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void setupClassicTemplate() {
        tvClassicMembers = findViewById(R.id.tv_classic_members);

        printableCoverLayout.addOnLayoutChangeListener((v, l, t, r, b, oldL, oldT, oldR, oldB) -> {
            int w = r - l;
            if (w <= 0) return;
            int wantedHeight = Math.round(w * 842f / 595f);
            ViewGroup.LayoutParams lp = v.getLayoutParams();
            if (lp.height != wantedHeight) {
                lp.height = wantedHeight;
                v.setLayoutParams(lp);
            }
            if (w != (oldR - oldL) || (b - t) != (oldB - oldT)) scheduleA4Fit(v, classicFitRoot());
        });


        EditText[] sources = {etCourseTitle, etCourseCode, etAssignmentNumber, etAssignmentTopic,
                etTeacherName, etTeacherDesignation, etTeacherDept,
                etStudentName, etStudentId, etStudentBatch, etExperimentName, etSubmissionDate};
        for (EditText e : sources) {
            e.addTextChangedListener(new SimpleTextWatcher(s -> refreshClassicPreview()));
        }
        refreshClassicPreview();
    }

    private void setupProposalTemplate() {
        defaultTopicHint = etAssignmentTopic.getHint() != null ? etAssignmentTopic.getHint().toString() : "";


        TextView lblTo = findViewById(R.id.pv_label_to);
        TextView lblBy = findViewById(R.id.pv_label_by);
        lblTo.setPaintFlags(lblTo.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
        lblBy.setPaintFlags(lblBy.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);


        proposalCoverLayout.addOnLayoutChangeListener((v, l, t, r, b, oldL, oldT, oldR, oldB) -> {
            int w = r - l;
            if (w <= 0) return;
            int wantedHeight = Math.round(w * 842f / 595f);
            ViewGroup.LayoutParams lp = v.getLayoutParams();
            if (lp.height != wantedHeight) {
                lp.height = wantedHeight;
                v.setLayoutParams(lp);
            }
            if (w != (oldR - oldL) || (b - t) != (oldB - oldT)) scheduleA4Fit(v, proposalFitRoot());
        });


        EditText[] sources = {etCourseTitle, etCourseCode, etTeacherName, etTeacherDesignation, etTeacherDept,
                etStudentName, etStudentId, etStudentBatch, etAssignmentTopic, etSubmissionDate};
        for (EditText e : sources) {
            e.addTextChangedListener(new SimpleTextWatcher(s -> refreshProposalPreview()));
        }
        etStudentDept.addTextChangedListener(new SimpleTextWatcher(s -> onGroupChanged()));
        etStudentSection.addTextChangedListener(new SimpleTextWatcher(s -> onGroupChanged()));

        findViewById(R.id.btn_add_member).setOnClickListener(v -> {
            if (llExtraMembers.getChildCount() >= MAX_EXTRA_MEMBERS) {
                Toast.makeText(this, "Maximum " + (MAX_EXTRA_MEMBERS + 1) + " members", Toast.LENGTH_SHORT).show();
            } else {
                addMemberRow("", "");
            }
        });

        loadGroupData();
    }

    private void addMemberRow(String name, String id) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rowLp.bottomMargin = dp(8);
        row.setLayoutParams(rowLp);

        EditText etName = newMemberField("Member name", 2f, name,
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        EditText etId = newMemberField("ID", 1.4f, id, InputType.TYPE_CLASS_TEXT);

        TextView remove = new TextView(this);
        remove.setText("✕");
        remove.setTextSize(16);
        remove.setTextColor(0xFFDC2626);
        remove.setPadding(dp(10), dp(8), dp(4), dp(8));
        remove.setOnClickListener(v -> {
            llExtraMembers.removeView(row);
            onGroupChanged();
        });

        row.addView(etName);
        row.addView(etId);
        row.addView(remove);
        llExtraMembers.addView(row);
        onGroupChanged();
    }

    private EditText newMemberField(String hint, float weight, String text, int inputType) {
        EditText e = new EditText(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(46), weight);
        lp.setMarginEnd(dp(6));
        e.setLayoutParams(lp);
        e.setHint(hint);
        e.setText(text);
        e.setTextSize(13);
        e.setTextColor(0xFF111111);
        e.setHintTextColor(0xFF94A3B8);
        e.setBackgroundResource(R.drawable.bg_input_field);
        e.setPadding(dp(12), 0, dp(10), 0);
        e.setSingleLine(true);
        e.setInputType(inputType);
        e.addTextChangedListener(new SimpleTextWatcher(s -> onGroupChanged()));
        return e;
    }

    private void onGroupChanged() {
        if (restoringGroup) return;
        refreshProposalPreview();
        refreshClassicPreview();
        refreshLab2Preview();
        saveGroupData();
    }


    private List<String[]> collectExtraMembers() {
        List<String[]> result = new ArrayList<>();
        for (int i = 0; i < llExtraMembers.getChildCount(); i++) {
            LinearLayout row = (LinearLayout) llExtraMembers.getChildAt(i);
            String name = ((EditText) row.getChildAt(0)).getText().toString().trim();
            String id = ((EditText) row.getChildAt(1)).getText().toString().trim();
            if (!name.isEmpty() || !id.isEmpty()) {
                result.add(new String[]{name, id});
            }
        }
        return result;
    }


    private List<String[]> collectMembers() {
        List<String[]> all = new ArrayList<>();
        String name = etStudentName.getText().toString().trim();
        String id = etStudentId.getText().toString().trim();
        if (!name.isEmpty() || !id.isEmpty()) {
            all.add(new String[]{name, id});
        }
        all.addAll(collectExtraMembers());
        return all;
    }

    private void saveGroupData() {
        StringBuilder sb = new StringBuilder();
        for (String[] m : collectExtraMembers()) {
            if (sb.length() > 0) sb.append('\n');
            sb.append(m[0].replace('\n', ' ').replace('\t', ' '))
                    .append('\t')
                    .append(m[1].replace('\n', ' ').replace('\t', ' '));
        }
        getSharedPreferences("CoverPrefs", MODE_PRIVATE).edit()
                .putString("group_members", sb.toString())
                .putString("student_dept", etStudentDept.getText().toString())
                .putString("student_section", etStudentSection.getText().toString())
                .apply();
    }

    private void loadGroupData() {
        SharedPreferences prefs = getSharedPreferences("CoverPrefs", MODE_PRIVATE);
        restoringGroup = true;
        try {
            if (prefs.contains("student_dept")) {
                etStudentDept.setText(prefs.getString("student_dept", "CSE"), false);
            }
            etStudentSection.setText(prefs.getString("student_section", ""));

            llExtraMembers.removeAllViews();
            String raw = prefs.getString("group_members", "");
            if (!raw.isEmpty()) {
                for (String line : raw.split("\n")) {
                    String[] parts = line.split("\t", -1);
                    addMemberRow(parts[0], parts.length > 1 ? parts[1] : "");
                }
            }
        } finally {
            restoringGroup = false;
        }
        refreshProposalPreview();
    }

    private void refreshProposalPreview() {
        if (pvMembers == null) return;

        pvCourseTitle.setText(labelValue("Course Title: ", etCourseTitle.getText().toString().trim()));
        pvCourseCode.setText(labelValue("Course Code: ", etCourseCode.getText().toString().trim()));

        String topic = etAssignmentTopic.getText().toString().trim();
        pvProjectTitle.setVisibility(topic.isEmpty() ? View.GONE : View.VISIBLE);
        pvProjectTitle.setText(labelValue("Project Title: ", topic));

        // Submitted To
        pvTeacherName.setText(etTeacherName.getText().toString().trim());
        String desig = etTeacherDesignation.getText().toString().trim();
        String dept = etTeacherDept.getText().toString().trim();
        String line = desig.isEmpty() ? dept : (dept.isEmpty() ? desig : desig + ", " + dept);
        pvTeacherDesigDept.setText(line);
        pvTeacherDesigDept.setVisibility(line.isEmpty() ? View.GONE : View.VISIBLE);

        // Submitted By:
        List<String[]> members = collectMembers();
        float size = members.size() <= 3 ? 11f : (members.size() <= 5 ? 10f : 9f);
        pvMembers.removeAllViews();
        for (String[] m : members) {
            TextView tv = new TextView(this);
            tv.setTypeface(Typeface.SERIF);
            tv.setTextColor(0xFF000000);
            tv.setTextSize(size);
            String text = m[0];
            if (!m[1].isEmpty()) text += (text.isEmpty() ? "" : "\n") + "ID: " + m[1];
            tv.setText(text);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(3);
            pvMembers.addView(tv, lp);
        }


        String batch = etStudentBatch.getText().toString().trim();
        String section = etStudentSection.getText().toString().trim();
        SpannableStringBuilder bs = new SpannableStringBuilder();
        if (!batch.isEmpty()) {
            bs.append("Batch: ").append(superscriptOrdinal(batch));
        }
        if (!section.isEmpty()) {
            if (bs.length() > 0) bs.append(" || ");
            bs.append("Section: ").append(section);
        }
        pvBatchSection.setText(bs);
        pvBatchSection.setVisibility(bs.length() == 0 ? View.GONE : View.VISIBLE);

        String studentDept = etStudentDept.getText().toString().trim();
        if (!studentDept.isEmpty() && !studentDept.toLowerCase().startsWith("department")) {
            studentDept = "Department of " + studentDept;
        }
        pvStudentDept.setText(studentDept);
        pvStudentDept.setVisibility(studentDept.isEmpty() ? View.GONE : View.VISIBLE);

        pvSubmitted.setText("Submitted on " + etSubmissionDate.getText().toString().trim());
        scheduleA4Fit(proposalCoverLayout, proposalFitRoot());
    }

    private CharSequence labelValue(String label, String value) {
        SpannableStringBuilder sb = new SpannableStringBuilder(label);
        sb.setSpan(new StyleSpan(Typeface.BOLD), 0, label.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.append(value);
        return sb;
    }


    private CharSequence superscriptOrdinal(String text) {
        SpannableStringBuilder out = new SpannableStringBuilder();
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("(?<=\\d)(st|nd|rd|th)\\b", java.util.regex.Pattern.CASE_INSENSITIVE)
                .matcher(text);
        int last = 0;
        while (m.find()) {
            out.append(text.substring(last, m.start()));
            int start = out.length();
            out.append(m.group());
            out.setSpan(new SuperscriptSpan(), start, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            out.setSpan(new RelativeSizeSpan(0.7f), start, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            last = m.end();
        }
        out.append(text.substring(last));
        return out;
    }


    private ViewGroup classicFitRoot() {
        return printableCoverLayout instanceof ViewGroup ? (ViewGroup) printableCoverLayout : null;
    }

    private ViewGroup lab2FitRoot() {
        return (printableLab2Layout instanceof ViewGroup && ((ViewGroup) printableLab2Layout).getChildCount() > 0
                && ((ViewGroup) printableLab2Layout).getChildAt(0) instanceof ViewGroup)
                ? (ViewGroup) ((ViewGroup) printableLab2Layout).getChildAt(0) : null;
    }

    private ViewGroup proposalFitRoot() {
        return (proposalCoverLayout instanceof ViewGroup && ((ViewGroup) proposalCoverLayout).getChildCount() > 0
                && ((ViewGroup) proposalCoverLayout).getChildAt(0) instanceof ViewGroup)
                ? (ViewGroup) ((ViewGroup) proposalCoverLayout).getChildAt(0) : null;
    }


    private void scheduleA4Fit(View page, ViewGroup root) {
        if (page == null || root == null) return;
        page.post(() -> A4Fitter.fit(page, root));
    }


    private void fitActiveCoverNow() {
        if (isAssignmentTemplate2Mode()) return;
        if (isLabReportTemplate2Mode()) {
            A4Fitter.fit(printableLab2Layout, lab2FitRoot());
        } else if (isProposalMode()) {
            A4Fitter.fit(proposalCoverLayout, proposalFitRoot());
        } else {
            A4Fitter.fit(printableCoverLayout, classicFitRoot());
        }
    }


    private Bitmap getActiveCoverBitmap() {
        fitActiveCoverNow();
        if (isAssignmentTemplate2Mode()) {
            return renderViewToSize(assignment2CoverLayout, 2480, 3508);
        }
        if (isLabReportTemplate2Mode()) {
            return renderViewToSize(printableLab2Layout, 2480, 3508);
        }
        if (isProposalMode()) {
            return renderViewToSize(proposalCoverLayout, 2480, 3508);
        }
        return renderViewToSize(printableCoverLayout, 2480, 3508);
    }



    private static final String TYPE_ASSIGNMENT = "Assignment";
    private static final String PREF_ASSIGNMENT_TEMPLATE = "assignment_template";
    private static final String PREF_LAB_REPORT_TEMPLATE = "lab_report_template";

    private int assignmentTemplate = 1;
    private int labReportTemplate = 1;
    private int a2ScaledWidth = -1;
    private View cardTemplateSelector, cardAssignment2Cover, assignment2CoverLayout, a2BlockDate;
    private View cardLab2Cover, printableLab2Layout;
    private View tileTemplate1, tileTemplate2, rowA2Topic, btnAddMemberView;
    private TextView tvGroupTitle, tvGroupHint;
    private TextView a2CourseTitle, a2CourseCode, a2AssignmentNo, a2Topic;
    private TextView a2ToName, a2ToDesigDept, a2ByName, a2ById, a2ByDept, a2ByBatchSection, a2Date;

    private TextView lab2ReportNo, lab2CourseTitle, lab2CourseCode;
    private TextView lab2ToName, lab2ToDesig, lab2ToDept;
    private TextView lab2ByDept, lab2ByBatch, lab2BySection;
    private TextView lab2ExperimentName, lab2SubmissionDate;
    private LinearLayout tvClassicMembers, lab2Members;

    private boolean isAssignmentTemplate2Mode() {
        return TYPE_ASSIGNMENT.equals(autoReportType.getText().toString().trim())
                && assignmentTemplate == 2;
    }

    private boolean isLabReportTemplate2Mode() {
        return "Lab Report".equals(autoReportType.getText().toString().trim())
                && labReportTemplate == 2;
    }

    private void setupAssignmentTemplate2() {
        cardTemplateSelector = findViewById(R.id.card_assignment_template);
        cardAssignment2Cover = findViewById(R.id.card_assignment2_cover);
        assignment2CoverLayout = findViewById(R.id.printable_assignment2_layout);
        tileTemplate1 = findViewById(R.id.tile_template_1);
        tileTemplate2 = findViewById(R.id.tile_template_2);
        tvGroupTitle = findViewById(R.id.tv_group_title);
        tvGroupHint = findViewById(R.id.tv_group_hint);
        btnAddMemberView = findViewById(R.id.btn_add_member);
        rowA2Topic = findViewById(R.id.a2_row_topic);

        a2CourseTitle = findViewById(R.id.a2_course_title);
        a2CourseCode = findViewById(R.id.a2_course_code);
        a2AssignmentNo = findViewById(R.id.a2_assignment_no);
        a2Topic = findViewById(R.id.a2_topic);
        a2ToName = findViewById(R.id.a2_to_name);
        a2ToDesigDept = findViewById(R.id.a2_to_desig_dept);
        a2ByName = findViewById(R.id.a2_by_name);
        a2ById = findViewById(R.id.a2_by_id);
        a2ByDept = findViewById(R.id.a2_by_dept);
        a2ByBatchSection = findViewById(R.id.a2_by_batch_section);
        a2Date = findViewById(R.id.a2_date);
        a2BlockDate = findViewById(R.id.a2_block_date);
        if (a2BlockDate instanceof ViewGroup && ((ViewGroup) a2BlockDate).getChildCount() > 1) {
            ((ViewGroup) a2BlockDate).getChildAt(0).setVisibility(View.GONE);
        }

        assignmentTemplate = getSharedPreferences("CoverPrefs", MODE_PRIVATE)
                .getInt(PREF_ASSIGNMENT_TEMPLATE, 1) == 2 ? 2 : 1;

        tileTemplate1.setOnClickListener(v -> onTemplateTileClicked(1));
        tileTemplate2.setOnClickListener(v -> onTemplateTileClicked(2));

        assignment2CoverLayout.addOnLayoutChangeListener((v, l, t, r, b, oldL, oldT, oldR, oldB) -> {
            int w = r - l;
            if (w <= 0) return;
            int wantedHeight = Math.round(w * 842f / 595f);
            ViewGroup.LayoutParams lp = v.getLayoutParams();
            if (lp.height != wantedHeight) {
                lp.height = wantedHeight;
                v.setLayoutParams(lp);
            }
            if (w != a2ScaledWidth) {
                v.post(() -> applyAssignment2Scale(w));
            }
        });

        EditText[] sources = {etCourseTitle, etCourseCode, etAssignmentNumber, etAssignmentTopic,
                etTeacherName, etTeacherDesignation, etTeacherDept,
                etStudentName, etStudentId, etStudentBatch, etStudentDept, etStudentSection,
                etSubmissionDate};
        for (EditText e : sources) {
            e.addTextChangedListener(new SimpleTextWatcher(s -> refreshAssignment2Preview()));
        }

        applyTemplateSelectionUI(autoReportType.getText().toString().trim());
    }

    private void setupLabReportTemplate2() {
        cardLab2Cover = findViewById(R.id.card_lab2_cover);
        printableLab2Layout = findViewById(R.id.printable_lab2_layout);

        lab2ReportNo = findViewById(R.id.lab2_report_no);
        lab2CourseTitle = findViewById(R.id.lab2_course_title);
        lab2CourseCode = findViewById(R.id.lab2_course_code);
        lab2ToName = findViewById(R.id.lab2_to_name);
        lab2ToDesig = findViewById(R.id.lab2_to_desig);
        lab2ToDept = findViewById(R.id.lab2_to_dept);
        lab2Members = findViewById(R.id.lab2_members);
        lab2ByDept = findViewById(R.id.lab2_by_dept);
        lab2ByBatch = findViewById(R.id.lab2_by_batch);
        lab2BySection = findViewById(R.id.lab2_by_section);
        lab2ExperimentName = findViewById(R.id.lab2_experiment_name);
        lab2SubmissionDate = findViewById(R.id.lab2_submission_date);

        labReportTemplate = getSharedPreferences("CoverPrefs", MODE_PRIVATE)
                .getInt(PREF_LAB_REPORT_TEMPLATE, 1) == 2 ? 2 : 1;

        if (printableLab2Layout != null) {
            printableLab2Layout.addOnLayoutChangeListener((v, l, t, r, b, oldL, oldT, oldR, oldB) -> {
                int w = r - l;
                if (w <= 0) return;
                int wantedHeight = Math.round(w * 842f / 595f);
                ViewGroup.LayoutParams lp = v.getLayoutParams();
                if (lp.height != wantedHeight) {
                    lp.height = wantedHeight;
                    v.setLayoutParams(lp);
                }
                if (w != (oldR - oldL) || (b - t) != (oldB - oldT)) scheduleA4Fit(v, lab2FitRoot());
            });
        }

        EditText[] sources = {etCourseTitle, etCourseCode, etAssignmentNumber, etAssignmentTopic,
                etTeacherName, etTeacherDesignation, etTeacherDept,
                etStudentName, etStudentId, etStudentBatch, etStudentDept, etStudentSection, etExperimentName, etSubmissionDate};
        for (EditText e : sources) {
            e.addTextChangedListener(new SimpleTextWatcher(s -> refreshLab2Preview()));
        }
    }

    private void onTemplateTileClicked(int template) {
        String type = autoReportType.getText().toString().trim();
        if ("Lab Report".equals(type)) {
            selectLabReportTemplate(template);
        } else {
            selectAssignmentTemplate(template);
        }
    }

    private void selectAssignmentTemplate(int template) {
        assignmentTemplate = template;
        getSharedPreferences("CoverPrefs", MODE_PRIVATE).edit()
                .putInt(PREF_ASSIGNMENT_TEMPLATE, template)
                .apply();
        applyTemplateSelectionUI(autoReportType.getText().toString().trim());
    }

    private void selectLabReportTemplate(int template) {
        labReportTemplate = template;
        getSharedPreferences("CoverPrefs", MODE_PRIVATE).edit()
                .putInt(PREF_LAB_REPORT_TEMPLATE, template)
                .apply();
        applyTemplateSelectionUI(autoReportType.getText().toString().trim());
    }


    private void applyTemplateSelectionUI(String type) {
        boolean proposal = TYPE_PROPOSAL.equals(type);
        boolean assignment = TYPE_ASSIGNMENT.equals(type);
        boolean labReport = "Lab Report".equals(type);

        boolean a2 = assignment && assignmentTemplate == 2;
        boolean l2 = labReport && labReportTemplate == 2;

        cardTemplateSelector.setVisibility((assignment || labReport) ? View.VISIBLE : View.GONE);
        cardClassicCover.setVisibility(!proposal && !a2 && !l2 ? View.VISIBLE : View.GONE);
        cardAssignment2Cover.setVisibility(a2 ? View.VISIBLE : View.GONE);
        if (cardLab2Cover != null) {
            cardLab2Cover.setVisibility(l2 ? View.VISIBLE : View.GONE);
        }


        cardGroupMembers.setVisibility(proposal || labReport || a2 ? View.VISIBLE : View.GONE);
        tvGroupTitle.setText((proposal || labReport) ? "Group Members" : "Section");
        tvGroupHint.setVisibility((proposal || labReport) ? View.VISIBLE : View.GONE);
        llExtraMembers.setVisibility((proposal || labReport) ? View.VISIBLE : View.GONE);
        btnAddMemberView.setVisibility((proposal || labReport) ? View.VISIBLE : View.GONE);


        etExperimentName.setVisibility(proposal || a2 ? View.GONE : View.VISIBLE);

        int activeTemplate = labReport ? labReportTemplate : assignmentTemplate;
        boolean first = activeTemplate != 2;
        tileTemplate1.setBackgroundResource(first ? R.drawable.bg_template_tile_selected : R.drawable.bg_template_tile);
        tileTemplate2.setBackgroundResource(first ? R.drawable.bg_template_tile : R.drawable.bg_template_tile_selected);

        if (a2) {
            refreshAssignment2Preview();
        } else if (l2) {
            refreshLab2Preview();
        } else if (!proposal) {
            refreshClassicPreview();
        }
    }

    private void refreshClassicPreview() {
        if (tvStudentBatch == null || tvPreviewExperiment == null) return;


        String batch = etStudentBatch != null ? etStudentBatch.getText().toString().trim() : "";
        if (batch.isEmpty()) {
            tvStudentBatch.setVisibility(View.GONE);
            tvStudentBatch.setText("");
        } else {
            tvStudentBatch.setVisibility(View.VISIBLE);
            tvStudentBatch.setText("Batch: " + batch);
        }

        // 2. Experiment Name
        String experiment = etExperimentName != null ? etExperimentName.getText().toString().trim() : "";
        boolean proposal = isProposalMode();
        boolean t2 = isAssignmentTemplate2Mode();
        if (experiment.isEmpty() || proposal || t2) {
            tvPreviewExperiment.setVisibility(View.GONE);
            tvPreviewExperiment.setText("");
        } else {
            tvPreviewExperiment.setVisibility(View.VISIBLE);
            tvPreviewExperiment.setText("Experiment: " + experiment);
        }

        // 3. Assignment / Lab Report Number
        if (etAssignmentNumber != null && tvAssignmentNumber != null) {
            String num = etAssignmentNumber.getText().toString().trim();
            if ("Lab Report".equals(autoReportType.getText().toString().trim())) {
                tvAssignmentNumber.setText("Lab Report No: " + (num.isEmpty() ? "1" : num));
            } else {
                tvAssignmentNumber.setText("Assignment " + (num.isEmpty() ? "1" : num));
            }
        }

        // 4. Course Title & Code
        if (etCourseTitle != null && tvCourseTitle != null) {
            tvCourseTitle.setText("Course Title: " + etCourseTitle.getText().toString());
        }
        if (etCourseCode != null && tvCourseCode != null) {
            tvCourseCode.setText("Course Code: " + etCourseCode.getText().toString());
        }

        // 5. Topic
        if (etAssignmentTopic != null && tvAssignmentTopic != null) {
            String topic = etAssignmentTopic.getText().toString().trim();
            if (topic.isEmpty()) {
                tvAssignmentTopic.setVisibility(View.GONE);
                tvAssignmentTopic.setText("");
            } else {
                tvAssignmentTopic.setVisibility(View.VISIBLE);
                tvAssignmentTopic.setText("Assignment Topic : " + topic);
            }
        }

        // 6. Teacher Info
        if (etTeacherName != null && tvTeacherName != null) {
            tvTeacherName.setText("Name: " + etTeacherName.getText().toString());
        }
        if (etTeacherDesignation != null && tvTeacherDesignation != null) {
            tvTeacherDesignation.setText(etTeacherDesignation.getText().toString());
        }
        if (etTeacherDept != null && tvTeacherDept != null) {
            tvTeacherDept.setText(etTeacherDept.getText().toString());
        }

        // 7. Student Info & Group Members for Template 1
        boolean isLabReport = "Lab Report".equals(autoReportType.getText().toString().trim());
        if (isLabReport) {
            if (tvStudentName != null) tvStudentName.setVisibility(View.GONE);
            if (tvStudentId != null) tvStudentId.setVisibility(View.GONE);

            List<String[]> members = collectMembers();
            if (tvClassicMembers != null) {
                tvClassicMembers.removeAllViews();

                float textSize = 12f;
                for (String[] m : members) {
                    if (m[0].isEmpty() && m[1].isEmpty()) continue;

                    TextView tv = new TextView(this);
                    tv.setTypeface(Typeface.SERIF);
                    tv.setTextColor(0xFF333333);
                    tv.setTextSize(textSize);
                    tv.setGravity(Gravity.CENTER);

                    String text = "Name: " + m[0];
                    if (!m[1].isEmpty()) text += "\nID: " + m[1];
                    tv.setText(text);

                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    lp.bottomMargin = dp(3);
                    tvClassicMembers.addView(tv, lp);
                }
            }
        } else {
            if (tvStudentName != null) {
                tvStudentName.setVisibility(View.VISIBLE);
                tvStudentName.setText("Name: " + etStudentName.getText().toString());
            }
            if (tvStudentId != null) {
                tvStudentId.setVisibility(View.VISIBLE);
                tvStudentId.setText("ID: " + etStudentId.getText().toString());
            }
            if (tvClassicMembers != null) {
                tvClassicMembers.removeAllViews();
            }
        }

        updateClassicStudentDept();

        // 8. Submission Date
        if (etSubmissionDate != null && tvSubmissionDate != null) {
            tvSubmissionDate.setText("Submission Date : " + etSubmissionDate.getText().toString());
        }

        scheduleA4Fit(printableCoverLayout, classicFitRoot());
    }

    private CharSequence boldLabel(String label, String value) {
        SpannableStringBuilder sb = new SpannableStringBuilder(label);
        sb.setSpan(new StyleSpan(Typeface.BOLD), 0, label.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.append(value);
        return sb;
    }

    private void refreshLab2Preview() {
        if (lab2SubmissionDate == null) return;

        String num = txt(etAssignmentNumber);
        lab2ReportNo.setText(boldLabel("Lab Report No : ", num.isEmpty() ? "" : num));

        String title = txt(etCourseTitle);
        lab2CourseTitle.setText(boldLabel("Course Title   : ", title));

        String code = txt(etCourseCode);
        lab2CourseCode.setText(boldLabel("Course Code    : ", code));

        // Submitted To
        String teacherName = txt(etTeacherName);
        lab2ToName.setText(teacherName);
        lab2ToName.setVisibility(teacherName.isEmpty() ? View.GONE : View.VISIBLE);

        String desig = txt(etTeacherDesignation);
        lab2ToDesig.setText(desig);
        lab2ToDesig.setVisibility(desig.isEmpty() ? View.GONE : View.VISIBLE);

        String tDept = txt(etTeacherDept);
        if (!tDept.isEmpty()) {
            String clean = shortDept(tDept);
            tDept = "Dept. of  " + (clean.isEmpty() ? tDept : clean);
        }
        lab2ToDept.setText(tDept);
        lab2ToDept.setVisibility(tDept.isEmpty() ? View.GONE : View.VISIBLE);


        List<String[]> membersLab2 = collectMembers();
        if (lab2Members != null) {
            lab2Members.removeAllViews();

            float textSize = 11.5f;
            for (String[] m : membersLab2) {
                if (m[0].isEmpty() && m[1].isEmpty()) continue;

                TextView tv = new TextView(this);
                tv.setTypeface(Typeface.SERIF);
                tv.setTextColor(0xFF111111);
                tv.setTextSize(textSize);

                SpannableStringBuilder sb = new SpannableStringBuilder();
                sb.append(m[0]);
                if (!m[1].isEmpty()) {
                    sb.append("\nID : ").append(m[1]);
                }
                tv.setText(sb);

                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.bottomMargin = dp(3);
                lab2Members.addView(tv, lp);
            }
        }

        String batch = txt(etStudentBatch);
        lab2ByBatch.setText("Batch: " + batch);
        lab2ByBatch.setVisibility(batch.isEmpty() ? View.GONE : View.VISIBLE);

        String section = txt(etStudentSection);
        if (lab2BySection != null) {
            lab2BySection.setText("Section: " + section);
            lab2BySection.setVisibility(section.isEmpty() ? View.GONE : View.VISIBLE);
        }

        String sDept = txt(etStudentDept);
        if (!sDept.isEmpty()) {
            String clean = shortDept(sDept);
            sDept = "Dept. of " + (clean.isEmpty() ? sDept : clean);
        }
        lab2ByDept.setText(sDept);
        lab2ByDept.setVisibility(sDept.isEmpty() ? View.GONE : View.VISIBLE);

        // Bottom Info
        String exp = txt(etExperimentName);
        if (exp.isEmpty()) {
            lab2ExperimentName.setVisibility(View.GONE);
            lab2ExperimentName.setText("");
        } else {
            lab2ExperimentName.setVisibility(View.VISIBLE);
            lab2ExperimentName.setText(boldLabel("Experiment Name: ", exp));
        }

        String date = txt(etSubmissionDate);
        lab2SubmissionDate.setText(boldLabel("Submission Date: ", date));

        scheduleA4Fit(printableLab2Layout, lab2FitRoot());
    }

    private String txt(EditText e) {
        return e.getText().toString().trim();
    }

    /** "Department of CSE" / "Dept. of CSE" / "CSE"  ->  "CSE" */
    private String shortDept(String raw) {
        String d = raw == null ? "" : raw.trim();
        String lower = d.toLowerCase();
        if (lower.startsWith("department of ")) return d.substring(14).trim();
        if (lower.startsWith("dept. of ")) return d.substring(9).trim();
        if (lower.startsWith("dept of ")) return d.substring(8).trim();
        return d;
    }

    private void setLine(TextView tv, String text) {
        tv.setText(text);
        tv.setVisibility(text.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void refreshAssignment2Preview() {
        if (a2Date == null) return;

        a2CourseTitle.setText(txt(etCourseTitle));
        a2CourseCode.setText(txt(etCourseCode));
        String num = txt(etAssignmentNumber);
        a2AssignmentNo.setText(num.isEmpty() ? "1" : num);

        String topic = txt(etAssignmentTopic);
        rowA2Topic.setVisibility(topic.isEmpty() ? View.GONE : View.VISIBLE);
        a2Topic.setText(topic);

        // Submitted To
        setLine(a2ToName, txt(etTeacherName));
        String desig = txt(etTeacherDesignation);
        String tDept = shortDept(txt(etTeacherDept));
        if (!tDept.isEmpty()) tDept = "Dept. of " + tDept;
        setLine(a2ToDesigDept, desig.isEmpty() ? tDept : (tDept.isEmpty() ? desig : desig + ", " + tDept));

        // Submitted By
        setLine(a2ByName, txt(etStudentName));
        a2ById.setText("ID : " + txt(etStudentId));
        String sDept = shortDept(txt(etStudentDept));
        setLine(a2ByDept, sDept.isEmpty() ? "" : "Dept. of " + sDept);

        String batch = txt(etStudentBatch);
        String section = txt(etStudentSection);

        String line = "";
        if (!batch.isEmpty()) {
            line = "Batch: " + batch;
        }
        if (!section.isEmpty()) {
            line += (line.isEmpty() ? "" : "\n") + "Section: " + section;
        }
        setLine(a2ByBatchSection, line);

        String date = txt(etSubmissionDate);
        if (date.isEmpty()) {
            a2Date.setText("");
            a2Date.setVisibility(View.GONE);
            if (a2BlockDate != null) {
                a2BlockDate.setVisibility(View.GONE);
            }
        } else {
            if (a2BlockDate instanceof ViewGroup && ((ViewGroup) a2BlockDate).getChildCount() > 1) {
                ((ViewGroup) a2BlockDate).getChildAt(0).setVisibility(View.GONE);
            }
            String formattedDate = formatAssignment2Date(date);
            a2Date.setText(boldLabel("Submission Date: ", formattedDate));
            a2Date.setVisibility(View.VISIBLE);
            if (a2BlockDate != null) {
                a2BlockDate.setVisibility(View.VISIBLE);
            }
        }
    }

    private String formatAssignment2Date(String rawDate) {
        if (rawDate == null || rawDate.trim().isEmpty()) {
            return "";
        }
        String trimmed = rawDate.trim();

        java.util.regex.Matcher m = java.util.regex.Pattern.compile("^(\\d{1,2})\\s+([A-Za-z]+)\\s+(\\d{4})$").matcher(trimmed);
        if (m.matches()) {
            try {
                String g1 = m.group(1);
                String g2 = m.group(2);
                String g3 = m.group(3);
                if (g1 != null && g2 != null && g3 != null) {
                    int day = Integer.parseInt(g1);
                    String monthStr = g2.toLowerCase(Locale.ENGLISH);
                    int year = Integer.parseInt(g3);
                    int month = -1;
                    String[] shortMonths = {"jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec"};
                    String[] fullMonths = {"january", "february", "march", "april", "may", "june", "july", "august", "september", "october", "november", "december"};
                    for (int i = 0; i < 12; i++) {
                        if (shortMonths[i].equals(monthStr) || fullMonths[i].equals(monthStr) || monthStr.startsWith(shortMonths[i])) {
                            month = i + 1;
                            break;
                        }
                    }
                    if (month != -1 && day >= 1 && day <= 31) {
                        return String.format(Locale.ENGLISH, "%02d/%02d/%04d", day, month, year);
                    }
                }
            } catch (Exception ignored) {}
        }

        String[] patterns = {
                "d MMM yyyy", "dd MMM yyyy", "d MMMM yyyy", "dd MMMM yyyy",
                "dd/MM/yyyy", "d/M/yyyy", "yyyy-MM-dd", "dd-MM-yyyy", "d-M-yyyy"
        };
        for (String pattern : patterns) {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat(pattern, Locale.ENGLISH);
                sdf.setLenient(true);
                Date d = sdf.parse(trimmed);
                if (d != null) {
                    return new SimpleDateFormat("dd/MM/yyyy", Locale.ENGLISH).format(d);
                }
            } catch (Exception ignored) {}
        }

        return trimmed;
    }


    private void applyAssignment2Scale(int w) {
        if (w <= 0 || w == a2ScaledWidth || assignment2CoverLayout == null) return;
        a2ScaledWidth = w;
        scaleA2Views(assignment2CoverLayout, w);
    }

    private void scaleA2Views(View v, int w) {
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                scaleA2Views(g.getChildAt(i), w);
            }
            return;
        }
        if (!(v instanceof TextView) || !(v.getTag() instanceof String)) return;

        TextView t = (TextView) v;
        String tag = (String) t.getTag();
        float size;
        if ("s".equals(tag) || "c".equals(tag)) {
            size = w * 0.027f;
        } else if ("b".equals(tag) || "h".equals(tag)) {
            size = w * 0.036f;
        } else {
            return;
        }
        t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, size);

        if ("s".equals(tag)) {
            t.setPaddingRelative(0, 0, 0, Math.round(w * 0.012f));
        } else if ("c".equals(tag)) {
            t.setPaddingRelative(Math.round(w * 0.06f), 0, Math.round(w * 0.03f), Math.round(w * 0.012f));
        } else if ("h".equals(tag)) {
            t.setPaddingRelative(0, 0, 0, Math.round(w * 0.008f));
        } else {
            t.setPaddingRelative(0, 0, 0, Math.round(w * 0.004f));
        }
    }


    private Bitmap renderViewToSize(View view, int targetW, int targetH) {
        int width = view.getWidth();
        int height = view.getHeight();
        if (width <= 0 || height <= 0) {
            view.measure(
                    View.MeasureSpec.makeMeasureSpec(targetW, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(targetH, View.MeasureSpec.EXACTLY)
            );
            view.layout(0, 0, targetW, targetH);
            width = view.getWidth();
            height = view.getHeight();
        }
        Bitmap bitmap = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(Color.WHITE);
        canvas.scale(targetW / (float) width, targetH / (float) height);
        view.draw(canvas);
        return bitmap;
    }

    private Bitmap renderViewScaled(View view, float scale) {
        Bitmap bitmap = Bitmap.createBitmap(
                Math.round(view.getWidth() * scale),
                Math.round(view.getHeight() * scale),
                Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(Color.WHITE);
        canvas.scale(scale, scale);
        view.draw(canvas);
        return bitmap;
    }

    private void setupReportTypeSpinner() {
        String[] reportTypes = {"Assignment", "Lab Report", TYPE_PROPOSAL};

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_dropdown_item_1line,
                reportTypes
        );

        autoReportType.setAdapter(adapter);
        autoReportType.setOnItemClickListener((parent, view, position, id) ->
                updateReportTypeUI(reportTypes[position])
        );
    }

    private void updateReportTypeUI(String selectedType) {
        String numText = etAssignmentNumber.getText().toString().trim();

        // Project Proposal uses its own A4 cover design and a group-member form
        boolean proposal = TYPE_PROPOSAL.equals(selectedType);
        cardClassicCover.setVisibility(proposal ? View.GONE : View.VISIBLE);
        cardProposalCover.setVisibility(proposal ? View.VISIBLE : View.GONE);
        cardGroupMembers.setVisibility(proposal ? View.VISIBLE : View.GONE);
        etAssignmentNumber.setVisibility(proposal ? View.GONE : View.VISIBLE);
        etExperimentName.setVisibility(proposal ? View.GONE : View.VISIBLE);
        etAssignmentTopic.setHint(proposal ? "Project Title (optional)" : defaultTopicHint);
        applyTemplateSelectionUI(selectedType);
        if (proposal) {
            refreshProposalPreview();
            return;
        }

        if (selectedType.equals("Lab Report")) {
            etAssignmentNumber.setHint("Lab Report No.");
            tvAssignmentNumber.setText("Lab Report No: " + (numText.isEmpty() ? "1" : numText));
        } else {
            etAssignmentNumber.setHint("Assignment No.");
            tvAssignmentNumber.setText("Assignment " + (numText.isEmpty() ? "1" : numText));
        }
        refreshClassicPreview();
    }

    private void setupDatePicker() {
        etSubmissionDate.setFocusable(false);
        etSubmissionDate.setOnClickListener(v -> {
            Calendar c = Calendar.getInstance();
            new DatePickerDialog(
                    this,
                    (view, y, m, d) -> {
                        String[] months = {
                                "Jan", "Feb", "Mar", "Apr",
                                "May", "Jun", "Jul", "Aug",
                                "Sep", "Oct", "Nov", "Dec"
                        };
                        etSubmissionDate.setText(d + " " + months[m] + " " + y);
                    },
                    c.get(Calendar.YEAR),
                    c.get(Calendar.MONTH),
                    c.get(Calendar.DAY_OF_MONTH)
            ).show();
        });
    }


    private void logCoverToDatabase(String format) {
        try {
            CoverHistoryDao.NewCover c = new CoverHistoryDao.NewCover();
            c.studentId = etStudentId.getText().toString();
            c.studentName = etStudentName.getText().toString();
            c.batch = etStudentBatch.getText().toString();
            c.reportType = autoReportType.getText().toString();
            c.reportNo = etAssignmentNumber.getText().toString();
            c.topic = etAssignmentTopic.getText().toString();
            c.experimentName = etExperimentName.getText().toString();
            c.submissionDate = etSubmissionDate.getText().toString();
            c.teacherName = etTeacherName.getText().toString();
            c.teacherDesignation = etTeacherDesignation.getText().toString();
            c.teacherDepartment = etTeacherDept.getText().toString();
            c.courseCode = etCourseCode.getText().toString();
            c.courseTitle = etCourseTitle.getText().toString();
            c.outputFormat = format;
            if (isProposalMode()) {
                c.reportNo = "";
                c.experimentName = "";
                c.extraMembers.addAll(collectExtraMembers());
            } else if ("Lab Report".equals(c.reportType)) {
                c.extraMembers.addAll(collectExtraMembers());
            }
            historyDao.insertCover(c);
        } catch (Exception e) {
            android.util.Log.e("MainActivity", "Could not save cover history", e);
        }
    }

    private void saveCustomTemplate() {
        getSharedPreferences("CoverPrefs", MODE_PRIVATE).edit()
                .putString("student_name", etStudentName.getText().toString())
                .putString("student_id", etStudentId.getText().toString())
                .putString("student_batch", etStudentBatch.getText().toString())
                .apply();

        saveGroupData();
        Toast.makeText(this, "Template saved successfully!", Toast.LENGTH_SHORT).show();
    }
    private void saveStudentDataAutomatically() {
        getSharedPreferences("CoverPrefs", MODE_PRIVATE).edit()
                .putString("student_name", etStudentName.getText().toString())
                .putString("student_id", etStudentId.getText().toString())
                .putString("student_batch", etStudentBatch.getText().toString())
                .apply();
    }

    private void loadSavedTemplate() {
        SharedPreferences prefs = getSharedPreferences("CoverPrefs", MODE_PRIVATE);
        String name = prefs.getString("student_name", "");
        String id = prefs.getString("student_id", "");
        String batch = prefs.getString("student_batch", "");

        if (etStudentName != null) etStudentName.setText(name);
        if (etStudentId != null) etStudentId.setText(id);
        if (etStudentBatch != null) etStudentBatch.setText(batch);

        assignmentTemplate = prefs.getInt(PREF_ASSIGNMENT_TEMPLATE, 1) == 2 ? 2 : 1;
        labReportTemplate = prefs.getInt(PREF_LAB_REPORT_TEMPLATE, 1) == 2 ? 2 : 1;

        applyTemplateSelectionUI(autoReportType.getText().toString().trim());
    }



    private boolean checkAndRequestPermissions() {
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) != PackageManager.PERMISSION_GRANTED) {

                ActivityCompat.requestPermissions(
                        this,
                        new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE},
                        PERMISSION_REQUEST_CODE
                );
                return false;
            }
        }
        return true;
    }

    private Bitmap getBitmapFromView(View view) {
        view.setDrawingCacheEnabled(true);
        view.buildDrawingCache();

        Bitmap bitmap = Bitmap.createBitmap(
                view.getWidth(),
                view.getHeight(),
                Bitmap.Config.ARGB_8888
        );

        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(Color.WHITE);
        view.draw(canvas);
        view.setDrawingCacheEnabled(false);

        return bitmap;
    }


    private boolean validateCoverFields() {
        String studentName = etStudentName.getText().toString().trim();
        String studentId = etStudentId.getText().toString().trim();
        String courseTitle = etCourseTitle.getText().toString().trim();

        if (studentName.isEmpty()) {
            etStudentName.setError("Student name is required");
            etStudentName.requestFocus();
            return false;
        }

        if (studentId.isEmpty()) {
            etStudentId.setError("Student ID is required");
            etStudentId.requestFocus();
            return false;
        }

        if (courseTitle.isEmpty()) {
            etCourseTitle.setError("Course title is required");
            etCourseTitle.requestFocus();
            return false;
        }

        return true;
    }


    public void onPngClick(View view) {
        if (!validateCoverFields()) {
            Toast.makeText(this, "Please fill in the required fields before generating PNG", Toast.LENGTH_SHORT).show();
            return;
        }


        AlertDialog loading = new AlertDialog.Builder(this)
                .setMessage("Generating PNG, please wait...")
                .setCancelable(false)
                .create();
        loading.show();


        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
            try {

                Bitmap originalBitmap = getActiveCoverBitmap();


                Bitmap a4Bitmap = Bitmap.createScaledBitmap(originalBitmap, 2480, 3508, true);

                String fileName = "MU_Cover_" + System.currentTimeMillis() + ".png";

                ContentValues cv = new ContentValues();
                cv.put(MediaStore.MediaColumns.DISPLAY_NAME, fileName);
                cv.put(MediaStore.MediaColumns.MIME_TYPE, "image/png");

                Uri uri = getContentResolver().insert(
                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv
                );

                if (uri == null) {
                    Toast.makeText(this, "Failed to create PNG image", Toast.LENGTH_SHORT).show();
                    return;
                }

                OutputStream os = getContentResolver().openOutputStream(uri);


                if (os != null) {
                    a4Bitmap.compress(Bitmap.CompressFormat.PNG, 100, os);
                    os.close();
                }

                Toast.makeText(this, "PNG saved successfully!", Toast.LENGTH_SHORT).show();
                logCoverToDatabase(CoverHistoryDao.FORMAT_PNG);

            } catch (Exception e) {
                e.printStackTrace();
                Toast.makeText(this, "Failed to generate PNG", Toast.LENGTH_SHORT).show();
            } finally {
                loading.dismiss();
            }
        }, 200);
    }


    public void onPdfClick(View view) {
        if (!validateCoverFields()) {
            Toast.makeText(this, "Please fill in the required fields before generating PDF", Toast.LENGTH_SHORT).show();
            return;
        }


        AlertDialog loading = new AlertDialog.Builder(this)
                .setMessage("Generating PDF, please wait...")
                .setCancelable(false)
                .create();
        loading.show();

        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
            try {
                Bitmap bitmap = getActiveCoverBitmap();
                PdfDocument doc = new PdfDocument();

                PdfDocument.Page page = doc.startPage(
                        new PdfDocument.PageInfo.Builder(595, 842, 1).create()
                );


                Paint pdfPaint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
                page.getCanvas().drawBitmap(bitmap, null, new Rect(0, 0, 595, 842), pdfPaint);

                doc.finishPage(page);

                ContentValues cv = new ContentValues();
                cv.put(MediaStore.MediaColumns.DISPLAY_NAME, "MU_Cover_" + System.currentTimeMillis() + ".pdf");
                cv.put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf");

                Uri uri = null;

                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {

                        cv.put(MediaStore.Downloads.RELATIVE_PATH,
                                Environment.DIRECTORY_DOWNLOADS);
                        cv.put(MediaStore.Downloads.IS_PENDING, 1);

                        uri = getContentResolver().insert(
                                MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);

                        if (uri == null) {
                            throw new IOException("Failed to create PDF");
                        }

                        try (OutputStream os = getContentResolver().openOutputStream(uri)) {
                            if (os == null) {
                                throw new IOException("Cannot open PDF output stream");
                            }
                            doc.writeTo(os);
                        }

                        ContentValues updateValues = new ContentValues();
                        updateValues.put(MediaStore.Downloads.IS_PENDING, 0);
                        getContentResolver().update(uri, updateValues, null, null);

                    } else {

                        File downloadsDir = Environment.getExternalStoragePublicDirectory(
                                Environment.DIRECTORY_DOWNLOADS);

                        if (!downloadsDir.exists() && !downloadsDir.mkdirs()) {
                            throw new IOException("Cannot create Downloads folder");
                        }

                        File pdfFile = new File(downloadsDir,
                                "MU_Cover_" + System.currentTimeMillis() + ".pdf");

                        try (OutputStream os = new FileOutputStream(pdfFile)) {
                            doc.writeTo(os);
                        }


                        Intent mediaScanIntent = new Intent(Intent.ACTION_MEDIA_SCANNER_SCAN_FILE);
                        mediaScanIntent.setData(Uri.fromFile(pdfFile));
                        sendBroadcast(mediaScanIntent);
                    }

                } finally {
                    doc.close();
                }


                Toast.makeText(this, "PDF saved successfully!", Toast.LENGTH_SHORT).show();
                logCoverToDatabase(CoverHistoryDao.FORMAT_PDF);

            } catch (Exception e) {
                e.printStackTrace();
                Toast.makeText(this, "Failed to generate PDF", Toast.LENGTH_SHORT).show();
            } finally {
                loading.dismiss();
            }
        }, 200);
    }
    private AlertDialog progressDialog;

    private void showProgressDialog(String message) {
        if (progressDialog == null) {
            AlertDialog.Builder builder = new AlertDialog.Builder(this);
            builder.setMessage(message);
            builder.setCancelable(false);
            progressDialog = builder.create();
        }
        progressDialog.show();
    }

    private void hideProgressDialog() {
        if (progressDialog != null && progressDialog.isShowing()) {
            progressDialog.dismiss();
        }
    }
    private void setupTeacherList() {
        teacherAdapter = new TeacherAdapter(this, filteredTeachersList);
        lvTeachers.setAdapter(teacherAdapter);

        lvTeachers.setOnItemClickListener((p, v, pos, id) -> {
            Teacher selected = filteredTeachersList.get(pos);

            etTeacherName.setText(selected.getName());
            etTeacherDesignation.setText(selected.getDesignation());
            etTeacherDept.setText("Department of " + selected.getDepartment());
            etCourseTitle.setText(selected.getDefaultCourseTitle());
            etCourseCode.setText(selected.getDefaultCourseCode());

            drawerLayout.closeDrawer(GravityCompat.START);
        });

        filterTeachers();
    }

    private void setupDepartmentSpinner() {
        String[] depts = {
                "All Departments",
                "CSE",
                "EEE",
                "Business Administration",
                "Law and Justice",
                "English"
        };

        spinnerDept.setAdapter(new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                depts
        ));

        spinnerDept.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                filterTeachers();
            }

            public void onNothingSelected(AdapterView<?> p) {
            }
        });
    }

    private void setupTeacherSearch() {
        etSearchTeacher.addTextChangedListener(new SimpleTextWatcher(s -> filterTeachers()));
    }

    private void filterTeachers() {
        Object selected = spinnerDept != null ? spinnerDept.getSelectedItem() : null;
        String dept = selected != null ? selected.toString() : "All Departments";
        String query = etSearchTeacher != null ? etSearchTeacher.getText().toString().trim() : "";


        List<Teacher> result = teacherDao.search(dept, query);

        filteredTeachersList.clear();
        filteredTeachersList.addAll(result);

        if (teacherAdapter != null) {
            teacherAdapter.setSearchQuery(query.toLowerCase());
            teacherAdapter.notifyDataSetChanged();
        }
    }

    private static final String[] STUDENT_DEPARTMENTS = {
            "CSE",
            "EEE",
            "Civil Engineering",
            "Business Administration",
            "Law and Justice",
            "English"
    };

    /** Always lists every department, whatever text is currently in the field. */
    private static class NoFilterAdapter extends ArrayAdapter<String> {
        private final String[] items;

        NoFilterAdapter(android.content.Context ctx, String[] items) {
            super(ctx, R.layout.item_dropdown, items);
            this.items = items;
        }

        @Override
        public Filter getFilter() {
            return new Filter() {
                @Override
                protected FilterResults performFiltering(CharSequence constraint) {
                    FilterResults r = new FilterResults();
                    r.values = items;
                    r.count = items.length;
                    return r;
                }

                @Override
                protected void publishResults(CharSequence constraint, FilterResults results) {
                    notifyDataSetChanged();
                }
            };
        }
    }


    private void setupStudentDeptDropdown() {
        etStudentDept.setAdapter(new NoFilterAdapter(this, STUDENT_DEPARTMENTS));
        etStudentDept.setOnClickListener(v -> etStudentDept.showDropDown());
        etStudentDept.addTextChangedListener(new SimpleTextWatcher(s -> updateClassicStudentDept()));
        updateClassicStudentDept();
    }


    private void updateClassicStudentDept() {
        if (tvStudentDept == null || etStudentDept == null) return;
        String d = shortDept(etStudentDept.getText().toString());
        tvStudentDept.setText(d.isEmpty() ? "" : "Dept. of " + d);
        tvStudentDept.setVisibility(d.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void setupTextWatchers() {
        SimpleTextWatcher watcher = new SimpleTextWatcher(s -> {
            refreshClassicPreview();
            refreshAssignment2Preview();
            refreshLab2Preview();
        });

        etAssignmentNumber.addTextChangedListener(watcher);
        etCourseTitle.addTextChangedListener(watcher);
        etCourseCode.addTextChangedListener(watcher);
        etTeacherName.addTextChangedListener(watcher);
        etTeacherDesignation.addTextChangedListener(watcher);
        etTeacherDept.addTextChangedListener(watcher);
        etStudentName.addTextChangedListener(new SimpleTextWatcher(s -> {
            refreshClassicPreview();
            refreshAssignment2Preview();
            refreshLab2Preview();
            saveStudentDataAutomatically();
        }));
        etStudentId.addTextChangedListener(new SimpleTextWatcher(s -> {
            refreshClassicPreview();
            refreshAssignment2Preview();
            refreshLab2Preview();
            saveStudentDataAutomatically();
        }));
        etStudentBatch.addTextChangedListener(new SimpleTextWatcher(s -> {
            refreshClassicPreview();
            refreshAssignment2Preview();
            refreshLab2Preview();
            saveStudentDataAutomatically();
        }));
        etAssignmentTopic.addTextChangedListener(watcher);
        etExperimentName.addTextChangedListener(watcher);
        etSubmissionDate.addTextChangedListener(watcher);
    }

    private interface TextChangeListener {
        void onChange(String text);
    }

    private static class SimpleTextWatcher implements TextWatcher {
        private final TextChangeListener listener;

        public SimpleTextWatcher(TextChangeListener listener) {
            this.listener = listener;
        }

        public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

        public void onTextChanged(CharSequence s, int start, int before, int count) {
            listener.onChange(s.toString());
        }

        public void afterTextChanged(Editable s) {}
    }
}
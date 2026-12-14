package com.mu.covergenerator;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AdminActivity extends AppCompatActivity {

    private ListView lvPendingRequests;

    private FirebaseFirestore db;

    private List<DocumentSnapshot> requestDocuments = new ArrayList<>();
    private List<String> requestDisplayList = new ArrayList<>();

    private ArrayAdapter<String> adapter;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);


        checkAdminAccess();
    }






    private void checkAdminAccess() {

        FirebaseAuth auth = FirebaseAuth.getInstance();


        if (auth.getCurrentUser() == null) {

            Toast.makeText(
                    this,
                    "Please login first",
                    Toast.LENGTH_SHORT
            ).show();

            finish();
            return;
        }


        String uid = auth.getCurrentUser().getUid();


        FirebaseFirestore.getInstance()
                .collection("admins")
                .document(uid)
                .get()
                .addOnSuccessListener(documentSnapshot -> {


                    if (documentSnapshot.exists()
                            && "admin".equals(
                            documentSnapshot.getString("role"))) {


                        initializeAdminPanel();

                    } else {


                        Toast.makeText(
                                this,
                                "Access denied",
                                Toast.LENGTH_SHORT
                        ).show();

                        auth.signOut();
                        finish();
                    }
                })
                .addOnFailureListener(e -> {

                    Toast.makeText(
                            this,
                            "Unable to verify admin access",
                            Toast.LENGTH_SHORT
                    ).show();

                    finish();
                });
    }




    private void initializeAdminPanel() {

        setContentView(R.layout.activity_admin);

        lvPendingRequests =
                findViewById(R.id.lv_pending_requests);

        db = FirebaseFirestore.getInstance();


        adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_list_item_1,
                requestDisplayList
        );

        lvPendingRequests.setAdapter(adapter);



        loadPendingRequests();



        lvPendingRequests.setOnItemClickListener(
                (parent, view, position, id) -> {

                    if (position < requestDocuments.size()) {

                        DocumentSnapshot selectedDoc =
                                requestDocuments.get(position);

                        showApprovalDialog(selectedDoc);
                    }
                }
        );
    }




    private void loadPendingRequests() {

        db.collection("TeacherRequests")
                .whereEqualTo("status", "pending")
                .addSnapshotListener((value, error) -> {

                    if (error != null) {

                        Toast.makeText(
                                this,
                                "Failed to load requests",
                                Toast.LENGTH_SHORT
                        ).show();

                        return;
                    }


                    requestDocuments.clear();
                    requestDisplayList.clear();


                    if (value != null) {

                        for (DocumentSnapshot doc
                                : value.getDocuments()) {

                            requestDocuments.add(doc);



                            String name =
                                    doc.getString("name");

                            String designation =
                                    doc.getString("designation");

                            String department =
                                    doc.getString("department");

                            String courseTitle =
                                    doc.getString("courseTitle");

                            String courseCode =
                                    doc.getString("courseCode");



                            String displayText =
                                    "Teacher Name: "
                                            + (name != null
                                            ? name : "")

                                            + "\nDesignation: "
                                            + (designation != null
                                            ? designation : "")

                                            + "\nDepartment: "
                                            + (department != null
                                            ? department : "")

                                            + "\nCourse Title: "
                                            + (courseTitle != null
                                            ? courseTitle : "")

                                            + "\nCourse Code: "
                                            + (courseCode != null
                                            ? courseCode : "");


                            requestDisplayList.add(displayText);
                        }
                    }


                    adapter.notifyDataSetChanged();
                });
    }


    private void showApprovalDialog(DocumentSnapshot doc) {

        new AlertDialog.Builder(this)

                .setTitle("Teacher Request")

                .setMessage(
                        "Do you want to approve this teacher?"
                )

                .setPositiveButton(
                        "Approve",
                        (dialog, which) ->
                                approveTeacher(doc)
                )

                .setNegativeButton(
                        "Reject",
                        (dialog, which) ->
                                rejectTeacher(doc)
                )

                .setNeutralButton(
                        "Cancel",
                        null
                )

                .show();
    }




    private void approveTeacher(DocumentSnapshot doc) {

        String docId = doc.getId();

        Map<String, Object> originalData = doc.getData();

        if (originalData == null) {
            Toast.makeText(this,
                    "Teacher data is missing",
                    Toast.LENGTH_SHORT).show();
            return;
        }


        final Map<String, Object> teacherData =
                new HashMap<>(originalData);

        teacherData.put("status", "approved");

        String name = doc.getString("name");

        String courseCode = doc.getString("courseCode");




        if (name == null || name.trim().isEmpty()) {

            Toast.makeText(
                    this,
                    "Teacher name is missing",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }


        if (courseCode == null
                || courseCode.trim().isEmpty()) {

            Toast.makeText(
                    this,
                    "Course code is missing",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }



        db.collection("Teachers")

                .whereEqualTo(
                        "name",
                        name
                )

                .whereEqualTo(
                        "courseCode",
                        courseCode
                )

                .get()

                .addOnSuccessListener(querySnapshot -> {



                    if (!querySnapshot.isEmpty()) {

                        Toast.makeText(
                                this,
                                "This teacher is already assigned to this course!",
                                Toast.LENGTH_SHORT
                        ).show();


                        // Remove the duplicate request
                        db.collection("TeacherRequests")
                                .document(docId)
                                .delete()
                                .addOnFailureListener(e ->
                                        Toast.makeText(
                                                this,
                                                "Failed to remove duplicate request",
                                                Toast.LENGTH_SHORT
                                        ).show()
                                );


                    } else {




                        db.collection("Teachers")
                                .add(teacherData)

                                .addOnSuccessListener(
                                        documentReference -> {


                                            // Remove approved request
                                            db.collection(
                                                            "TeacherRequests"
                                                    )
                                                    .document(docId)
                                                    .delete()

                                                    .addOnSuccessListener(
                                                            unused -> {

                                                                Toast.makeText(
                                                                        this,
                                                                        "Teacher added successfully!",
                                                                        Toast.LENGTH_SHORT
                                                                ).show();
                                                            }
                                                    )

                                                    .addOnFailureListener(
                                                            e -> {

                                                                Toast.makeText(
                                                                        this,
                                                                        "Teacher added, but request cleanup failed",
                                                                        Toast.LENGTH_LONG
                                                                ).show();
                                                            }
                                                    );
                                        }
                                )

                                .addOnFailureListener(e -> {

                                    Toast.makeText(
                                            this,
                                            "Failed to add teacher: "
                                                    + e.getMessage(),
                                            Toast.LENGTH_LONG
                                    ).show();
                                });
                    }
                })

                .addOnFailureListener(e -> {

                    Toast.makeText(
                            this,
                            "Error checking duplicate: "
                                    + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }


    private void rejectTeacher(DocumentSnapshot doc) {

        db.collection("TeacherRequests")
                .document(doc.getId())
                .delete()

                .addOnSuccessListener(aVoid -> {

                    Toast.makeText(
                            this,
                            "Teacher request rejected.",
                            Toast.LENGTH_SHORT
                    ).show();
                })

                .addOnFailureListener(e -> {

                    Toast.makeText(
                            this,
                            "Failed to reject request: "
                                    + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }
}
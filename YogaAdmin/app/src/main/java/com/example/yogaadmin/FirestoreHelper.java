package com.example.yogaadmin;

import android.util.Log;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.WriteBatch;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import android.database.Cursor;
import java.util.HashMap;
import java.util.Map;

public class FirestoreHelper {
    private static final String TAG = "FirestoreHelper";
    private FirebaseFirestore db;
    private DatabaseHelper sqliteHelper;

    public FirestoreHelper(DatabaseHelper sqliteHelper) {
        this.db = FirebaseFirestore.getInstance();
        this.sqliteHelper = sqliteHelper;
    }

    public void uploadAllDataToFirestore(OnUploadCompleteListener listener) {
        // Step 1: Delete all documents in 'courses' and 'classes' collections
        deleteAllCollectionsThenUpload(listener);
    }

    private void deleteAllCollectionsThenUpload(OnUploadCompleteListener listener) {
        db.collection("courses").get().addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                WriteBatch batch = db.batch();
                QuerySnapshot snapshot = task.getResult();
                for (QueryDocumentSnapshot doc : snapshot) {
                    batch.delete(doc.getReference());
                }
                batch.commit().addOnSuccessListener(aVoid -> {
                    // Now delete classes
                    db.collection("classes").get().addOnCompleteListener(task2 -> {
                        if (task2.isSuccessful()) {
                            WriteBatch batch2 = db.batch();
                            QuerySnapshot snapshot2 = task2.getResult();
                            for (QueryDocumentSnapshot doc2 : snapshot2) {
                                batch2.delete(doc2.getReference());
                            }
                            batch2.commit().addOnSuccessListener(aVoid2 -> {
                                // Now upload fresh data
                                uploadFreshData(listener);
                            }).addOnFailureListener(e -> {
                                Log.e(TAG, "Error deleting classes: " + e.getMessage());
                                if (listener != null) listener.onUploadComplete(false, "Error deleting classes: " + e.getMessage());
                            });
                        } else {
                            Log.e(TAG, "Error getting classes: " + task2.getException());
                            if (listener != null) listener.onUploadComplete(false, "Error getting classes: " + task2.getException());
                        }
                    });
                }).addOnFailureListener(e -> {
                    Log.e(TAG, "Error deleting courses: " + e.getMessage());
                    if (listener != null) listener.onUploadComplete(false, "Error deleting courses: " + e.getMessage());
                });
            } else {
                Log.e(TAG, "Error getting courses: " + task.getException());
                if (listener != null) listener.onUploadComplete(false, "Error getting courses: " + task.getException());
            }
        });
    }

    private void uploadFreshData(OnUploadCompleteListener listener) {
        try {
            WriteBatch batch = db.batch();
            Cursor courseCursor = sqliteHelper.readAllYogaCourse();
            if (courseCursor != null && courseCursor.moveToFirst()) {
                do {
                    Map<String, Object> courseData = new HashMap<>();
                    courseData.put("dayofweek", courseCursor.getString(courseCursor.getColumnIndex("dayofweek")));
                    courseData.put("time", courseCursor.getString(courseCursor.getColumnIndex("time")));
                    courseData.put("capacity", courseCursor.getInt(courseCursor.getColumnIndex("capacity")));
                    courseData.put("duration", courseCursor.getString(courseCursor.getColumnIndex("duration")));
                    courseData.put("tPrice", courseCursor.getFloat(courseCursor.getColumnIndex("tPrice")));
                    courseData.put("type", courseCursor.getString(courseCursor.getColumnIndex("type")));
                    courseData.put("description", courseCursor.getString(courseCursor.getColumnIndex("description")));
                    courseData.put("sqlite_id", courseCursor.getLong(courseCursor.getColumnIndex("_id")));

                    DocumentReference courseRef = db.collection("courses").document();
                    batch.set(courseRef, courseData);

                    long courseId = courseCursor.getLong(courseCursor.getColumnIndex("_id"));
                    Cursor instanceCursor = sqliteHelper.readInstancesForCourse(courseId);
                    if (instanceCursor != null && instanceCursor.moveToFirst()) {
                        do {
                            Map<String, Object> instanceData = new HashMap<>();
                            instanceData.put("course_id", courseRef.getId());
                            instanceData.put("date", instanceCursor.getString(instanceCursor.getColumnIndex("date")));
                            instanceData.put("teacher", instanceCursor.getString(instanceCursor.getColumnIndex("teacher")));
                            instanceData.put("comments", instanceCursor.getString(instanceCursor.getColumnIndex("comments")));
                            instanceData.put("sqlite_id", instanceCursor.getLong(instanceCursor.getColumnIndex("_id")));

                            DocumentReference instanceRef = db.collection("classes").document();
                            batch.set(instanceRef, instanceData);
                        } while (instanceCursor.moveToNext());
                        instanceCursor.close();
                    }
                } while (courseCursor.moveToNext());
                courseCursor.close();
            }
            batch.commit()
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "All data uploaded successfully to Firestore");
                    if (listener != null) {
                        listener.onUploadComplete(true, "Data uploaded successfully!");
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error uploading data to Firestore: " + e.getMessage());
                    if (listener != null) {
                        listener.onUploadComplete(false, "Upload failed: " + e.getMessage());
                    }
                });
        } catch (Exception e) {
            Log.e(TAG, "Error in uploadFreshData: " + e.getMessage());
            if (listener != null) {
                listener.onUploadComplete(false, "Error: " + e.getMessage());
            }
        }
    }

    public interface OnUploadCompleteListener {
        void onUploadComplete(boolean success, String message);
    }
} 
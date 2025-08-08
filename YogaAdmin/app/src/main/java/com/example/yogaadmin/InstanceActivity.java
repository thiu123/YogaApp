package com.example.yogaadmin;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.database.Cursor;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.DayOfWeek;

public class InstanceActivity extends AppCompatActivity {
    private long courseId;
    private InstanceAdapter adapter;
    private ListView lvInstances;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_instance);

        courseId = getIntent().getLongExtra("course_id", -1);
        if (courseId == -1) {
            Toast.makeText(this, "No course selected", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        lvInstances = findViewById(R.id.lvInstances);
        adapter = new InstanceAdapter(this, courseId);
        lvInstances.setAdapter(adapter);

        findViewById(R.id.btnAddInstance).setOnClickListener(v -> showInstanceDialog(null));
    }

    public void onBackPressed(View v) {
        finish();
    }

    private void showInstanceDialog(InstanceData instance) {
        boolean isEdit = instance != null;
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(isEdit ? "Edit Class" : "Add Class");
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_instance, null, false);
        EditText edDate = dialogView.findViewById(R.id.edDate);
        EditText edTeacher = dialogView.findViewById(R.id.edTeacher);
        EditText edComments = dialogView.findViewById(R.id.edComments);
        if (isEdit) {
            edDate.setText(instance.date);
            edTeacher.setText(instance.teacher);
            edComments.setText(instance.comments);
        }
        builder.setView(dialogView);
        builder.setPositiveButton(isEdit ? "Update" : "Add", (dialog, which) -> {
            String date = edDate.getText().toString().trim();
            String teacher = edTeacher.getText().toString().trim();
            String comments = edComments.getText().toString().trim();
            if (date.isEmpty() || teacher.isEmpty()) {
                Toast.makeText(this, "Date and Teacher are required", Toast.LENGTH_SHORT).show();
                return;
            }
            // Validate date matches course's day of week
            String courseDay = MainActivity.helper.getCourseDayOfWeek(courseId);
            if (!isDateMatchingDayOfWeek(date, courseDay)) {
                Toast.makeText(this, "Date does not match course's day of week (" + courseDay + ")", Toast.LENGTH_LONG).show();
                return;
            }
            if (isEdit) {
                MainActivity.helper.updateInstance(instance.id, date, teacher, comments);
                Toast.makeText(this, "Class updated", Toast.LENGTH_SHORT).show();
            } else {
                MainActivity.helper.createInstance(courseId, date, teacher, comments);
                Toast.makeText(this, "Class added", Toast.LENGTH_SHORT).show();
            }
            adapter.reload();
        });
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private boolean isDateMatchingDayOfWeek(String dateStr, String courseDay) {
        try {
            LocalDate date = LocalDate.parse(dateStr, DateTimeFormatter.ISO_LOCAL_DATE);
            DayOfWeek dayOfWeek = date.getDayOfWeek();
            return dayOfWeek.name().equalsIgnoreCase(courseDay.toUpperCase());
        } catch (DateTimeParseException | NullPointerException e) {
            return false;
        }
    }

    private class InstanceAdapter extends BaseAdapter {
        private Context context;
        private long courseId;
        private Cursor cursor;

        public InstanceAdapter(Context context, long courseId) {
            this.context = context;
            this.courseId = courseId;
            reload();
        }

        public void reload() {
            if (cursor != null) cursor.close();
            cursor = MainActivity.helper.readInstancesForCourse(courseId);
            notifyDataSetChanged();
        }

        @Override
        public int getCount() {
            return cursor != null ? cursor.getCount() : 0;
        }

        @Override
        public Object getItem(int position) {
            if (cursor != null && cursor.moveToPosition(position)) {
                return new InstanceData(
                    cursor.getLong(cursor.getColumnIndex("_id")),
                    cursor.getString(cursor.getColumnIndex("date")),
                    cursor.getString(cursor.getColumnIndex("teacher")),
                    cursor.getString(cursor.getColumnIndex("comments"))
                );
            }
            return null;
        }

        @Override
        public long getItemId(int position) {
            if (cursor != null && cursor.moveToPosition(position)) {
                return cursor.getLong(cursor.getColumnIndex("_id"));
            }
            return 0;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            if (convertView == null) {
                convertView = LayoutInflater.from(context).inflate(R.layout.instance_item, parent, false);
            }
            cursor.moveToPosition(position);
            String date = cursor.getString(cursor.getColumnIndex("date"));
            String teacher = cursor.getString(cursor.getColumnIndex("teacher"));
            String comments = cursor.getString(cursor.getColumnIndex("comments"));
            long id = cursor.getLong(cursor.getColumnIndex("_id"));

            ((TextView) convertView.findViewById(R.id.tvDate)).setText("Date: " + date);
            ((TextView) convertView.findViewById(R.id.tvTeacher)).setText("Teacher: " + teacher);
            ((TextView) convertView.findViewById(R.id.tvComments)).setText("Comments: " + comments);

            Button btnEdit = convertView.findViewById(R.id.btnEditInstance);
            Button btnDelete = convertView.findViewById(R.id.btnDeleteInstance);

            btnEdit.setOnClickListener(v -> showInstanceDialog(new InstanceData(id, date, teacher, comments)));
            btnDelete.setOnClickListener(v -> {
                new AlertDialog.Builder(context)
                    .setTitle("Delete Class")
                    .setMessage("Are you sure you want to delete this class?")
                    .setPositiveButton("Delete", (dialog, which) -> {
                        MainActivity.helper.deleteInstance(id);
                        reload();
                        Toast.makeText(context, "Class deleted", Toast.LENGTH_SHORT).show();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
            });
            return convertView;
        }
    }

    private static class InstanceData {
        long id;
        String date, teacher, comments;
        InstanceData(long id, String date, String teacher, String comments) {
            this.id = id;
            this.date = date;
            this.teacher = teacher;
            this.comments = comments;
        }
    }
} 
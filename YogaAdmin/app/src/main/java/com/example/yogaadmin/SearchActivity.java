package com.example.yogaadmin;

import android.app.AlertDialog;
import android.content.Context;
import android.database.Cursor;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.DayOfWeek;

public class SearchActivity extends AppCompatActivity {
    private ListView lvSearchResults;
    private SearchResultsAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_search);

        // Setup toolbar
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        getSupportActionBar().setDisplayShowHomeEnabled(true);

        lvSearchResults = findViewById(R.id.lvSearchResults);
        adapter = new SearchResultsAdapter(this);
        lvSearchResults.setAdapter(adapter);
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }

    public void onSearchClick(View v) {
        String teacherName = ((EditText) findViewById(R.id.edTeacherName)).getText().toString().trim();
        String date = ((EditText) findViewById(R.id.edDate)).getText().toString().trim();
        String dayOfWeek = ((Spinner) findViewById(R.id.spDayOfWeek)).getSelectedItem().toString();

        // Check if at least one search criteria is provided
        if (teacherName.isEmpty() && date.isEmpty() && dayOfWeek.equals("Select Day")) {
            Toast.makeText(this, "Please enter at least one search criteria", Toast.LENGTH_SHORT).show();
            return;
        }

        // Perform search
        Cursor results = MainActivity.helper.searchClasses(teacherName, date, dayOfWeek);
        adapter.updateResults(results);

        if (results.getCount() == 0) {
            Toast.makeText(this, "No classes found matching your criteria", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "Found " + results.getCount() + " class(es)", Toast.LENGTH_SHORT).show();
        }
    }

    private class SearchResultsAdapter extends BaseAdapter {
        private Context context;
        private Cursor cursor;

        public SearchResultsAdapter(Context context) {
            this.context = context;
        }

        public void updateResults(Cursor newCursor) {
            if (cursor != null) cursor.close();
            cursor = newCursor;
            notifyDataSetChanged();
        }

        @Override
        public int getCount() {
            return cursor != null ? cursor.getCount() : 0;
        }

        @Override
        public Object getItem(int position) {
            if (cursor != null && cursor.moveToPosition(position)) {
                return new SearchResult(
                    cursor.getLong(cursor.getColumnIndex("_id")),
                    cursor.getString(cursor.getColumnIndex("date")),
                    cursor.getString(cursor.getColumnIndex("teacher")),
                    cursor.getString(cursor.getColumnIndex("comments")),
                    cursor.getLong(cursor.getColumnIndex("course_id"))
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
                convertView = LayoutInflater.from(context).inflate(android.R.layout.simple_list_item_1, parent, false);
            }

            cursor.moveToPosition(position);
            String date = cursor.getString(cursor.getColumnIndex("date"));
            String teacher = cursor.getString(cursor.getColumnIndex("teacher"));
            String comments = cursor.getString(cursor.getColumnIndex("comments"));
            long courseId = cursor.getLong(cursor.getColumnIndex("course_id"));

            // Get course details
            String courseDay = MainActivity.helper.getCourseDayOfWeek(courseId);
            String courseTime = MainActivity.helper.getCourseTime(courseId);
            String courseType = MainActivity.helper.getCourseType(courseId);

            String displayText = String.format("Date: %s\nTeacher: %s\nCourse: %s %s (%s)\nComments: %s",
                date, teacher, courseDay, courseTime, courseType, comments);

            ((TextView) convertView.findViewById(android.R.id.text1)).setText(displayText);

            // Handle click to show full details
            convertView.setOnClickListener(v -> showFullDetails(position));

            return convertView;
        }

        private void showFullDetails(int position) {
            SearchResult result = (SearchResult) getItem(position);
            if (result == null) return;

            // Get full course details
            String courseDay = MainActivity.helper.getCourseDayOfWeek(result.courseId);
            String courseTime = MainActivity.helper.getCourseTime(result.courseId);
            String courseType = MainActivity.helper.getCourseType(result.courseId);
            String courseDuration = MainActivity.helper.getCourseDuration(result.courseId);
            String coursePrice = MainActivity.helper.getCoursePrice(result.courseId);
            String courseDescription = MainActivity.helper.getCourseDescription(result.courseId);

            StringBuilder details = new StringBuilder();
            details.append("COURSE DETAILS:\n");
            details.append("Day: ").append(courseDay).append("\n");
            details.append("Time: ").append(courseTime).append("\n");
            details.append("Type: ").append(courseType).append("\n");
            details.append("Duration: ").append(courseDuration).append("\n");
            details.append("Price: ").append(coursePrice).append("\n");
            if (courseDescription != null && !courseDescription.isEmpty()) {
                details.append("Description: ").append(courseDescription).append("\n");
            }
            details.append("\nCLASS DETAILS:\n");
            details.append("Date: ").append(result.date).append("\n");
            details.append("Teacher: ").append(result.teacher).append("\n");
            if (result.comments != null && !result.comments.isEmpty()) {
                details.append("Comments: ").append(result.comments).append("\n");
            }

            new AlertDialog.Builder(context)
                .setTitle("Full Details")
                .setMessage(details.toString())
                .setPositiveButton("OK", null)
                .show();
        }
    }

    private static class SearchResult {
        long id;
        String date, teacher, comments;
        long courseId;

        SearchResult(long id, String date, String teacher, String comments, long courseId) {
            this.id = id;
            this.date = date;
            this.teacher = teacher;
            this.comments = comments;
            this.courseId = courseId;
        }
    }
} 
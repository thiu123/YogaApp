package com.example.yogaadmin;

import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.cursoradapter.widget.ResourceCursorAdapter;

public class MainActivity extends AppCompatActivity {

    public static DatabaseHelper helper;
    private FirestoreHelper firestoreHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        helper = new DatabaseHelper(getApplicationContext());
        firestoreHelper = new FirestoreHelper(helper);

        // Setup toolbar
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        // Add sample data only if database is empty
        Cursor c = helper.readAllYogaCourse();
        if (c == null || c.getCount() == 0) {
            helper.createNewYogaCourse("Tuesday", "10:00", 15, "60 minutes", 10.0f, "Flow Yoga", "A gentle morning flow class");
        }
        if (c != null) c.close();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        
        if (id == R.id.action_search) {
            Intent searchIntent = new Intent(this, SearchActivity.class);
            startActivity(searchIntent);
            return true;
        } else if (id == R.id.action_add_course) {
            Intent createIntent = new Intent(this, CreateYogaCourse.class);
            startActivity(createIntent);
            return true;
        } else if (id == R.id.action_upload_to_firebase) {
            uploadDataToFirebase();
            return true;
        } else if (id == R.id.action_bookings) {
            Intent bookingsIntent = new Intent(this, BookingsActivity.class);
            startActivity(bookingsIntent);
            return true;
        }
        
        return super.onOptionsItemSelected(item);
    }

    private void uploadDataToFirebase() {
        Toast.makeText(this, "Uploading data to Firebase...", Toast.LENGTH_SHORT).show();
        
        firestoreHelper.uploadAllDataToFirestore(new FirestoreHelper.OnUploadCompleteListener() {
            @Override
            public void onUploadComplete(boolean success, String message) {
                runOnUiThread(() -> {
                    if (success) {
                        Toast.makeText(MainActivity.this, "✅ " + message, Toast.LENGTH_LONG).show();
                    } else {
                        Toast.makeText(MainActivity.this, "❌ " + message, Toast.LENGTH_LONG).show();
                    }
                });
            }
        });
    }

    public void onCreateYogaCourse(View v) {
        Intent i = new Intent(getApplicationContext(), CreateYogaCourse.class);
        startActivity(i);
    }

    @Override
    protected void onStart() {
        super.onStart();
        Cursor r = helper.readAllYogaCourse();
        YogaCourseCursorAdapter adapter = new YogaCourseCursorAdapter(this, R.layout.yoga_course_item, r, 0);
        ListView listView = findViewById(R.id.lvCourse);
        listView.setAdapter(adapter);
        listView.setOnItemClickListener((parent, view, position, id) ->
                Toast.makeText(this, "Clicked item " + position, Toast.LENGTH_LONG).show());
    }
}

class YogaCourseCursorAdapter extends ResourceCursorAdapter {

    public YogaCourseCursorAdapter(Context context, int layout, Cursor cursor, int flags) {
        super(context, layout, cursor, flags);
    }

    @SuppressWarnings("Range")
    @Override
    public void bindView(View view, Context context, Cursor cursor) {
        TextView dow = (TextView) view.findViewById(R.id.tvDayOfWeek);
        TextView type = (TextView) view.findViewById(R.id.tvType);
        TextView time = (TextView) view.findViewById(R.id.tvTime);
        TextView capacity = (TextView) view.findViewById(R.id.tvCapacity);
        TextView duration = (TextView) view.findViewById(R.id.tvDuration);
        TextView des = (TextView) view.findViewById(R.id.tvDescription);
        TextView price = (TextView) view.findViewById(R.id.tvPrice);

        dow.setText(cursor.getString(cursor.getColumnIndex("dayofweek")));
        type.setText(cursor.getString(cursor.getColumnIndex("type")));
        time.setText(cursor.getString(cursor.getColumnIndex("time")));
        capacity.setText("Capacity: " + cursor.getInt(cursor.getColumnIndex("capacity")));
        duration.setText("Duration: " + cursor.getString(cursor.getColumnIndex("duration")));
        des.setText(cursor.getString(cursor.getColumnIndex("description")));
        price.setText(cursor.getString(cursor.getColumnIndex("tPrice")));

        // Handle Edit and Delete buttons
        View btnEdit = view.findViewById(R.id.btnEdit);
        View btnDelete = view.findViewById(R.id.btnDelete);
        View btnInstances = view.findViewById(R.id.btnInstances);
        long courseId = cursor.getLong(cursor.getColumnIndex("_id"));

        btnEdit.setOnClickListener(v -> {
            Intent editIntent = new Intent(context, CreateYogaCourse.class);
            editIntent.putExtra("edit_course_id", courseId);
            context.startActivity(editIntent);
        });

        btnDelete.setOnClickListener(v -> {
            MainActivity.helper.deleteYogaCourse(courseId);
            // Refresh the list
            Cursor newCursor = MainActivity.helper.readAllYogaCourse();
            this.changeCursor(newCursor);
            Toast.makeText(context, "Deleted course id: " + courseId, Toast.LENGTH_SHORT).show();
        });

        btnInstances.setOnClickListener(v -> {
            Intent instanceIntent = new Intent(context, InstanceActivity.class);
            instanceIntent.putExtra("course_id", courseId);
            context.startActivity(instanceIntent);
        });
    }
}
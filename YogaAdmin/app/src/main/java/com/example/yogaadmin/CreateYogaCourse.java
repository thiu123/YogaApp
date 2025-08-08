package com.example.yogaadmin;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;
import android.app.AlertDialog;

import androidx.appcompat.app.AppCompatActivity;

import android.database.Cursor;

public class CreateYogaCourse extends AppCompatActivity {

    private Long editCourseId = null;

    @SuppressLint("Range")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_yoga_course);

        // Check if editing
        if (getIntent().hasExtra("edit_course_id")) {
            editCourseId = getIntent().getLongExtra("edit_course_id", -1);
            if (editCourseId != -1) {
                Cursor cursor = MainActivity.helper.readAllYogaCourse();
                if (cursor.moveToFirst()) {
                    do {
                        if (cursor.getLong(cursor.getColumnIndex("_id")) == editCourseId) {
                            setSpinnerToValue((Spinner) findViewById(R.id.spDayOfWeek), cursor.getString(cursor.getColumnIndex("dayofweek")));
                            setSpinnerToValue((Spinner) findViewById(R.id.spTime), cursor.getString(cursor.getColumnIndex("time")));
                            setSpinnerToValue((Spinner) findViewById(R.id.spType), cursor.getString(cursor.getColumnIndex("type")));
                            ((EditText) findViewById(R.id.edCapacity)).setText(String.valueOf(cursor.getInt(cursor.getColumnIndex("capacity"))));
                            ((EditText) findViewById(R.id.edDuration)).setText(cursor.getString(cursor.getColumnIndex("duration")));
                            ((EditText) findViewById(R.id.edmDes)).setText(cursor.getString(cursor.getColumnIndex("description")));
                            ((EditText) findViewById(R.id.edPrice)).setText(cursor.getString(cursor.getColumnIndex("tPrice")));
                            break;
                        }
                    } while (cursor.moveToNext());
                }
                cursor.close();
                ((android.widget.Button) findViewById(R.id.btnCreateOrUpdate)).setText("Update");
            }
        }
    }

    public void onBackPressed(View v) {
        finish();
    }

    private void setSpinnerToValue(Spinner spinner, String value) {
        for (int i = 0; i < spinner.getCount(); i++) {
            if (spinner.getItemAtPosition(i).toString().equals(value)) {
                spinner.setSelection(i);
                break;
            }
        }
    }

    public void onClickCreateYogaCourse(View v) {
        final String dayOfWeek, time, type, des, duration;
        int capacity;
        float price;
        Spinner sp;
        boolean valid = true;
        StringBuilder errorMsg = new StringBuilder();

        sp = findViewById(R.id.spDayOfWeek);
        dayOfWeek = sp.getSelectedItem() != null ? sp.getSelectedItem().toString().trim() : "";
        if (dayOfWeek.isEmpty()) {
            valid = false;
            errorMsg.append("- Day of the week is required.\n");
        }

        sp = findViewById(R.id.spTime);
        time = sp.getSelectedItem() != null ? sp.getSelectedItem().toString().trim() : "";
        if (time.isEmpty()) {
            valid = false;
            errorMsg.append("- Time is required.\n");
        }

        sp = findViewById(R.id.spType);
        type = sp.getSelectedItem() != null ? sp.getSelectedItem().toString().trim() : "";
        if (type.isEmpty()) {
            valid = false;
            errorMsg.append("- Type of class is required.\n");
        }

        String capacityStr = ((EditText) findViewById(R.id.edCapacity)).getText().toString().trim();
        if (capacityStr.isEmpty()) {
            valid = false;
            errorMsg.append("- Capacity is required.\n");
            capacity = 0;
        } else {
            try {
                capacity = Integer.parseInt(capacityStr);
                if (capacity <= 0) {
                    valid = false;
                    errorMsg.append("- Capacity must be greater than 0.\n");
                }
            } catch (NumberFormatException e) {
                valid = false;
                errorMsg.append("- Capacity must be a number.\n");
                capacity = 0;
            }
        }

        duration = ((EditText) findViewById(R.id.edDuration)).getText().toString().trim();
        if (duration.isEmpty()) {
            valid = false;
            errorMsg.append("- Duration is required.\n");
        }

        String priceStr = ((EditText) findViewById(R.id.edPrice)).getText().toString().trim();
        if (priceStr.isEmpty()) {
            valid = false;
            errorMsg.append("- Price is required.\n");
            price = 0;
        } else {
            try {
                price = Float.parseFloat(priceStr);
                if (price < 0) {
                    valid = false;
                    errorMsg.append("- Price must be non-negative.\n");
                }
            } catch (NumberFormatException e) {
                valid = false;
                errorMsg.append("- Price must be a number.\n");
                price = 0;
            }
        }

        des = ((EditText) findViewById(R.id.edmDes)).getText().toString().trim();

        if (!valid) {
            new AlertDialog.Builder(this)
                    .setTitle("Input Error")
                    .setMessage(errorMsg.toString())
                    .setPositiveButton("OK", null)
                    .show();
            return;
        }

        StringBuilder confirmMsg = new StringBuilder();
        confirmMsg.append("Day: ").append(dayOfWeek).append("\n");
        confirmMsg.append("Time: ").append(time).append("\n");
        confirmMsg.append("Type: ").append(type).append("\n");
        confirmMsg.append("Capacity: ").append(capacity).append("\n");
        confirmMsg.append("Duration: ").append(duration).append("\n");
        confirmMsg.append("Price: ").append(price).append("\n");
        if (!des.isEmpty()) confirmMsg.append("Description: ").append(des).append("\n");

        // Create final copies for lambda expression
        final int finalCapacity = capacity;
        final float finalPrice = price;
        new AlertDialog.Builder(this)
                .setTitle(editCourseId != null ? "Confirm Update" : "Confirm Create")
                .setMessage(confirmMsg.toString())
                .setPositiveButton("Confirm", (dialog, which) -> {
                    if (editCourseId != null) {
                        MainActivity.helper.updateYogaCourse(editCourseId, dayOfWeek, time, finalCapacity, duration, finalPrice, type, des);
                        Toast.makeText(this, "Yoga course updated", Toast.LENGTH_LONG).show();
                    } else {
                        MainActivity.helper.createNewYogaCourse(dayOfWeek, time, finalCapacity, duration, finalPrice, type, des);
                        Toast.makeText(this, "A yoga class is just created", Toast.LENGTH_LONG).show();
                    }
                    finish();
                })
                .setNegativeButton("Edit", null)
                .show();
    }
}

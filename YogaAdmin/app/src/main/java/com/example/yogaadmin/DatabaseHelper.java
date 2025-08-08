package com.example.yogaadmin;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import java.util.ArrayList;
import java.util.List;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final int DATABASE_VERSION = 3;

    public DatabaseHelper(Context context) {
        super(context, "YogaDB", null, DATABASE_VERSION);
        // Don't open the database here, let it be opened when needed
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        try {
            String CREATE_TABLE_YOGACOURSE = "create table YogaCourse(" +
                    "_id integer primary key autoincrement," +
                    "dayofweek text," +
                    "time text," +
                    "capacity integer," +
                    "duration text," +
                    "tPrice float," +
                    "type text," +
                    "description text)";
            db.execSQL(CREATE_TABLE_YOGACOURSE);

            String CREATE_TABLE_INSTANCE = "create table Instance(" +
                    "_id integer primary key autoincrement," +
                    "course_id integer," +
                    "date text," +
                    "teacher text," +
                    "comments text," +
                    "FOREIGN KEY(course_id) REFERENCES YogaCourse(_id) ON DELETE CASCADE)";
            db.execSQL(CREATE_TABLE_INSTANCE);
            
            Log.d("DatabaseHelper", "Database tables created successfully");
        } catch (Exception e) {
            Log.e("DatabaseHelper", "Error creating database tables: " + e.getMessage());
            throw e;
        }
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS Instance");
        db.execSQL("DROP TABLE IF EXISTS YogaCourse");
        Log.w(this.getClass().getName(),
                "Database upgrade to version " + newVersion + " - old data lost");
        onCreate(db);
    }

    public long createNewYogaCourse(String dow, String time, int capacity, String duration, float p, String type, String des) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues rowValues = new ContentValues();
        rowValues.put("dayofweek", dow);
        rowValues.put("time", time);
        rowValues.put("capacity", capacity);
        rowValues.put("duration", duration);
        rowValues.put("tPrice", p);
        rowValues.put("type", type);
        rowValues.put("description", des);
        return db.insertOrThrow("YogaCourse", null, rowValues);
    }

    public Cursor readAllYogaCourse() {
        SQLiteDatabase db = getReadableDatabase();
        Cursor results = db.query(
                "YogaCourse",
                new String[] { "_id", "dayofweek", "time", "capacity", "duration", "tPrice", "type", "description" },
                null, null, null, null, null
        );
        results.moveToFirst();
        return results;
    }

    public int updateYogaCourse(long id, String dow, String time, int capacity, String duration, float p, String type, String des) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues rowValues = new ContentValues();
        rowValues.put("dayofweek", dow);
        rowValues.put("time", time);
        rowValues.put("capacity", capacity);
        rowValues.put("duration", duration);
        rowValues.put("tPrice", p);
        rowValues.put("type", type);
        rowValues.put("description", des);
        return db.update("YogaCourse", rowValues, "_id = ?", new String[]{String.valueOf(id)});
    }

    public int deleteYogaCourse(long id) {
        SQLiteDatabase db = getWritableDatabase();
        return db.delete("YogaCourse", "_id = ?", new String[]{String.valueOf(id)});
    }

    // CRUD for Instance
    public long createInstance(long courseId, String date, String teacher, String comments) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues rowValues = new ContentValues();
        rowValues.put("course_id", courseId);
        rowValues.put("date", date);
        rowValues.put("teacher", teacher);
        rowValues.put("comments", comments);
        return db.insertOrThrow("Instance", null, rowValues);
    }

    public Cursor readInstancesForCourse(long courseId) {
        try {
            SQLiteDatabase db = getReadableDatabase();
            return db.query(
            "Instance",
            new String[] {"_id", "course_id", "date", "teacher", "comments"},
            "course_id = ?",
            new String[]{String.valueOf(courseId)},
            null, null, "date ASC"
        );
        } catch (Exception e) {
            Log.e("DatabaseHelper", "Error reading instances for course " + courseId + ": " + e.getMessage());
            throw e;
        }
    }

    public int updateInstance(long instanceId, String date, String teacher, String comments) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues rowValues = new ContentValues();
        rowValues.put("date", date);
        rowValues.put("teacher", teacher);
        rowValues.put("comments", comments);
        return db.update("Instance", rowValues, "_id = ?", new String[]{String.valueOf(instanceId)});
    }

    public int deleteInstance(long instanceId) {
        SQLiteDatabase db = getWritableDatabase();
        return db.delete("Instance", "_id = ?", new String[]{String.valueOf(instanceId)});
    }

    public String getCourseDayOfWeek(long courseId) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query("YogaCourse", new String[]{"dayofweek"}, "_id = ?", new String[]{String.valueOf(courseId)}, null, null, null);
        String day = null;
        if (cursor.moveToFirst()) {
            day = cursor.getString(cursor.getColumnIndex("dayofweek"));
        }
        cursor.close();
        return day;
    }

    // Search functionality
    public Cursor searchClasses(String teacherName, String date, String dayOfWeek) {
        SQLiteDatabase db = getReadableDatabase();
        
        StringBuilder query = new StringBuilder();
        query.append("SELECT i._id, i.course_id, i.date, i.teacher, i.comments ");
        query.append("FROM Instance i ");
        query.append("INNER JOIN YogaCourse c ON i.course_id = c._id ");
        query.append("WHERE 1=1 ");
        
        List<String> selectionArgsList = new ArrayList<>();
        
        // Add teacher name filter (partial match)
        if (teacherName != null && !teacherName.isEmpty()) {
            query.append("AND i.teacher LIKE ? ");
            selectionArgsList.add("%" + teacherName + "%");
        }
        
        // Add date filter
        if (date != null && !date.isEmpty()) {
            query.append("AND i.date = ? ");
            selectionArgsList.add(date);
        }
        
        // Add day of week filter
        if (dayOfWeek != null && !dayOfWeek.isEmpty() && !dayOfWeek.equals("Select Day")) {
            query.append("AND c.dayofweek = ? ");
            selectionArgsList.add(dayOfWeek);
        }
        
        query.append("ORDER BY i.date ASC");
        
        String[] selectionArgs = selectionArgsList.toArray(new String[0]);
        return db.rawQuery(query.toString(), selectionArgs);
    }

    // Helper methods for getting course details
    public String getCourseTime(long courseId) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query("YogaCourse", new String[]{"time"}, "_id = ?", new String[]{String.valueOf(courseId)}, null, null, null);
        String time = null;
        if (cursor.moveToFirst()) {
            time = cursor.getString(cursor.getColumnIndex("time"));
        }
        cursor.close();
        return time;
    }

    public String getCourseType(long courseId) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query("YogaCourse", new String[]{"type"}, "_id = ?", new String[]{String.valueOf(courseId)}, null, null, null);
        String type = null;
        if (cursor.moveToFirst()) {
            type = cursor.getString(cursor.getColumnIndex("type"));
        }
        cursor.close();
        return type;
    }

    public String getCourseDuration(long courseId) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query("YogaCourse", new String[]{"duration"}, "_id = ?", new String[]{String.valueOf(courseId)}, null, null, null);
        String duration = null;
        if (cursor.moveToFirst()) {
            duration = cursor.getString(cursor.getColumnIndex("duration"));
        }
        cursor.close();
        return duration;
    }

    public String getCoursePrice(long courseId) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query("YogaCourse", new String[]{"tPrice"}, "_id = ?", new String[]{String.valueOf(courseId)}, null, null, null);
        String price = null;
        if (cursor.moveToFirst()) {
            price = cursor.getString(cursor.getColumnIndex("tPrice"));
        }
        cursor.close();
        return price;
    }

    public String getCourseDescription(long courseId) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query("YogaCourse", new String[]{"description"}, "_id = ?", new String[]{String.valueOf(courseId)}, null, null, null);
        String description = null;
        if (cursor.moveToFirst()) {
            description = cursor.getString(cursor.getColumnIndex("description"));
        }
        cursor.close();
        return description;
    }
}

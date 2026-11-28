package com.example.labreservation;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;

public class ReservationDatabase extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "lab_reservation.db";
    private static final int DATABASE_VERSION = 1;

    public ReservationDatabase(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE users (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "user_id TEXT UNIQUE NOT NULL," +
                "full_name TEXT NOT NULL," +
                "password_hash TEXT NOT NULL," +
                "role TEXT NOT NULL)");

        db.execSQL("CREATE TABLE reservations (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "course TEXT NOT NULL," +
                "date TEXT NOT NULL," +
                "time TEXT NOT NULL," +
                "room TEXT NOT NULL," +
                "year_level TEXT NOT NULL," +
                "status TEXT NOT NULL)");

        insertReservation(db, "Operating System", "June 10, 2024", "8:00 AM - 10:00 AM", "SF 01", "1st Year");
        insertReservation(db, "Database Systems", "June 11, 2024", "10:00 AM - 12:00 PM", "Lab 02", "2nd Year");
        insertReservation(db, "Computer Networks", "June 12, 2024", "1:00 PM - 3:00 PM", "Hall A", "2nd Year");
        insertReservation(db, "Information Communication Technology", "June 13, 2024", "3:00 PM - 5:00 PM", "Lab 01", "1st Year");

        insertUser(db, "demo", "Demo Student", "123456", "Student");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS reservations");
        db.execSQL("DROP TABLE IF EXISTS users");
        onCreate(db);
    }

    private void insertReservation(SQLiteDatabase db, String course, String date,
                                   String time, String room, String yearLevel) {
        ContentValues values = new ContentValues();
        values.put("course", course);
        values.put("date", date);
        values.put("time", time);
        values.put("room", room);
        values.put("year_level", yearLevel);
        values.put("status", "Confirmed");
        db.insert("reservations", null, values);
    }

    private void insertUser(SQLiteDatabase db, String userId, String name,
                            String password, String role) {
        ContentValues values = new ContentValues();
        values.put("user_id", userId);
        values.put("full_name", name);
        values.put("password_hash", hashPassword(password));
        values.put("role", role);
        db.insert("users", null, values);
    }

    public boolean registerUser(String userId, String fullName,
                                String password, String role) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            Cursor existing = db.rawQuery(
                    "SELECT id FROM users WHERE user_id = ?",
                    new String[]{userId});
            boolean duplicate = existing.moveToFirst();
            existing.close();
            if (duplicate) return false;

            ContentValues values = new ContentValues();
            values.put("user_id", userId);
            values.put("full_name", fullName);
            values.put("password_hash", hashPassword(password));
            values.put("role", role);
            db.insertOrThrow("users", null, values);
            db.setTransactionSuccessful();
            return true;
        } catch (Exception exception) {
            return false;
        } finally {
            db.endTransaction();
        }
    }

    public boolean validateLogin(String userId, String password) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT password_hash FROM users WHERE user_id = ?",
                new String[]{userId});
        try {
            if (cursor.moveToFirst()) {
                return cursor.getString(0).equals(hashPassword(password));
            }
            return false;
        } finally {
            cursor.close();
        }
    }

    public boolean resetPassword(String userId, String newPassword) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("password_hash", hashPassword(newPassword));
        return db.update("users", values, "user_id = ?", new String[]{userId}) > 0;
    }

    public String getFullName(String userId) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT full_name FROM users WHERE user_id = ?",
                new String[]{userId});
        try {
            return cursor.moveToFirst() ? cursor.getString(0) : "Student";
        } finally {
            cursor.close();
        }
    }

    public List<Reservation> getReservations(String courseFilter) {
        List<Reservation> reservations = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor;

        if (courseFilter == null || courseFilter.isEmpty()
                || courseFilter.equals("All Courses")) {
            cursor = db.rawQuery(
                    "SELECT course, date, time, room, year_level, status FROM reservations",
                    null);
        } else {
            cursor = db.rawQuery(
                    "SELECT course, date, time, room, year_level, status " +
                            "FROM reservations WHERE course = ?",
                    new String[]{courseFilter});
        }

        try {
            while (cursor.moveToNext()) {
                reservations.add(new Reservation(
                        cursor.getString(0),
                        cursor.getString(1),
                        cursor.getString(2),
                        cursor.getString(3),
                        cursor.getString(4),
                        cursor.getString(5)));
            }
        } finally {
            cursor.close();
        }
        return reservations;
    }

    public List<String> getCourseNames() {
        List<String> courses = new ArrayList<>();
        courses.add("All Courses");
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT DISTINCT course FROM reservations ORDER BY course", null);
        try {
            while (cursor.moveToNext()) {
                courses.add(cursor.getString(0));
            }
        } finally {
            cursor.close();
        }
        return courses;
    }

    private static String hashPassword(String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(password.getBytes(StandardCharsets.UTF_8));
            StringBuilder output = new StringBuilder();
            for (byte value : bytes) {
                output.append(String.format("%02x", value));
            }
            return output.toString();
        } catch (Exception exception) {
            throw new RuntimeException("Password hashing failed");
        }
    }

    public static class Reservation {
        public final String course;
        public final String date;
        public final String time;
        public final String room;
        public final String yearLevel;
        public final String status;

        Reservation(String course, String date, String time,
                    String room, String yearLevel, String status) {
            this.course = course;
            this.date = date;
            this.time = time;
            this.room = room;
            this.yearLevel = yearLevel;
            this.status = status;
        }
    }
}

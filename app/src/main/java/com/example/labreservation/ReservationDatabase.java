package com.example.labreservation;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class ReservationDatabase extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "lab_reservation.db";
    private static final int DATABASE_VERSION = 2;
    private static final int PASSWORD_ITERATIONS = 600_000;
    private static final int PASSWORD_SALT_BYTES = 16;
    private static final int PASSWORD_KEY_BITS = 256;
    private static final String PASSWORD_FORMAT = "pbkdf2-sha1";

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

        insertReservation(db, "Operating System", ScheduleDateFormatter.dateForOffset(0), "8:00 AM - 10:00 AM", "SF 01", "1st Year");
        insertReservation(db, "Database Systems", ScheduleDateFormatter.dateForOffset(1), "10:00 AM - 12:00 PM", "Lab 02", "2nd Year");
        insertReservation(db, "Computer Networks", ScheduleDateFormatter.dateForOffset(2), "1:00 PM - 3:00 PM", "Hall A", "2nd Year");
        insertReservation(db, "Information Communication Technology", ScheduleDateFormatter.dateForOffset(3), "3:00 PM - 5:00 PM", "Lab 01", "1st Year");

        insertUser(db, "demo", "Demo Student", "123456", "Student");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            String[][] oldSampleDates = {
                    {"Operating System", "June 10, 2024"},
                    {"Database Systems", "June 11, 2024"},
                    {"Computer Networks", "June 12, 2024"},
                    {"Information Communication Technology", "June 13, 2024"}
            };
            for (int i = 0; i < oldSampleDates.length; i++) {
                ContentValues values = new ContentValues();
                values.put("date", ScheduleDateFormatter.dateForOffset(i));
                db.update("reservations", values,
                        "course = ? AND date = ?",
                        oldSampleDates[i]);
            }
        }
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
        Cursor existing = db.rawQuery(
                "SELECT id FROM users WHERE user_id = ?",
                new String[]{userId});
        try {
            if (existing.moveToFirst()) return false;
        } finally {
            existing.close();
        }

        String passwordHash = hashPassword(password);
        db.beginTransaction();
        try {
            ContentValues values = new ContentValues();
            values.put("user_id", userId);
            values.put("full_name", fullName);
            values.put("password_hash", passwordHash);
            values.put("role", role);
            long insertedId = db.insertWithOnConflict(
                    "users", null, values, SQLiteDatabase.CONFLICT_IGNORE);
            if (insertedId == -1) return false;
            db.setTransactionSuccessful();
            return true;
        } finally {
            db.endTransaction();
        }
    }

    public boolean validateLogin(String userId, String password) {
        SQLiteDatabase db = getWritableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT password_hash FROM users WHERE user_id = ?",
                new String[]{userId});
        String storedHash;
        try {
            if (!cursor.moveToFirst()) return false;
            storedHash = cursor.getString(0);
        } finally {
            cursor.close();
        }

        if (storedHash.startsWith(PASSWORD_FORMAT + "$")) {
            return verifyPassword(password, storedHash);
        }
        if (!MessageDigest.isEqual(
                legacyHash(password).getBytes(StandardCharsets.UTF_8),
                storedHash.getBytes(StandardCharsets.UTF_8))) {
            return false;
        }

        ContentValues values = new ContentValues();
        values.put("password_hash", hashPassword(password));
        db.update("users", values, "user_id = ?", new String[]{userId});
        return true;
    }

    public boolean changePassword(String userId, String currentPassword,
                                 String newPassword) {
        if (!validateLogin(userId, currentPassword)) return false;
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
                    "SELECT course, date, time, room, year_level, status " +
                            "FROM reservations ORDER BY id",
                    null);
        } else {
            cursor = db.rawQuery(
                    "SELECT course, date, time, room, year_level, status " +
                            "FROM reservations WHERE course = ? ORDER BY id",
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
            byte[] salt = new byte[PASSWORD_SALT_BYTES];
            new SecureRandom().nextBytes(salt);
            byte[] derivedKey = derivePasswordKey(password, salt, PASSWORD_ITERATIONS);
            return PASSWORD_FORMAT + "$" + PASSWORD_ITERATIONS + "$"
                    + Base64.encodeToString(salt, Base64.NO_WRAP) + "$"
                    + Base64.encodeToString(derivedKey, Base64.NO_WRAP);
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Unable to securely hash password", exception);
        }
    }

    private static boolean verifyPassword(String password, String storedHash) {
        try {
            String[] parts = storedHash.split("\\$", 4);
            if (parts.length != 4 || !PASSWORD_FORMAT.equals(parts[0])) return false;
            int iterations = Integer.parseInt(parts[1]);
            if (iterations < 1 || iterations > 2_000_000) return false;

            byte[] salt = Base64.decode(parts[2], Base64.NO_WRAP);
            byte[] expectedKey = Base64.decode(parts[3], Base64.NO_WRAP);
            if (salt.length != PASSWORD_SALT_BYTES
                    || expectedKey.length != PASSWORD_KEY_BITS / 8) {
                return false;
            }
            byte[] actualKey = derivePasswordKey(password, salt, iterations);
            return MessageDigest.isEqual(expectedKey, actualKey);
        } catch (IllegalArgumentException exception) {
            return false;
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Unable to verify password", exception);
        }
    }

    private static byte[] derivePasswordKey(String password, byte[] salt,
                                            int iterations)
            throws GeneralSecurityException {
        PBEKeySpec spec = new PBEKeySpec(
                password.toCharArray(), salt, iterations, PASSWORD_KEY_BITS);
        try {
            SecretKeyFactory factory =
                    SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1");
            return factory.generateSecret(spec).getEncoded();
        } finally {
            spec.clearPassword();
        }
    }

    private static String legacyHash(String password) {
        try {
            byte[] bytes = MessageDigest.getInstance("SHA-256")
                    .digest(password.getBytes(StandardCharsets.UTF_8));
            StringBuilder output = new StringBuilder(bytes.length * 2);
            for (byte value : bytes) {
                output.append(String.format("%02x", value & 0xff));
            }
            return output.toString();
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("Unable to verify legacy password", exception);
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

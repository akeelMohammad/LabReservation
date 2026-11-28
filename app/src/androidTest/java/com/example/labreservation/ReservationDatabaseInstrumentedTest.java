package com.example.labreservation;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class ReservationDatabaseInstrumentedTest {

    private static final String DATABASE_NAME = "lab_reservation.db";
    private Context context;
    private ReservationDatabase database;

    @Before
    public void setUp() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        context.deleteDatabase(DATABASE_NAME);
        database = new ReservationDatabase(context);
        database.getWritableDatabase();
    }

    @After
    public void tearDown() {
        if (database != null) database.close();
        context.deleteDatabase(DATABASE_NAME);
    }

    @Test
    public void registrationRejectsDuplicateIdsAndAuthenticatesCredentials() {
        assertTrue(database.registerUser(
                "test-user", "Test User", "sample-pass-1", "Student"));
        assertFalse(database.registerUser(
                "test-user", "Another User", "sample-pass-2", "Lecturer"));

        assertTrue(database.validateLogin("test-user", "sample-pass-1"));
        assertFalse(database.validateLogin("test-user", "wrong-password"));
    }

    @Test
    public void passwordChangeRequiresTheCurrentPassword() {
        database.registerUser(
                "change-user", "Change User", "initial-pass-1", "Student");

        assertFalse(database.changePassword(
                "change-user", "incorrect-password", "replacement-pass-1"));
        assertTrue(database.validateLogin("change-user", "initial-pass-1"));

        assertTrue(database.changePassword(
                "change-user", "initial-pass-1", "replacement-pass-1"));
        assertFalse(database.validateLogin("change-user", "initial-pass-1"));
        assertTrue(database.validateLogin("change-user", "replacement-pass-1"));
    }

    @Test
    public void successfulLegacyLoginUpgradesThePasswordHash() {
        ContentValues user = new ContentValues();
        user.put("user_id", "legacy-user");
        user.put("full_name", "Legacy User");
        user.put("password_hash", legacyHash("old-password"));
        user.put("role", "Student");
        database.getWritableDatabase().insertOrThrow("users", null, user);

        assertTrue(database.validateLogin("legacy-user", "old-password"));

        Cursor cursor = database.getReadableDatabase().rawQuery(
                "SELECT password_hash FROM users WHERE user_id = ?",
                new String[]{"legacy-user"});
        try {
            assertTrue(cursor.moveToFirst());
            String upgradedHash = cursor.getString(0);
            assertTrue(upgradedHash.startsWith("pbkdf2-sha1$"));
            assertNotEquals(legacyHash("old-password"), upgradedHash);
        } finally {
            cursor.close();
        }
    }

    @Test
    public void equalPasswordsReceiveIndependentSaltedHashes() {
        assertTrue(database.registerUser(
                "salt-user-a", "Salt User A", "shared-pass-1", "Student"));
        assertTrue(database.registerUser(
                "salt-user-b", "Salt User B", "shared-pass-1", "Student"));

        Cursor cursor = database.getReadableDatabase().rawQuery(
                "SELECT password_hash FROM users " +
                        "WHERE user_id IN (?, ?) ORDER BY user_id",
                new String[]{"salt-user-a", "salt-user-b"});
        try {
            assertTrue(cursor.moveToFirst());
            String firstHash = cursor.getString(0);
            assertTrue(cursor.moveToNext());
            String secondHash = cursor.getString(0);

            assertTrue(firstHash.startsWith("pbkdf2-sha1$"));
            assertTrue(secondHash.startsWith("pbkdf2-sha1$"));
            assertNotEquals(firstHash, secondHash);
        } finally {
            cursor.close();
        }
    }

    @Test
    public void databaseUpgradePreservesUsersAndRefreshesSampleDates() {
        database.close();
        database = null;
        context.deleteDatabase(DATABASE_NAME);

        SQLiteDatabase oldDatabase = context.openOrCreateDatabase(
                DATABASE_NAME, Context.MODE_PRIVATE, null);
        oldDatabase.execSQL("CREATE TABLE users (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "user_id TEXT UNIQUE NOT NULL," +
                "full_name TEXT NOT NULL," +
                "password_hash TEXT NOT NULL," +
                "role TEXT NOT NULL)");
        oldDatabase.execSQL("CREATE TABLE reservations (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "course TEXT NOT NULL," +
                "date TEXT NOT NULL," +
                "time TEXT NOT NULL," +
                "room TEXT NOT NULL," +
                "year_level TEXT NOT NULL," +
                "status TEXT NOT NULL)");

        ContentValues user = new ContentValues();
        user.put("user_id", "existing-user");
        user.put("full_name", "Existing User");
        user.put("password_hash", legacyHash("existing-password"));
        user.put("role", "Lecturer");
        oldDatabase.insertOrThrow("users", null, user);

        ContentValues reservation = new ContentValues();
        reservation.put("course", "Operating System");
        reservation.put("date", "June 10, 2024");
        reservation.put("time", "8:00 AM - 10:00 AM");
        reservation.put("room", "SF 01");
        reservation.put("year_level", "1st Year");
        reservation.put("status", "Confirmed");
        oldDatabase.insertOrThrow("reservations", null, reservation);
        oldDatabase.setVersion(1);
        oldDatabase.close();

        database = new ReservationDatabase(context);
        assertTrue(database.validateLogin("existing-user", "existing-password"));
        assertEquals("Existing User", database.getFullName("existing-user"));
        assertEquals(ScheduleDateFormatter.dateForOffset(0),
                database.getReservations("Operating System").get(0).date);
    }

    private static String legacyHash(String password) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                    .digest(password.getBytes(StandardCharsets.UTF_8));
            StringBuilder output = new StringBuilder(hash.length * 2);
            for (byte value : hash) {
                output.append(String.format("%02x", value & 0xff));
            }
            return output.toString();
        } catch (NoSuchAlgorithmException exception) {
            throw new AssertionError("Could not create legacy test hash", exception);
        }
    }
}

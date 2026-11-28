package com.example.labreservation;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.List;

public class DashboardActivity extends AppCompatActivity {

    private ReservationDatabase database;
    private LinearLayout reservationList;
    private Spinner courseSpinner;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_dashboard);

        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main), (view, insets) -> {
                    Insets bars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars());
                    view.setPadding(bars.left, bars.top,
                            bars.right, bars.bottom);
                    return insets;
                });

        database = new ReservationDatabase(this);
        reservationList = findViewById(R.id.reservationList);
        courseSpinner = findViewById(R.id.spCourse);

        String fullName = getIntent().getStringExtra("FULL_NAME");
        TextView welcomeName = findViewById(R.id.tvWelcomeName);
        welcomeName.setText("Welcome, " + (fullName == null ? "Student" : fullName));

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                database.getCourseNames());
        courseSpinner.setAdapter(adapter);
        courseSpinner.setOnItemSelectedListener(
                new android.widget.AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(
                            android.widget.AdapterView<?> parent,
                            android.view.View view, int position, long id) {
                        loadReservations(courseSpinner.getSelectedItem().toString());
                    }

                    @Override
                    public void onNothingSelected(
                            android.widget.AdapterView<?> parent) {
                    }
                });

        findViewById(R.id.btnSchedule).setOnClickListener(
                view -> courseSpinner.setSelection(0));
        findViewById(R.id.btnHome).setOnClickListener(
                view -> courseSpinner.setSelection(0));
        findViewById(R.id.btnLogout).setOnClickListener(view -> {
            startActivity(new Intent(this, MainActivity.class));
            finishAffinity();
        });

        loadReservations("All Courses");
    }

    private void loadReservations(String courseFilter) {
        reservationList.removeAllViews();
        List<ReservationDatabase.Reservation> reservations =
                database.getReservations(courseFilter);

        if (reservations.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("No reservations found.");
            empty.setTextColor(0xFFFFFFFF);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(32, 64, 32, 32);
            reservationList.addView(empty);
            return;
        }

        for (ReservationDatabase.Reservation reservation : reservations) {
            reservationList.addView(createReservationCard(reservation));
        }
    }

    private LinearLayout createReservationCard(
            ReservationDatabase.Reservation reservation) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setPadding(20, 20, 20, 20);
        card.setBackgroundColor(0xFF414141);

        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        cardParams.bottomMargin = 24;
        card.setLayoutParams(cardParams);

        LinearLayout dateColumn = new LinearLayout(this);
        dateColumn.setOrientation(LinearLayout.VERTICAL);
        dateColumn.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams dateParams = new LinearLayout.LayoutParams(
                180, ViewGroup.LayoutParams.WRAP_CONTENT);
        dateParams.rightMargin = 20;
        dateColumn.setLayoutParams(dateParams);

        TextView date = new TextView(this);
        date.setText(reservation.date.replace(", 2024", ""));
        date.setTextColor(0xFFFFFFFF);
        date.setTextSize(18);
        date.setGravity(Gravity.CENTER);
        dateColumn.addView(date);

        LinearLayout details = new LinearLayout(this);
        details.setOrientation(LinearLayout.VERTICAL);
        details.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        TextView course = new TextView(this);
        course.setText(reservation.course);
        course.setTextColor(0xFFFFFFFF);
        course.setTextSize(16);
        course.setTypeface(null, android.graphics.Typeface.BOLD);

        TextView time = new TextView(this);
        time.setText(reservation.time);
        time.setTextColor(0xFFCCCCCC);

        TextView room = new TextView(this);
        room.setText(reservation.room + " - " + reservation.yearLevel);
        room.setTextColor(0xFFCCCCCC);

        android.widget.Button check = new android.widget.Button(this);
        check.setText("Check");
        check.setTextColor(0xFFFFFFFF);
        check.setBackgroundColor(0xFF007E82);
        check.setOnClickListener(view -> showReservationDetails(reservation));

        details.addView(course);
        details.addView(time);
        details.addView(room);
        details.addView(check);

        card.addView(dateColumn);
        card.addView(details);
        return card;
    }

    private void showReservationDetails(
            ReservationDatabase.Reservation reservation) {
        String message = "Course: " + reservation.course
                + "\nDate: " + reservation.date
                + "\nTime: " + reservation.time
                + "\nRoom: " + reservation.room
                + "\nYear: " + reservation.yearLevel
                + "\nStatus: " + reservation.status;

        new AlertDialog.Builder(this)
                .setTitle("Reservation Details")
                .setMessage(message)
                .setPositiveButton("Close", null)
                .show();
    }
}

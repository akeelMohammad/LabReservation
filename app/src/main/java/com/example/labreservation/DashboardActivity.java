package com.example.labreservation;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.view.View;
import android.widget.Button;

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
    private View homeContent;
    private View scheduleContent;
    private Button homeButton;
    private Button scheduleButton;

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
        homeContent = findViewById(R.id.homeContent);
        scheduleContent = findViewById(R.id.scheduleContent);
        homeButton = findViewById(R.id.btnHome);
        scheduleButton = findViewById(R.id.btnSchedule);

        String fullName = getIntent().getStringExtra("FULL_NAME");
        TextView welcomeName = findViewById(R.id.tvWelcomeName);
        welcomeName.setText("Welcome, " + (fullName == null ? "Student" : fullName));
        TextView reservationCount = findViewById(R.id.tvReservationCount);
        reservationCount.setText(database.getReservations("All Courses").size()
                + " reservations in the sample schedule");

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

        homeButton.setOnClickListener(view -> showHome());
        scheduleButton.setOnClickListener(view -> showSchedule());
        findViewById(R.id.btnViewSchedule).setOnClickListener(
                view -> showSchedule());
        findViewById(R.id.btnLogout).setOnClickListener(view -> {
            startActivity(new Intent(this, MainActivity.class));
            finishAffinity();
        });

        loadReservations("All Courses");
        showHome();
    }

    private void showHome() {
        homeContent.setVisibility(View.VISIBLE);
        scheduleContent.setVisibility(View.GONE);
        setSelectedNavigation(homeButton);
    }

    private void showSchedule() {
        homeContent.setVisibility(View.GONE);
        scheduleContent.setVisibility(View.VISIBLE);
        setSelectedNavigation(scheduleButton);
        if (courseSpinner.getSelectedItem() != null) {
            loadReservations(courseSpinner.getSelectedItem().toString());
        }
    }

    private void setSelectedNavigation(Button selectedButton) {
        int selected = getColor(R.color.primary_teal);
        int unselected = getColor(R.color.card_background);
        homeButton.setBackgroundTintList(ColorStateList.valueOf(
                selectedButton == homeButton ? selected : unselected));
        scheduleButton.setBackgroundTintList(ColorStateList.valueOf(
                selectedButton == scheduleButton ? selected : unselected));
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
        int padding = dp(16);
        card.setPadding(padding, padding, padding, padding);
        card.setBackgroundResource(R.drawable.reservation_card_background);

        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        cardParams.bottomMargin = dp(12);
        card.setLayoutParams(cardParams);

        LinearLayout dateColumn = new LinearLayout(this);
        dateColumn.setOrientation(LinearLayout.VERTICAL);
        dateColumn.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams dateParams = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.30f);
        dateParams.rightMargin = dp(12);
        dateColumn.setLayoutParams(dateParams);

        TextView date = new TextView(this);
        date.setText(ScheduleDateFormatter.shortDate(reservation.date));
        date.setTextColor(getColor(R.color.primary_teal));
        date.setTextSize(15);
        date.setTypeface(null, android.graphics.Typeface.BOLD);
        date.setGravity(Gravity.CENTER);
        dateColumn.addView(date);

        LinearLayout details = new LinearLayout(this);
        details.setOrientation(LinearLayout.VERTICAL);
        details.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.70f));

        TextView course = new TextView(this);
        course.setText(reservation.course);
        course.setTextColor(getColor(R.color.white));
        course.setTextSize(16);
        course.setTypeface(null, android.graphics.Typeface.BOLD);
        course.setMaxLines(2);

        TextView time = new TextView(this);
        time.setText(reservation.time);
        time.setTextColor(getColor(R.color.gray_text));

        TextView room = new TextView(this);
        room.setText(reservation.room + " - " + reservation.yearLevel);
        room.setTextColor(getColor(R.color.gray_text));

        android.widget.Button check = new android.widget.Button(this);
        check.setText("Check");
        check.setTextColor(getColor(R.color.white));
        check.setBackgroundTintList(ColorStateList.valueOf(
                getColor(R.color.primary_teal)));
        check.setAllCaps(false);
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

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onDestroy() {
        if (database != null) database.close();
        super.onDestroy();
    }
}

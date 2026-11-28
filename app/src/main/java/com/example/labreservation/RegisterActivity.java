
package com.example.labreservation;

import android.content.Intent;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.Button;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class RegisterActivity extends AppCompatActivity {

    private ReservationDatabase database;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_register);

        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main), (v, insets) -> {

                    Insets bars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars());

                    v.setPadding(bars.left, bars.top,
                            bars.right, bars.bottom);

                    return insets;
                });

        EditText name = findViewById(R.id.etName);
        EditText userId = findViewById(R.id.etRegisterId);
        EditText password = findViewById(R.id.etRegisterPassword);
        EditText confirm = findViewById(R.id.etConfirmPassword);

        Button register = findViewById(R.id.btnCreateAccount);
        database = new ReservationDatabase(this);

        register.setOnClickListener(v -> {

            String fullName = name.getText().toString().trim();
            String id = userId.getText().toString().trim();
            String pass = password.getText().toString();
            String confirmPass = confirm.getText().toString();

            if (fullName.isEmpty()) {
                name.setError("Enter your name");

            } else if (id.isEmpty()) {
                userId.setError("Enter User ID");

            } else if (!PasswordPolicy.isLongEnough(pass)) {
                password.setError("Minimum " + PasswordPolicy.MINIMUM_LENGTH + " characters");

            } else if (!PasswordPolicy.matches(pass, confirmPass)) {
                confirm.setError("Passwords do not match");

            } else {
                android.widget.RadioButton lecturer =
                        findViewById(R.id.rbLecturer);
                String role = lecturer.isChecked() ? "Lecturer" : "Student";

                if (database.registerUser(id, fullName, pass, role)) {
                    Toast.makeText(this, "Account created successfully",
                            Toast.LENGTH_SHORT).show();
                    startActivity(new Intent(this, LoginActivity.class));
                    finish();
                } else {
                    userId.setError("This User ID is already registered");
                }
            }
        });

        findViewById(R.id.tvBackToLogin)
                .setOnClickListener(v -> {

                    startActivity(new Intent(
                            RegisterActivity.this,
                            LoginActivity.class));

                    finish();
                });
    }
}


package com.example.labreservation;

import android.os.Bundle;
import android.content.Intent;
import android.content.SharedPreferences;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import androidx.appcompat.app.AlertDialog;
import android.widget.Button;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class LoginActivity extends AppCompatActivity {

    private ReservationDatabase database;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_login);

        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main), (v, insets) -> {

                    Insets bars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars());

                    v.setPadding(
                            bars.left,
                            bars.top,
                            bars.right,
                            bars.bottom);

                    return insets;
                });

        EditText userId = findViewById(R.id.etUserId);
        EditText password = findViewById(R.id.etPassword);
        Button signIn = findViewById(R.id.btnSignIn);
        CheckBox rememberMe = findViewById(R.id.cbRememberMe);
        database = new ReservationDatabase(this);

        SharedPreferences preferences = getSharedPreferences("reservation_prefs", MODE_PRIVATE);
        String savedId = preferences.getString("remembered_user", "");
        rememberMe.setChecked(!savedId.isEmpty());
        userId.setText(savedId);

        signIn.setOnClickListener(v -> {

            String id = userId.getText().toString().trim();
            String pass = password.getText().toString();

            if (id.isEmpty()) {
                userId.setError("Enter User ID");

            } else if (pass.isEmpty()) {
                password.setError("Enter Password");

            } else {
                if (!database.validateLogin(id, pass)) {
                    password.setError("Invalid User ID or password");
                    return;
                }

                SharedPreferences.Editor editor = preferences.edit();
                if (rememberMe.isChecked()) {
                    editor.putString("remembered_user", id);
                } else {
                    editor.remove("remembered_user");
                }
                editor.apply();

                Intent intent = new Intent(this, DashboardActivity.class);
                intent.putExtra("USER_ID", id);
                intent.putExtra("FULL_NAME", database.getFullName(id));
                startActivity(intent);
                finish();
            }
        });

        findViewById(R.id.tvForgotPassword).setOnClickListener(v -> showChangePasswordDialog());
    }

    private void showChangePasswordDialog() {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_reset_password, null);
        EditText idView = dialogView.findViewById(R.id.etResetId);
        EditText currentPasswordView =
                dialogView.findViewById(R.id.etCurrentPassword);
        EditText newPasswordView = dialogView.findViewById(R.id.etResetPassword);
        EditText confirmPasswordView =
                dialogView.findViewById(R.id.etConfirmResetPassword);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Change Password")
                .setView(dialogView)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Change", null)
                .create();
        dialog.setOnShowListener(dialogInterface -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(view -> {
                    String id = idView.getText().toString().trim();
                    String currentPassword = currentPasswordView.getText().toString();
                    String newPassword = newPasswordView.getText().toString();
                    String confirmPassword = confirmPasswordView.getText().toString();
                    if (id.isEmpty()) {
                        idView.setError("Enter User ID");
                    } else if (currentPassword.isEmpty()) {
                        currentPasswordView.setError("Enter your current password");
                    } else if (!PasswordPolicy.isLongEnough(newPassword)) {
                        newPasswordView.setError(
                                "Minimum " + PasswordPolicy.MINIMUM_LENGTH + " characters");
                    } else if (!PasswordPolicy.matches(newPassword, confirmPassword)) {
                        confirmPasswordView.setError("Passwords do not match");
                    } else if (database.changePassword(id, currentPassword, newPassword)) {
                        Toast.makeText(this, "Password changed successfully",
                                Toast.LENGTH_SHORT).show();
                        dialog.dismiss();
                    } else {
                        currentPasswordView.setError(
                                "User ID or current password is incorrect");
                    }
                }));
        dialog.show();
    }
}

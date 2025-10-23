package com.example.myapplication6;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.content.SharedPreferences; // 导入 SharedPreferences
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ProgressBar;

import android.widget.Toast;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import com.google.firebase.database.ValueEventListener;

import android.text.Editable;
import android.text.TextWatcher;

public class login_activity extends AppCompatActivity {

    private EditText usernameEditText, passwordEditText;
    private Button loginButton;
    private ProgressBar loadingProgressBar;

    private DatabaseReference databaseReference;

    // Global User Object
    public static User currentUser;

    // SharedPreferences is used to store login status.
    private SharedPreferences sharedPreferences;
    private static final String PREF_NAME = "user_prefs";
    private static final String KEY_IS_LOGGED_IN = "is_logged_in";
    private static final String KEY_USERNAME = "username";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // Set to full screen and hide the system navigation bar
            getWindow().setDecorFitsSystemWindows(false);
            WindowInsetsController controller = getWindow().getInsetsController();
            if (controller != null) {
                // Hide navigation bar
                controller.hide(WindowInsets.Type.navigationBars());
                // Configure system bar behavior to enable navigation bar display via swipe gesture.
                controller.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        } else {
            // For API levels below 30, use the legacy immersion mode implementation.
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        }
        // Initialization SharedPreferences
        sharedPreferences = getSharedPreferences(PREF_NAME, MODE_PRIVATE);

        // Check login status
        checkLoginStatus();

        // Initialize View
        usernameEditText = findViewById(R.id.username);
        passwordEditText = findViewById(R.id.password);
        loginButton      = findViewById(R.id.login);
        loadingProgressBar = findViewById(R.id.loading);

        // Initialize Firebase database references
        databaseReference = FirebaseDatabase.getInstance().getReference("users");

        // Add text change monitor, enable login button
        TextWatcher afterTextChangedListener = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                // ignore
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                // ignore
            }

            @Override
            public void afterTextChanged(Editable s) {
                checkInputFields();
            }
        };

        usernameEditText.addTextChangedListener(afterTextChangedListener);
        passwordEditText.addTextChangedListener(afterTextChangedListener);

        // Login button click event
        loginButton.setOnClickListener(v -> {
            loadingProgressBar.setVisibility(View.VISIBLE);
            String username = usernameEditText.getText().toString().trim();
            String password = passwordEditText.getText().toString();

            // Call the login method
            login(username, password);
        });


        // Back button click event
        ImageButton btnBack = findViewById(R.id.btn_back);
        btnBack.setOnClickListener(v -> finish()); // 结束当前活动，返回上一界面
    }

    // New Method: Check User Login Status
    private void checkLoginStatus() {
        boolean isLoggedIn = sharedPreferences.getBoolean(KEY_IS_LOGGED_IN, false);
        if (isLoggedIn) {
            // User is logged in. Retrieve username.
            String username = sharedPreferences.getString(KEY_USERNAME, null);
            if (username != null) {
                // Retrieve user information from the database
                databaseReference = FirebaseDatabase.getInstance().getReference("users");
                databaseReference.child(username).addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        User user = snapshot.getValue(User.class);
                        if (user != null) {
                            currentUser = user;
                            // Jump to the main interface
                            Intent intent = new Intent(login_activity.this, Setting.class);
                            startActivity(intent);
                            finish();
                        } else {
                            // User data does not exist. Clearing login status.
                            clearLoginStatus();
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Toast.makeText(login_activity.this, "Database Fail! " + error.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
            } else {
                // Username is empty. Clear login status.
                clearLoginStatus();
            }
        }
        // If not logged in, do nothing and display the login screen.
    }

    private void clearLoginStatus() {
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.clear();
        editor.apply();
    }

    private void checkInputFields() {
        String username = usernameEditText.getText().toString().trim();
        String password = passwordEditText.getText().toString();

        // Verify that the username consists of 10 digits.
        boolean isUsernameValid = username.matches("\\d{10}");

        // Conditions for enabling the login button
        loginButton.setEnabled(!username.isEmpty() && !password.isEmpty() && isUsernameValid);

        if (!isUsernameValid && !username.isEmpty()) {
            usernameEditText.setError(getString(R.string.invalid_phone_number));
        } else {
            usernameEditText.setError(null); // Clear error messages
        }
    }

    private void login(String username, String password) {
        // Verify again that the username consists of 10 digits.
        if (!username.matches("\\d{10}")) {
            loadingProgressBar.setVisibility(View.GONE);
            Toast.makeText(login_activity.this, R.string.invalid_phone_number, Toast.LENGTH_SHORT).show();
            return;
        }

        // Check if the username exists
        databaseReference.child(username).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                loadingProgressBar.setVisibility(View.GONE);
                if (snapshot.exists()) {
                    // Username exists. Verify password.
                    User user = snapshot.getValue(User.class);
                    if (user != null && user.password.equals(password)) {
                        // Password is correct. Login successful.
                        Toast.makeText(login_activity.this, R.string.welcome, Toast.LENGTH_SHORT).show();
                        // Save current user information
                        currentUser = user;
                        // Stay logged in
                        saveLoginStatus(username);
                        // Jump to the main interface
                        Intent intent = new Intent(login_activity.this, Setting.class);
                        startActivity(intent);
                        finish();
                    } else {
                        // Incorrect password
                        Toast.makeText(login_activity.this, R.string.wrong_password, Toast.LENGTH_SHORT).show();
                    }
                } else {
                    // Username does not exist. Automatic registration.
                    User newUser = new User(username, password);
                    databaseReference.child(username).setValue(newUser)
                            .addOnSuccessListener(aVoid -> {
                                Toast.makeText(login_activity.this, R.string.welcome, Toast.LENGTH_SHORT).show();
                                // Save current user information
                                currentUser = newUser;
                                // Stay logged in
                                saveLoginStatus(username);
                                // Jump to the main interface
                                Intent intent = new Intent(login_activity.this, Setting.class);
                                startActivity(intent);
                                finish();
                            })
                            .addOnFailureListener(e -> {
                                Toast.makeText(login_activity.this, getString(R.string.login_failed) + e.getMessage(), Toast.LENGTH_SHORT).show();
                            });
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                loadingProgressBar.setVisibility(View.GONE);
                Toast.makeText(login_activity.this, "Database Fail! " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    // New Method: Save Login Status
    private void saveLoginStatus(String username) {
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putBoolean(KEY_IS_LOGGED_IN, true);
        editor.putString(KEY_USERNAME, username);
        editor.apply();
    }
}
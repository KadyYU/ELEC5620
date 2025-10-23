package com.example.myapplication6;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.database.FirebaseDatabase;
import com.google.android.material.bottomnavigation.BottomNavigationView;
public class Setting extends AppCompatActivity {
    BottomNavigationView bottomNavigationView;
    // Log Tags
    private static final String TAG = "ProfileNotLog";
    private TextView text_private;
    // UI elements
    private TextView text_profile;
    private ImageView mB_profile;
    private ImageView contact_button;
    private TextView text_login;
    private TextView btnLoginLogout;
    private TextView text_username;

    // SharedPreferences is used to store login status.
    private SharedPreferences sharedPreferences;
    private static final String PREF_NAME = "user_prefs";
    private static final String KEY_IS_LOGGED_IN = "is_logged_in";
    private static final String KEY_USERNAME = "username";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_setting);

        // Set to full screen and hide the system navigation bar
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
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

        // Handling Window Inner Margins
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });


        text_private = findViewById(R.id.privacy);
        text_private .setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent intent = new Intent(Setting.this, Privacy.class);
                startActivity(intent);
            }
        });

        text_profile = findViewById(R.id.edit_profile);
        text_profile .setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent intent = new Intent(Setting.this, Profile.class);
                startActivity(intent);
            }
        });

        bottomNavigationView = findViewById(R.id.bottom_navigation);
        bottomNavigationView.setOnItemSelectedListener(item -> {
            if (item.getItemId() == R.id.home) {
                Intent homeIntent = new Intent(Setting.this, Home.class);
                startActivity(homeIntent);
            } else if (item.getItemId() == R.id.Setting) {
                Intent settingIntent = new Intent(Setting.this, Contacts.class);
                startActivity(settingIntent);
            } else if (item.getItemId() == R.id.Contacts) {
                Intent contactsIntent = new Intent(Setting.this,  Contacts.class);
                startActivity(contactsIntent);
            }
            return true;
        });
        //Initialise the return button

        // Initialise  SharedPreferences
        sharedPreferences = getSharedPreferences(PREF_NAME, MODE_PRIVATE);
        // Initialize Login/Logout Button
        btnLoginLogout = findViewById(R.id.logout);

        // Update button based on login status
        updateButton();

        // Set button click event
        btnLoginLogout.setOnClickListener(v -> {
            if (isLoggedIn()) {
                // You are logged in. Performing logout operation.
                logout();
            } else {
                // Not logged in. Redirecting to login page.
                Intent intent = new Intent(Setting.this, login_activity.class);
                startActivity(intent);
            }
        });


        // If logged in but currentUser is null, attempt to initialize currentUser.
        if (isLoggedIn() && login_activity.currentUser == null) {
            String username = sharedPreferences.getString(KEY_USERNAME, null);
            if (username != null) {
                retrieveCurrentUser(username);
            }
        }
    }

    // Check if you are logged in
    private boolean isLoggedIn() {
        return sharedPreferences.getBoolean(KEY_IS_LOGGED_IN, false);
    }

    // Display text for the update button
    private void updateButton() {
        text_login = findViewById(R.id.logout);
        //text_username = findViewById(R.id.not_logged_in);
        if (isLoggedIn()) {
            if (login_activity.currentUser != null) {
                String username = login_activity.currentUser.username;
                text_login.setText(R.string.logout);
                //text_username.setText(username);
            } else {
                // 尝试从 SharedPreferences 中获取用户名
                String username = sharedPreferences.getString(KEY_USERNAME, "User");
                text_login.setText(R.string.logout);
                // text_username.setText(username);
                // You can also reinitialize currentUser here.
                retrieveCurrentUser(username);
            }
        } else {
            text_login.setText(R.string.login);
            //text_username.setText(R.string.not_logged_in);
        }
    }

    // Logout operation
    private void logout() {
        // Clear Login Status
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.clear();
        editor.apply();

        // Clear current user information
        login_activity.currentUser = null;

        // Update button displayed
        updateButton();

        // Optional display of prompt messages
        // Toast.makeText(ProfileNotLog.this, "Logged out ‘You have logged out’.", Toast.LENGTH_SHORT).show();
    }

    // Retrieve currentUser from the database
    private void retrieveCurrentUser(String username) {
        DatabaseReference usersRef = FirebaseDatabase.getInstance().getReference("users");
        usersRef.child(username).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                User user = snapshot.getValue(User.class);
                if (user != null) {
                    login_activity.currentUser = user;
                    // Update Username Display

                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(Setting.this, getString(R.string.database_error) + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        Log.d(TAG, "onStart: ");
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateButton();
        Log.d(TAG, "onResume: ");
    }

    @Override
    protected void onPause() {
        super.onPause();
        Log.d(TAG, "onPause: ");
    }

    @Override
    protected void onStop() {
        super.onStop();
        Log.d(TAG, "onStop: ");
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        Log.d(TAG, "onDestroy: ");
    }
}
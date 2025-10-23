package com.example.myapplication6;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;
import android.widget.TextView;
import android.app.AlertDialog;
import android.widget.Button;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.database.FirebaseDatabase;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import com.google.android.material.bottomnavigation.BottomNavigationView;
public class Contacts extends AppCompatActivity {

    private EditText etAssociatePhone;
    private ImageView btnAssociate;
    private RecyclerView rvGroupMembers;
    private GroupMemberAdapter adapter;
    private List<User> groupMembers;
    String Tag = "my_tag";
    private DatabaseReference usersRef;
    BottomNavigationView bottomNavigationView;

    // Used to store the current user's phone number
    private String currentUserPhone = null;

    // Newly added views
    private TextView tvReminder;
    private Button btnGoToLogin;

    // SharedPreferences is used to store login status.
    private SharedPreferences sharedPreferences;
    private static final String PREF_NAME = "user_prefs";
    private static final String KEY_IS_LOGGED_IN = "is_logged_in";
    private static final String KEY_USERNAME = "username";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_contacts);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // Set to full screen and hide the system navigation bar
            getWindow().setDecorFitsSystemWindows(false);
            WindowInsetsController controller = getWindow().getInsetsController();
            if (controller != null) {
                // Hide navigation bar
                controller.hide(WindowInsets.Type.navigationBars());
                // Configure system bar behaviour to enable navigation bar display via swipe gesture.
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
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        //Initialise View
        etAssociatePhone = findViewById(R.id.contact_name_blank);
        btnAssociate = findViewById(R.id.contact_add_button);
        rvGroupMembers = findViewById(R.id.rv_group_members);

        // Newly added views
        tvReminder = findViewById(R.id.tv_reminder);
        btnGoToLogin = findViewById(R.id.btn_go_to_login);

        // Initialize database references
        usersRef = FirebaseDatabase.getInstance().getReference("users");

        // Initialize SharedPreferences
        sharedPreferences = getSharedPreferences(PREF_NAME, MODE_PRIVATE);

        if (isLoggedIn()) {
            if (login_activity.currentUser == null) {
                String username = sharedPreferences.getString(KEY_USERNAME, null);
                if (username != null) {
                    retrieveCurrentUser(username);
                } else {
                    // Username does not exist. Display login prompt.
                    showLoginReminder();
                }
            } else {
                // Initialization Interface
                initializeUI();
            }
        } else {
            // User is not logged in. Display a prompt.
            Intent settingIntent = new Intent(Contacts.this, login_activity.class);
            startActivity(settingIntent);
        }

        bottomNavigationView = findViewById(R.id.bottom_navigation);
        bottomNavigationView.setOnItemSelectedListener(item -> {
            if (item.getItemId() == R.id.home) {
                Intent homeIntent = new Intent(Contacts.this, Home.class);
                startActivity(homeIntent);
            } else if (item.getItemId() == R.id.Setting) {
                Intent settingIntent = new Intent(Contacts.this, Setting.class);
                startActivity(settingIntent);
            } else if (item.getItemId() == R.id.Contacts) {
                Intent contactsIntent = new Intent(Contacts.this,  Contacts.class);
                startActivity(contactsIntent);
            }
            return true;
        });

    }

    //Initialisation Interface
    private void initializeUI() {
        // The user is logged in, and the contact list is displayed normally.
        etAssociatePhone.setVisibility(View.VISIBLE);
        btnAssociate.setVisibility(View.VISIBLE);
        rvGroupMembers.setVisibility(View.VISIBLE);

        tvReminder.setVisibility(View.GONE);
        btnGoToLogin.setVisibility(View.GONE);

        currentUserPhone = login_activity.currentUser.username;

        // Initialize list
        groupMembers = new ArrayList<>();
        adapter = new GroupMemberAdapter(groupMembers, this::onEditClicked, this::onDeleteClicked);
        rvGroupMembers.setLayoutManager(new LinearLayoutManager(this));
        rvGroupMembers.setAdapter(adapter);

        // Set up the click event for the Add Associated User button
        btnAssociate.setOnClickListener(v -> {
            String associatePhone = etAssociatePhone.getText().toString().trim();
            if (associatePhone.isEmpty()) {
                Toast.makeText(Contacts.this, R.string.please_enter_phone_number, Toast.LENGTH_SHORT).show();
            } else if (!associatePhone.matches("\\d{10}")) {
                Toast.makeText(Contacts.this, R.string.invalid_phone_number, Toast.LENGTH_SHORT).show();
            } else if (associatePhone.equals(currentUserPhone)) {
                Toast.makeText(Contacts.this, R.string.cannot_associate_self, Toast.LENGTH_SHORT).show();
            } else {
                // Enter Notes
                showAddRemarkDialog(associatePhone);
            }
        });

        // Display associated user information
        displayGroupMembers();
    }

    // Check if you are logged in
    private boolean isLoggedIn() {
        return sharedPreferences.getBoolean(KEY_IS_LOGGED_IN, false);
    }

    // Retrieve currentUser from the database
    private void retrieveCurrentUser(String username) {
        usersRef.child(username).addListenerForSingleValueEvent(new ValueEventListener() {
            // ... Original code
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                User user = snapshot.getValue(User.class);
                if (user != null) {
                    login_activity.currentUser = user;
                    // Initialize Interface
                    initializeUI();
                } else {
                    // User does not exist; may have been deleted. Clearing login status.
                    logout();
                    showLoginReminder();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(Contacts.this, getString(R.string.database_error) + error.getMessage(), Toast.LENGTH_SHORT).show();
                showLoginReminder();
            }
        });
    }

    // Display login reminder
    private void showLoginReminder() {
        // User is not logged in. Display a prompt message and a redirect button.
        etAssociatePhone.setVisibility(View.GONE);
        btnAssociate.setVisibility(View.GONE);
        rvGroupMembers.setVisibility(View.GONE);

        tvReminder.setVisibility(View.VISIBLE);
        btnGoToLogin.setVisibility(View.VISIBLE);

        btnGoToLogin.setOnClickListener(v -> {
            // Jump to the Profile page (assuming your Profile activity is ProfileNotLog)
            Intent intent = new Intent(Contacts.this, login_activity.class);
            startActivity(intent);
        });
    }

    // Logout operation
    private void logout() {
        // Clear Login Status
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.clear();
        editor.apply();

        // Clear current user information
        login_activity.currentUser = null;
    }

    // Add Note Dialog Box
    private void showAddRemarkDialog(String associatePhone) {
        final EditText input = new EditText(this);
        input.setHint(R.string.enter_remark);
        new AlertDialog.Builder(this)
                .setTitle(R.string.add_remark)
                .setView(input)
                .setPositiveButton(R.string.confirm, (dialog, which) -> {
                    String remark = input.getText().toString().trim();
                    associateUser(associatePhone, remark);
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    // Methods for Associating Users
    private void associateUser(String associatePhone, String remark) {
        // Since the user has been confirmed to be logged in, currentUserPhone is not null.
        // Check whether the associated user exists
        usersRef.child(associatePhone).addListenerForSingleValueEvent(new ValueEventListener() {
            // ... original code
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    // The associated user exists. Begin association.

                    // Update the groups node for the current user
                    usersRef.child(currentUserPhone).child("groups").child(associatePhone).setValue(remark);

                    // Update the groups node for associated users (remarks may be left blank)
                    usersRef.child(associatePhone).child("groups").child(currentUserPhone).setValue("");

                    // Update the local currentUser object
                    login_activity.currentUser.addGroupMember(associatePhone, remark);

                    Toast.makeText(Contacts.this, R.string.association_successful, Toast.LENGTH_SHORT).show();

                    // Clear the input field
                    etAssociatePhone.setText("");

                    // Refresh to display associated user information
                    refreshCurrentUserData();

                } else {
                    // The associated user does not exist.
                    Toast.makeText(Contacts.this, R.string.user_not_exist, Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(Contacts.this, getString(R.string.database_error) + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    // Display associated user information
    private void displayGroupMembers() {
        if (login_activity.currentUser == null) {
            Toast.makeText(Contacts.this, R.string.please_login_first, Toast.LENGTH_SHORT).show();
            return;
        }

        Map<String, String> groups = login_activity.currentUser.getGroups();
        if (groups == null || groups.isEmpty()) {
            groupMembers.clear();
            adapter.notifyDataSetChanged();
            Toast.makeText(Contacts.this, R.string.no_associated_users, Toast.LENGTH_SHORT).show();
            return;
        }

        groupMembers.clear();

        // Counter, used to determine when all data has finished loading
        final int[] counter = {groups.size()};

        for (String phoneNumber : groups.keySet()) {
            // Retrieve information for each associated user
            usersRef.child(phoneNumber).addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    User user = snapshot.getValue(User.class);
                    if (user != null) {
                        // Add a note to the user object
                        String remark = groups.get(phoneNumber);
                        user.addGroupMember(phoneNumber, remark);
                        groupMembers.add(user);
                    }
                    counter[0]--;
                    if (counter[0] == 0) {
                        // All data loaded. Updating the adapter.
                        adapter.notifyDataSetChanged();
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {
                    counter[0]--;
                    if (counter[0] == 0) {
                        adapter.notifyDataSetChanged();
                    }
                }
            });
        }
    }

    // Refresh the current user's data
    private void refreshCurrentUserData() {
        usersRef.child(currentUserPhone).addListenerForSingleValueEvent(new ValueEventListener() {
            // ... Original code
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                User updatedUser = snapshot.getValue(User.class);
                if (updatedUser != null) {
                    login_activity.currentUser = updatedUser;
                    displayGroupMembers();
                } else {
                    // If user data is empty, clear the list and update the adapter.
                    groupMembers.clear();
                    adapter.notifyDataSetChanged();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(Contacts.this, getString(R.string.database_error) + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    // Edit button click event
    private void onEditClicked(User user) {
        final EditText input = new EditText(this);
        input.setText(user.getGroups().get(user.username));
        new AlertDialog.Builder(this)
                .setTitle(R.string.edit_remark)
                .setView(input)
                .setPositiveButton(R.string.confirm, (dialog, which) -> {
                    String newRemark = input.getText().toString().trim();
                    updateRemark(user.username, newRemark);
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    // Update Notes
    private void updateRemark(String phoneNumber, String newRemark) {
        usersRef.child(currentUserPhone).child("groups").child(phoneNumber).setValue(newRemark);
        login_activity.currentUser.updateRemark(phoneNumber, newRemark);
        // Call the refresh method
        refreshCurrentUserData();
    }

    // Delete Button Click Event
    private void onDeleteClicked(User user) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.confirm_delete)
                .setMessage(R.string.delete_confirmation)
                .setPositiveButton(R.string.confirm, (dialog, which) -> {
                    deleteGroupMember(user.username);
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    // Delete associated users
    private void deleteGroupMember(String phoneNumber) {
        // Delete the associated users under the current user's groups node.
        usersRef.child(currentUserPhone).child("groups").child(phoneNumber).removeValue();
        login_activity.currentUser.removeGroupMember(phoneNumber);
        // Simultaneously remove the current user from the other party's groups node.
        usersRef.child(phoneNumber).child("groups").child(currentUserPhone).removeValue();
        // Call the refresh method
        refreshCurrentUserData();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Refresh to display associated user information
        if (isLoggedIn() && login_activity.currentUser != null) {
            refreshCurrentUserData();
        }
        Log.d(Tag, "onResume: ");
    }

    @Override
    protected void onStart() {
        super.onStart();
        Log.d(Tag, "onStart: ");
    }

    @Override
    protected void onPause() {
        super.onPause();
        Log.d(Tag, "onPause: ");
    }

    @Override
    protected void onStop() {
        super.onStop();
        Log.d(Tag, "onStop: ");
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        Log.d(Tag, "onDestroy: ");
    }
}
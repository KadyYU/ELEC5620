package com.example.myapplication6;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;

import android.os.Build;

import android.view.WindowInsets;
import android.view.WindowInsetsController;

import androidx.core.graphics.Insets;
import androidx.core.view.WindowInsetsCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.google.android.material.bottomnavigation.BottomNavigationView;

public class Home extends AppCompatActivity {
    private static final String PREFS_NAME = "AccessibilityPrefs";
    private static final String HIGH_CONTRAST_KEY = "high_contrast_mode";  // The key-value pair is used to store the high-contrast mode status.
    private static final String BACKGROUND_COLOR_KEY = "background_color"; // The key-value pair is used to store the background colour.
    private static final String COLORBLIND_MODE_KEY = "colorblind_mode";  // The key value is used to store the colour blindness mode.
    private String[] colorblindModes = {"None", "Red-Green Blind", "Blue-Yellow Blind", "Full Color Blind"}; // Color Blindness Mode List
    BottomNavigationView bottomNavigationView;
    //Monitoring the CSR lifecycle
    String Tag = "my_tag";
    //Jump to the help page CSR addition
    private ImageView mB_help;
    //Redirect to the notification page Add CSR
    private ImageView mB_notification;
    //Jump to tips page Add CSR
    private ImageView mB_maps;
    //Jump to profile page CSR Plus
    private ImageView mB_profile;
    //emergency call sxl加 plus
    private ImageView mB_search;
    private ImageView emergency_call;
    private ImageView mB_accessibility;
    private ImageView mB_tips;
    private DrawerLayout drawerLayout;  // DrawerLayout reference
    private ImageView folderIcon;       // Folder Icon Reference
    private ImageView contact_button;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);



        // Check high-contrast mode status and apply bold and enlarged font effects
        SharedPreferences preferences = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        boolean isHighContrastEnabled = preferences.getBoolean(HIGH_CONTRAST_KEY, false);
        boolean isBackgroundBlack = preferences.getBoolean(BACKGROUND_COLOR_KEY, false); // Check the background color status
        int colorblindMode = preferences.getInt(COLORBLIND_MODE_KEY, 0); // Retrieve stored color blindness modes

        applyHighContrastMode(isHighContrastEnabled, isBackgroundBlack);
        applyColorblindMode(colorblindMode);  // Enable Color Blind Mode

        // Full-Screen Settings
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            getWindow().setDecorFitsSystemWindows(false);
            WindowInsetsController controller = getWindow().getInsetsController();
            if (controller != null) {
                controller.hide(WindowInsets.Type.navigationBars());
                controller.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        } else {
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

        Log.d(Tag, "onCreate: ");

        // Redirect Logic
        mB_help = findViewById(R.id.Emergency_Contact);
        mB_help.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent intent = new Intent(Home.this, Contacts.class);
                startActivity(intent);
            }
        });



        mB_notification = findViewById(R.id.Alert_Notification);
        mB_notification.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent intent = new Intent(Home.this, AlertNotification.class);
                startActivity(intent);
            }
        });

        mB_maps = findViewById(R.id.Flood_Sensor_Map);
        mB_maps.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent intent = new Intent(Home.this, Map.class);
                startActivity(intent);
            }
        });





        mB_tips = findViewById(R.id.Survival_Tips);
        mB_tips.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent intent = new Intent(Home.this, SurvivalTips.class);
                startActivity(intent);
            }
        });



        mB_accessibility = findViewById(R.id.imageView17);
        mB_accessibility.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent intent = new Intent(Home.this, Accessibility.class);
                startActivity(intent);
            }
        });
        bottomNavigationView = findViewById(R.id.bottom_navigation);
        bottomNavigationView.setOnItemSelectedListener(item -> {
            if (item.getItemId() == R.id.home) {
                Intent homeIntent = new Intent(Home.this, Home.class);
                startActivity(homeIntent);
            } else if (item.getItemId() == R.id.Setting) {
                Intent settingIntent = new Intent(Home.this, Setting.class);
                startActivity(settingIntent);
            } else if (item.getItemId() == R.id.Contacts) {
                Intent contactsIntent = new Intent(Home.this,  Contacts.class);
                startActivity(contactsIntent);
            }
            return true;
        });



        // Redirect to the mobile dialing page and automatically enter the 000 emergency number.
        emergency_call = findViewById(R.id.Blue_Background);
        emergency_call.setOnClickListener(new View.OnClickListener() {
            public void onClick(View view) {
                String phone_num = "000";
                Intent intent = new Intent();
                intent.setAction(Intent.ACTION_DIAL);
                Uri uri = Uri.parse("tel:" + phone_num);
                intent.setData(uri);
                startActivity(intent);
            }
        });
    }

    // Apply high-contrast mode and background color
    private void applyHighContrastMode(boolean enable, boolean isBlackBackground) {
        View rootView = findViewById(R.id.main);

        if (isBlackBackground) {
            rootView.setBackgroundColor(Color.BLACK);  // Set the background to black
        } else {
            rootView.setBackgroundColor(Color.WHITE);  // Set the background to white
        }


    }

    // Enable Color Blind Mode
    private void applyColorblindMode(int mode) {
        View rootView = findViewById(R.id.main);

        switch (mode) {
            case 0: // Color Blindness Mode
                resetColorsToDefault(rootView);
                break;
            case 1: // Red-Green Color Blind Mode
                setColorsForRedGreenBlind(rootView);
                break;
            case 2: //  Blue-Yellow Color Blind Mode
                setColorsForBlueYellowBlind(rootView);
                break;
            case 3: // Full Color Blind Mode
                setColorsForFullColorBlind(rootView);
                break;
        }
    }

    // Color Settings for Red-Green Color Blindness Mode
    private void setColorsForRedGreenBlind(View view) {
        if (view instanceof TextView) {
            TextView textView = (TextView) view;
            textView.setTextColor(Color.BLUE); // Replace red and green with blue and other high-contrast colors.

        }

        if (view instanceof ViewGroup) {
            ViewGroup viewGroup = (ViewGroup) view;
            for (int i = 0; i < viewGroup.getChildCount(); i++) {
                View child = viewGroup.getChildAt(i);
                setColorsForRedGreenBlind(child);
            }
        }
    }

    // Blue-Yellow Color Blind Mode Settings
    private void setColorsForBlueYellowBlind(View view) {
        if (view instanceof TextView) {
            TextView textView = (TextView) view;
            textView.setTextColor(Color.RED); // Replace blue and yellow with red and other high-contrast colors.
        }

        if (view instanceof ViewGroup) {
            ViewGroup viewGroup = (ViewGroup) view;
            for (int i = 0; i < viewGroup.getChildCount(); i++) {
                View child = viewGroup.getChildAt(i);
                setColorsForBlueYellowBlind(child);
            }
        }
    }

    // Color Settings for Full Color Blind Mode
    private void setColorsForFullColorBlind(View view) {
        if (view instanceof TextView) {
            TextView textView = (TextView) view;
            textView.setTextColor(Color.BLACK); // Use black and white contrasting colors
        }

        if (view instanceof ViewGroup) {
            ViewGroup viewGroup = (ViewGroup) view;
            for (int i = 0; i < viewGroup.getChildCount(); i++) {
                View child = viewGroup.getChildAt(i);
                setColorsForFullColorBlind(child);
            }
        }
    }

    // Restore default colours
    private void resetColorsToDefault(View view) {
        if (view instanceof TextView) {
            TextView textView = (TextView) view;
            textView.setTextColor(Color.BLACK); // Restore default colors
        }

        if (view instanceof ViewGroup) {
            ViewGroup viewGroup = (ViewGroup) view;
            for (int i = 0; i < viewGroup.getChildCount(); i++) {
                View child = viewGroup.getChildAt(i);
                resetColorsToDefault(child);
            }
        }
    }

    // Iterate through all views and apply font styles
    private void traverseViewsAndApplyStyle(View view, boolean enable) {
        if (view instanceof TextView) {
            TextView textView = (TextView) view;
            if (enable) {
                textView.setTypeface(null, Typeface.BOLD);
                textView.setTextSize(24);  // Font size: 24sp
            } else {
                textView.setTypeface(null, Typeface.NORMAL);
                textView.setTextSize(18);  // Restore default size
            }
        }

        if (view instanceof ViewGroup) {
            ViewGroup viewGroup = (ViewGroup) view;
            for (int i = 0; i < viewGroup.getChildCount(); i++) {
                View child = viewGroup.getChildAt(i);
                traverseViewsAndApplyStyle(child, enable);
            }
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        Log.d(Tag, "onStart: ");
    }

    @Override
    protected void onResume() {
        super.onResume();
        Log.d(Tag, "onResume: ");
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

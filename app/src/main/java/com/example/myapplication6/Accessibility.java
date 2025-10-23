package com.example.myapplication6;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.bottomnavigation.BottomNavigationView;

public class Accessibility extends AppCompatActivity {
    private static final String PREFS_NAME = "AccessibilityPrefs";
    private static final String HIGH_CONTRAST_KEY = "high_contrast_mode";  // The key-value pair is used to store the high-contrast mode state.
    private static final String BACKGROUND_COLOR_KEY = "background_color"; // The key-value pair is used to store the background color state.
    private static final String COLORBLIND_MODE_KEY = "colorblind_mode"; // The key value is used to store the color blindness mode.
    private ImageView mB_home;
    private boolean isHighContrastModeEnabled = false;  // Track whether high contrast mode is enabled
    private boolean isBackgroundBlack = false;  // Used to track whether the background color is black
    private Spinner colorblindModeSpinner;
    private String[] colorblindModes = {"None", "Red-Green Blind", "Blue-Yellow Blind", "Full Color Blind"};
    BottomNavigationView bottomNavigationView;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_accessibility);
        EdgeToEdge.enable(this);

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

        View mainView = findViewById(R.id.main);
        if (mainView != null) {
            ViewCompat.setOnApplyWindowInsetsListener(mainView, (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
                return insets;
            });
        } else {

        }

        bottomNavigationView = findViewById(R.id.bottom_navigation);
        bottomNavigationView.setOnItemSelectedListener(item -> {
            if (item.getItemId() == R.id.home) {
                Intent homeIntent = new Intent(Accessibility.this, Home.class);
                startActivity(homeIntent);
            } else if (item.getItemId() == R.id.Setting) {
                Intent settingIntent = new Intent(Accessibility.this, Setting.class);
                startActivity(settingIntent);
            } else if (item.getItemId() == R.id.Contacts) {
                Intent contactsIntent = new Intent(Accessibility.this,  Contacts.class);
                startActivity(contactsIntent);
            }
            return true;
        });


        SharedPreferences preferences = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        isHighContrastModeEnabled = preferences.getBoolean(HIGH_CONTRAST_KEY, false);
        isBackgroundBlack = preferences.getBoolean(BACKGROUND_COLOR_KEY, false);
        int savedColorblindMode = preferences.getInt(COLORBLIND_MODE_KEY, 0); // Retrieve stored color blindness modes

        // Set High Contrast Switch
        Switch highContrastSwitch = findViewById(R.id.high_contrast_mode_switch1);
        highContrastSwitch.setChecked(isHighContrastModeEnabled);  // Set the switch according to the status
        highContrastSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            isHighContrastModeEnabled = isChecked;
            SharedPreferences.Editor editor = preferences.edit();
            editor.putBoolean(HIGH_CONTRAST_KEY, isChecked);
            editor.apply();
            // Enable or disable high contrast mode
            applyHighContrastMode(isChecked);
        });

        // Set Background Color Switch
        Switch colorFilteringSwitch = findViewById(R.id.color_filtering_switch2);
        colorFilteringSwitch.setChecked(isBackgroundBlack); // Based on the stored background color state settings
        colorFilteringSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            isBackgroundBlack = isChecked;
            SharedPreferences.Editor editor = preferences.edit();
            editor.putBoolean(BACKGROUND_COLOR_KEY, isChecked);
            editor.apply();
            // Enable or disable black background
            applyBackgroundColor(isChecked);
        });

        // Set Color Blind Mode Checkbox
        colorblindModeSpinner = findViewById(R.id.colorblind_mode_spinner);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, colorblindModes);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        colorblindModeSpinner.setAdapter(adapter);

        // Restore previous selection
        colorblindModeSpinner.setSelection(savedColorblindMode);

        colorblindModeSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                // Store the color blindness mode selected by the user
                SharedPreferences.Editor editor = preferences.edit();
                editor.putInt(COLORBLIND_MODE_KEY, position);
                editor.apply();
                applyColorblindMode(position);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // Do nothing
            }
        });

        mB_home = findViewById(R.id.back_button);
        mB_home.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent intent = new Intent(Accessibility.this, Home.class);
                startActivity(intent);
            }
        });


        // Apply high contrast mode, background color, and color blind mode based on the stored state.
        //applyHighContrastMode(isHighContrastModeEnabled);
        //applyBackgroundColor(isBackgroundBlack);
        //applyColorblindMode(savedColorblindMode);  // 应用色盲模式
    }

    // Enable or disable high contrast mode
    private void applyHighContrastMode(boolean enable) {
        View rootView = findViewById(R.id.main);
        traverseViewsAndApplyStyle(rootView, enable);
    }

    // Iterate through all TextViews and set the font style
    private void traverseViewsAndApplyStyle(View view, boolean enable) {
        if (view instanceof TextView) {
            TextView textView = (TextView) view;
            if (enable) {
                textView.setTypeface(null, Typeface.BOLD);
                textView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24); // 设置字体大小为 24sp
            } else {
                textView.setTypeface(null, Typeface.NORMAL);
                textView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18); // 恢复默认大小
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

    // Enable or disable black background
    private void applyBackgroundColor(boolean isBlack) {
        View rootView = findViewById(R.id.main);
        if (isBlack) {
            rootView.setBackgroundColor(Color.BLACK);  // Set the background to black
        } else {
            rootView.setBackgroundColor(Color.WHITE);  // Set background to white (default)
        }
    }

    // Adjust application colors based on the selected color blindness mode
    private void applyColorblindMode(int mode) {
        View rootView = findViewById(R.id.main);

        switch (mode) {
            case 0: // None (No colorblind mode)
                resetColorsToDefault(rootView);
                break;
            case 1: // Red-Green Blind
                setColorsForRedGreenBlind(rootView);
                break;
            case 2: // Blue-Yellow Blind
                setColorsForBlueYellowBlind(rootView);
                break;
            case 3: // Full Color Blind
                setColorsForFullColorBlind(rootView);
                break;
        }
    }

    // Adjust colors for red-green color blindness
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

    // Adjusted colors for blue-yellow color blindness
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

    // Adjust colors for total color blindness
    private void setColorsForFullColorBlind(View view) {
        if (view instanceof TextView) {
            TextView textView = (TextView) view;
            textView.setTextColor(Color.GRAY); // Use grey color
        }

        if (view instanceof ViewGroup) {
            ViewGroup viewGroup = (ViewGroup) view;
            for (int i = 0; i < viewGroup.getChildCount(); i++) {
                View child = viewGroup.getChildAt(i);
                setColorsForFullColorBlind(child);
            }
        }
    }

    // Restore default colors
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
}

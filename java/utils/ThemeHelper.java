package com.example.studently.utils;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;

import com.example.studently.R;

public class ThemeHelper {
    private static final String PREFS_NAME = "theme_prefs";
    private static final String KEY_THEME = "selected_theme";

    public static final String THEME_BLUE = "blue";
    public static final String THEME_GREEN = "green";
    public static final String THEME_YELLOW = "yellow";
    public static final String THEME_ORANGE = "orange";
    public static final String THEME_RED = "red";

    public static void setTheme(Context context, String theme) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putString(KEY_THEME, theme).apply();
    }

    public static String getTheme(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getString(KEY_THEME, THEME_BLUE);
    }

    public static void applyTheme(Activity activity) {
        String theme = getTheme(activity);
        switch (theme) {
            case THEME_GREEN:
                activity.setTheme(R.style.Theme_Studently_Green);
                break;
            case THEME_YELLOW:
                activity.setTheme(R.style.Theme_Studently_Yellow);
                break;
            case THEME_ORANGE:
                activity.setTheme(R.style.Theme_Studently_Orange);
                break;
            case THEME_RED:
                activity.setTheme(R.style.Theme_Studently_Red);
                break;
            case THEME_BLUE:
            default:
                activity.setTheme(R.style.Theme_Studently);
                break;
        }
    }
}

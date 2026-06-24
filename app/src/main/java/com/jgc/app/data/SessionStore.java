package com.jgc.app.data;

import android.content.Context;
import android.content.SharedPreferences;

public class SessionStore {
    private static final String PREFS_NAME = "diary_ledger_login";
    private static final String KEY_REMEMBER = "remember_login";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_USERNAME = "username";
    private static final String KEY_AUTH_HASH = "auth_hash";
    private final SharedPreferences preferences;

    public SessionStore(Context context) {
        preferences = context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public boolean isRememberLogin() {
        return preferences.getBoolean(KEY_REMEMBER, false);
    }

    public int getUserId() {
        return preferences.getInt(KEY_USER_ID, -1);
    }

    public String getUsername() {
        return preferences.getString(KEY_USERNAME, "");
    }

    public String getAuthHash() {
        return preferences.getString(KEY_AUTH_HASH, "");
    }

    public void saveLogin(int userId, String username, String passwordHash, boolean rememberLogin) {
        SharedPreferences.Editor editor = preferences.edit();
        editor.putString(KEY_USERNAME, username);
        editor.putBoolean(KEY_REMEMBER, rememberLogin);
        if (rememberLogin) {
            editor.putInt(KEY_USER_ID, userId);
            editor.putString(KEY_AUTH_HASH, passwordHash);
        } else {
            editor.remove(KEY_USER_ID);
            editor.remove(KEY_AUTH_HASH);
        }
        editor.apply();
    }

    public void clearAutoLogin() {
        preferences.edit()
                .putBoolean(KEY_REMEMBER, false)
                .remove(KEY_USER_ID)
                .remove(KEY_AUTH_HASH)
                .apply();
    }
}


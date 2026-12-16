package com.extend.smart_inventory_cold_chain.repository;

import android.content.Context;
import android.content.SharedPreferences;
import com.extend.smart_inventory_cold_chain.database.DemoAccounts;
import com.extend.smart_inventory_cold_chain.model.User;

/**
 * Local demo authentication and session repository.
 */
public class AuthRepository {
    private static final String PREF_NAME = "session";
    private static final String KEY_UID = "uid";

    private final SharedPreferences prefs;

    public AuthRepository(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public User login(String email, String password) {
        User user = DemoAccounts.authenticate(email, password);
        if (user != null) {
            prefs.edit().putString(KEY_UID, user.getUid()).apply();
        }
        return user;
    }

    public User getCurrentUser() {
        String uid = prefs.getString(KEY_UID, null);
        if (User.ROLE_ADMIN.equals(uid)) {
            return new User(User.ROLE_ADMIN, DemoAccounts.ADMIN_EMAIL, User.ROLE_ADMIN);
        }
        if (User.ROLE_STAFF.equals(uid)) {
            return new User(User.ROLE_STAFF, DemoAccounts.STAFF_EMAIL, User.ROLE_STAFF);
        }
        return null;
    }

    public void logout() {
        prefs.edit().clear().apply();
    }
}

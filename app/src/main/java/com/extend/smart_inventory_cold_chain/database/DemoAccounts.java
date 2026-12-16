package com.extend.smart_inventory_cold_chain.database;

import com.extend.smart_inventory_cold_chain.model.User;

/**
 * Demo account definitions for local evaluation only.
 */
public final class DemoAccounts {
    public static final String DEMO_PASSWORD = "demo1234";
    public static final String ADMIN_EMAIL = "admin@contoh.com";
    public static final String STAFF_EMAIL = "staf@contoh.com";

    private DemoAccounts() {}

    public static User authenticate(String email, String password) {
        if (!DEMO_PASSWORD.equals(password) || email == null) {
            return null;
        }
        String normalized = email.trim();
        if (ADMIN_EMAIL.equalsIgnoreCase(normalized)) {
            return new User(User.ROLE_ADMIN, ADMIN_EMAIL, User.ROLE_ADMIN);
        }
        if (STAFF_EMAIL.equalsIgnoreCase(normalized)) {
            return new User(User.ROLE_STAFF, STAFF_EMAIL, User.ROLE_STAFF);
        }
        return null;
    }
}

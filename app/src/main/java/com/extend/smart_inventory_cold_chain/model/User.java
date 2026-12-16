package com.extend.smart_inventory_cold_chain.model;

/**
 * Authenticated user model and role constants.
 */
public class User {
    public static final String ROLE_ADMIN = "Admin";
    public static final String ROLE_STAFF = "Staf Gudang";

    private final String uid;
    private final String email;
    private final String role;

    public User(String uid, String email, String role) {
        this.uid = uid;
        this.email = email;
        this.role = role;
    }

    public String getUid() { return uid; }
    public String getEmail() { return email; }
    public String getRole() { return role; }
    public boolean isAdmin() { return ROLE_ADMIN.equals(role); }
}

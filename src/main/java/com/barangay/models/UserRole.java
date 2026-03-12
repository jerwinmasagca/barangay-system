package com.barangay.models;

/**
 * User Role Enumeration
 * Defines the different roles in the system
 */
public enum UserRole {
    ADMIN("admin"),
    STAFF("staff"),
    RESIDENT("resident");
    
    private final String value;
    
    UserRole(String value) {
        this.value = value;
    }
    
    public String getValue() {
        return value;
    }
    
    /**
     * Convert string to UserRole enum
     */
    public static UserRole fromString(String role) {
        if (role == null) return STAFF; // Default to staff
        
        switch (role.toLowerCase()) {
            case "admin":
                return ADMIN;
            case "staff":
                return STAFF;
            case "resident":
                return RESIDENT;
            default:
                return STAFF;
        }
    }
    
    @Override
    public String toString() {
        return value;
    }
}

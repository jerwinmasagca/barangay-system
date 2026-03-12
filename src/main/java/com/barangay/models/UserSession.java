package com.barangay.models;

/**
 * User Session
 * Stores information about the currently logged-in user
 */
public class UserSession {
    private static UserSession instance;
    
    private String userId;
    private String email;
    private String fullName;
    private UserRole role;
    private boolean isLoggedIn;
    private int sessionTimeout = 5; // Default 5 minutes
    
    private UserSession() {
        this.isLoggedIn = false;
    }
    
    /**
     * Get singleton instance
     */
    public static UserSession getInstance() {
        if (instance == null) {
            instance = new UserSession();
        }
        return instance;
    }
    
    /**
     * Initialize session after successful login with timeout preference
     */
    public void login(String userId, String email, String fullName, UserRole role, int sessionTimeout) {
        this.userId = userId;
        this.email = email;
        this.fullName = fullName;
        this.role = role;
        this.isLoggedIn = true;
        this.sessionTimeout = sessionTimeout > 0 ? sessionTimeout : 5;
        
        System.out.println("✅ User session created:");
        System.out.println("   - User ID: " + userId);
        System.out.println("   - Email: " + email);
        System.out.println("   - Name: " + fullName);
        System.out.println("   - Role: " + role);
        System.out.println("   - Timeout: " + this.sessionTimeout + " mins");
    }
    
    /**
     * Clear session on logout
     */
    public void logout() {
        this.userId = null;
        this.email = null;
        this.fullName = null;
        this.role = null;
        this.isLoggedIn = false;
        
        System.out.println("🔓 User session cleared");
    }
    
    // Getters
    public String getUserId() { return userId; }
    public String getEmail() { return email; }
    public String getFullName() { return fullName; }
    public UserRole getRole() { return role; }
    public boolean isLoggedIn() { return isLoggedIn; }
    public int getSessionTimeout() { return sessionTimeout; }
    public void setSessionTimeout(int minutes) { this.sessionTimeout = minutes; }
    
    /**
     * Check if current user is admin
     */
    public boolean isAdmin() {
        return isLoggedIn && role == UserRole.ADMIN;
    }
    
    /**
     * Check if current user is staff
     */
    public boolean isStaff() {
        return isLoggedIn && role == UserRole.STAFF;
    }
    
    /**
     * Check if current user is resident
     */
    public boolean isResident() {
        return isLoggedIn && role == UserRole.RESIDENT;
    }
}

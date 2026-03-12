package com.barangay.utils;

import com.barangay.models.UserRole;
import com.barangay.models.UserSession;
import javax.swing.JOptionPane;

/**
 * Permission Manager
 * Handles role-based access control throughout the application
 */
public class PermissionManager {
    
    /**
     * Check if current user has permission to access a feature
     */
    public static boolean hasPermission(UserRole... allowedRoles) {
        UserSession session = UserSession.getInstance();
        
        if (!session.isLoggedIn()) {
            return false;
        }
        
        UserRole currentRole = session.getRole();
        for (UserRole role : allowedRoles) {
            if (currentRole == role) {
                return true;
            }
        }
        
        return false;
    }
    
    /**
     * Check if current user is admin
     */
    public static boolean isAdmin() {
        return UserSession.getInstance().isAdmin();
    }
    
    /**
     * Check if current user is staff
     */
    public static boolean isStaff() {
        return UserSession.getInstance().isStaff();
    }
    
    /**
     * Show access denied message
     */
    public static void showAccessDenied() {
        JOptionPane.showMessageDialog(
            null,
            "You do not have permission to access this feature.\n" +
            "Please contact your administrator.",
            "Access Denied",
            JOptionPane.ERROR_MESSAGE
        );
    }
    
    /**
     * Check permission and show error if denied
     * @return true if has permission, false otherwise
     */
    public static boolean checkPermission(UserRole... allowedRoles) {
        if (hasPermission(allowedRoles)) {
            return true;
        }
        
        showAccessDenied();
        return false;
    }
    
    /**
     * Get display name for current user
     */
    public static String getCurrentUserName() {
        UserSession session = UserSession.getInstance();
        return session.isLoggedIn() ? session.getFullName() : "Guest";
    }
    
    /**
     * Get role display name
     */
    public static String getRoleDisplayName(UserRole role) {
        switch (role) {
            case ADMIN:
                return "Administrator";
            case STAFF:
                return "Staff Member";
            case RESIDENT:
                return "Resident";
            default:
                return "Unknown";
        }
    }
}

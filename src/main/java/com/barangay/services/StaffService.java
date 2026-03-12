package com.barangay.services;

import com.barangay.utils.SupabaseAuth;
import com.barangay.utils.EmailService;
import com.barangay.utils.SupabaseClient;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.security.SecureRandom;

/**
 * Service class for managing Staff Accounts
 * Handles creation, listing, and emailing credentials
 */
public class StaffService {
    private static StaffService instance;
    private final SupabaseClient supabase;
    private final String PROFILES_TABLE = "profiles";

    private StaffService() {
        this.supabase = SupabaseClient.getInstance();
    }

    public static synchronized StaffService getInstance() {
        if (instance == null) {
            instance = new StaffService();
        }
        return instance;
    }

    /**
     * Get all staff accounts from profiles table
     */
    public JsonArray getAllStaff() throws IOException {
        return supabase.select(PROFILES_TABLE, "*", "type=in.(staff,admin)&order=full_name.asc");
    }

    /**
     * Fetch staff by filter (e.g., account_status=eq.Approved)
     */
    public JsonArray getStaffByFilter(String filter) throws IOException {
        String baseFilter = "type=in.(staff,admin)";
        // If the filter already contains a type=eq. specifies, don't prepend our restricted base
        String finalFilter = (filter == null) ? baseFilter : 
                           (filter.contains("type=") ? filter : baseFilter + "&" + filter);
        return supabase.select(PROFILES_TABLE, "*", finalFilter + "&order=full_name.asc");
    }

    /**
     * Create a new staff account 
     * 1. Creates authentication entry in auth.users
     * 2. Creates profile entry in public.profiles
     */
    public JsonObject createStaffAccount(String firstName, String middleName, String lastName, 
                                       int age, String sex, String username, String email) throws Exception {
        
        // Generate a random temporary password
        String tempPassword = generateTempPassword(10);
        
        // 1. Register user in Supabase Authentication using Admin API (Auto-Confirms)
        SupabaseAuth auth = SupabaseAuth.getInstance();
        JsonObject authResult;
        try {
            authResult = auth.createAdminUser(email, tempPassword, null);
        } catch (IOException e) {
            // Check if it's already registered
            if (e.getMessage().contains("400") || e.getMessage().contains("422")) {
                throw new Exception("Account registration failed. The email '" + email + "' might already be registered or the password is too short.");
            }
            throw e;
        }
        
        String userId;
        if (authResult.has("user") && authResult.getAsJsonObject("user").has("id")) {
            userId = authResult.getAsJsonObject("user").get("id").getAsString();
        } else if (authResult.has("id")) {
            userId = authResult.get("id").getAsString();
        } else {
            throw new Exception("Failed to get User ID from registration.");
        }

        userId = userId.trim();
        
        // 1. Prepare profile data
        String fullName = firstName + (middleName != null && !middleName.isEmpty() ? " " + middleName : "") + " " + lastName;
        
        JsonObject newStaff = new JsonObject();
        newStaff.addProperty("id", userId);
        newStaff.addProperty("full_name", fullName);
        newStaff.addProperty("email", email);
        newStaff.addProperty("type", "staff");
        newStaff.addProperty("account_status", "Approved");
        
        // Use a unique household_id for staff to satisfy the UNIQUE constraint in your schema
        // Format: STF-timestamp-email prefix
        String staffId = "STF-" + System.currentTimeMillis() + "-" + email.split("@")[0];
        newStaff.addProperty("household_id", staffId);
        
        // 2. Insert with SMART retry logic
        JsonArray result = null;
        String lastErrorMessage = "No error captured";
        
        System.out.println("⏳ Linking Profile to User ID: " + userId);
        
        for (int attempt = 1; attempt <= 3; attempt++) {
            try {
                // Wait briefly for Auth -> Database propagation
                Thread.sleep(1500 * attempt); 
                
                // Strategy 1: Try to Insert the profile
                try {
                    result = supabase.insert(PROFILES_TABLE, newStaff);
                } catch (IOException e) {
                    lastErrorMessage = e.getMessage();
                    // Strategy 2: If insertion fails (likely conflict or sync delay), try Update
                    System.out.println("🔄 Insert attempt " + attempt + " failed: " + lastErrorMessage + ". Trying Update...");
                    result = supabase.update(PROFILES_TABLE, "id=eq." + userId, newStaff);
                }

                if (result != null && result.size() > 0) {
                    System.out.println("✅ Profile successfully linked on attempt " + attempt);
                    break; 
                }
            } catch (Exception e) {
                lastErrorMessage = e.getMessage();
                System.err.println("⚠️ Attempt " + attempt + " fully failed: " + lastErrorMessage);
            }
        }
        
        if (result == null || result.size() == 0) {
            String detailedError = lastErrorMessage;
            
            // Helpful decoding of common Supabase errors
            if (detailedError.contains("23503")) {
                detailedError = "Foreign Key Violation (23503): The database cannot find the User ID reference. " + 
                                "Please ensure 'Confirm Email' is OFF and RLS is disabled in your Supabase settings.";
            } else if (detailedError.contains("23505")) {
                detailedError = "Unique Constraint Violation (23505): This profile or household ID already exists.";
            } else if (detailedError.contains("403") || detailedError.contains("401")) {
                detailedError = "Permission Denied (401/403): Ensure RLS is disabled or allows 'anon' inserts for the 'profiles' table.";
            }

            throw new Exception("Database Link Persistent Failure:\n" + detailedError + 
                              "\n\nRaw Error: " + lastErrorMessage);
        }
        
        JsonObject createdAccount = result.get(0).getAsJsonObject();
        // Add the password to the response so the UI can display it
        createdAccount.addProperty("temp_password", tempPassword);
        
        // 3. Send email with credentials
        System.out.println("--------------------------------------------------");
        System.out.println("📧 NEW STAFF CREDENTIALS GENERATED:");
        System.out.println("   Email: " + email);
        System.out.println("   Password: " + tempPassword);
        System.out.println("--------------------------------------------------");

        try {
            sendCredentialsEmail(email, username, tempPassword);
        } catch (Exception e) {
            System.err.println("Warning: Profile created but email failed to send: " + e.getMessage());
        }
        
        // Log activity
        HistoryService.getInstance().logActivity("Created new staff account: " + fullName + " (" + email + ")");
        
        return createdAccount;
    }

    /**
     * Delete a staff account
     */
    public boolean deleteStaff(String profileId) throws IOException {
        // Log activity before deleting
        HistoryService.getInstance().logActivity("Deleted staff account (Profile ID: " + profileId + ")");
        return supabase.delete(PROFILES_TABLE, "id=eq." + profileId);
    }

    /**
     * Get staff by profile ID
     */
    public JsonObject getStaffById(String profileId) throws IOException {
        JsonArray result = supabase.select(PROFILES_TABLE, "*", "id=eq." + profileId);
        return (result != null && result.size() > 0) ? result.get(0).getAsJsonObject() : null;
    }

    /**
     * Update staff account details
     */
    public boolean updateStaffAccount(String profileId, String fullName, String accountStatus) throws IOException {
        JsonObject updateData = new JsonObject();
        updateData.addProperty("full_name", fullName);
        updateData.addProperty("account_status", accountStatus);
        
        JsonArray result = supabase.update(PROFILES_TABLE, "id=eq." + profileId, updateData);
        if (result != null && result.size() > 0) {
            HistoryService.getInstance().logActivity("Updated staff account: " + fullName + " (ID: " + profileId + ")");
            return true;
        }
        return false;
    }

    /**
     * Generate a secure random temporary password
     */
    private String generateTempPassword(int length) {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789!@#$%^&*";
        SecureRandom random = new SecureRandom();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < length; i++) {
            sb.append(chars.charAt(random.nextInt(chars.length())));
        }
        return sb.toString();
    }

    /**
     * Send credentials via email
     */
    private void sendCredentialsEmail(String recipientEmail, String username, String password) throws Exception {
        EmailService.getInstance().sendStaffCredentialsEmail(recipientEmail, username, password);
    }
}

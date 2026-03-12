package com.barangay.services;

import com.barangay.utils.SupabaseClient;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.IOException;

/**
 * Service class for managing relief goods releasing and transactions
 */
public class ReliefService {
    private static ReliefService instance;
    private final SupabaseClient supabase;
    private final String APPLICATIONS_TABLE = "relief_applications";
    private final String TRANSACTIONS_TABLE = "relief_transactions";
    private final String PROFILES_TABLE = "profiles";

    private ReliefService() {
        this.supabase = SupabaseClient.getInstance();
    }

    public static synchronized ReliefService getInstance() {
        if (instance == null) {
            instance = new ReliefService();
        }
        return instance;
    }

    /**
     * Search for a resident by full name or email (to simulate QR scan / ID entry)
     */
    public JsonObject getResidentInfo(String query) throws IOException {
        String filter;
        if (query.matches("^[0-9a-fA-F-]{36}$")) {
            filter = "id=eq." + query;
        } else {
            filter = "full_name=ilike.*" + query + "*";
        }
        
        JsonArray results = supabase.select(PROFILES_TABLE, "*", filter);
        if (results.size() > 0) {
            return results.get(0).getAsJsonObject();
        }
        return null;
    }

    /**
     * Get approved relief applications for a resident
     */
    public JsonArray getApprovedApplicationsByResident(String userId) throws IOException {
        // Fetch applications where status is Approved for this user
        // Join with relief_drives to get the drive name/description
        return supabase.select(APPLICATIONS_TABLE, "*, relief_drives(*)", "user_id=eq." + userId + "&status=eq.Approved");
    }

    /**
     * Record a relief transaction
     */
    public JsonObject recordTransaction(String recipientId, String itemsReceived, String facilitatorId, String proofPhotoUrl) throws IOException {
        JsonObject transaction = new JsonObject();
        transaction.addProperty("recipient_id", recipientId);
        transaction.addProperty("items_received", itemsReceived);
        if (facilitatorId != null) {
            transaction.addProperty("facilitator_id", facilitatorId);
        }
        if (proofPhotoUrl != null) {
            transaction.addProperty("proof_photo", proofPhotoUrl);
        }
        
        JsonArray result = supabase.insert(TRANSACTIONS_TABLE, transaction);
        if (result != null && result.size() > 0) {
            return result.get(0).getAsJsonObject();
        }
        return null;
    }

    /**
     * Update application status to Claimed
     */
    public void markApplicationAsClaimed(long appId) throws IOException {
        JsonObject data = new JsonObject();
        data.addProperty("status", "Claimed");
        supabase.update(APPLICATIONS_TABLE, "app_id=eq." + appId, data);
    }

    /**
     * Get recent transactions with recipient info
     */
    public JsonArray getRecentTransactions() throws IOException {
        return supabase.select(TRANSACTIONS_TABLE, "*, profiles(*)", "order=date_claimed.desc");
    }

    /**
     * Create a new relief drive
     */
    public JsonObject createReliefDrive(String name, String description, String type, String status, 
                                       String startDate, String endDate, String location, String reliefItemList) throws IOException {
        JsonObject drive = new JsonObject();
        drive.addProperty("name", name);
        drive.addProperty("description", description);
        drive.addProperty("status", status != null ? status : "Active");
        
        if (reliefItemList != null) {
            drive.addProperty("relief_item_list", reliefItemList);
        }

        // Map the Location from UI to priority_streets (stored as a Text Array in DB)
        if (location != null && !location.equals("Select location")) {
            com.google.gson.JsonArray locationArray = new com.google.gson.JsonArray();
            locationArray.add(location);
            drive.add("priority_streets", locationArray);
        }

        // Robust date handling: Convert mm/dd/year to YYYY-MM-DD OR pass YYYY-MM-DD directly
        String dbStartDate = formatToDbDate(startDate);
        if (dbStartDate != null) {
            drive.addProperty("start_date", dbStartDate);
        }
        
        String dbEndDate = formatToDbDate(endDate);
        if (dbEndDate != null) {
            drive.addProperty("end_date", dbEndDate);
        }
        
        JsonArray result = supabase.insert("relief_drives", drive);
        if (result != null && result.size() > 0) {
            return result.get(0).getAsJsonObject();
        }
        return null;
    }

    private String formatToDbDate(String uiDate) {
        if (uiDate == null || uiDate.isEmpty() || uiDate.equals("mm/dd/year")) {
            return null;
        }
        
        try {
            // Case 1: Already YYYY-MM-DD (e.g., "2026-02-07")
            if (uiDate.matches("\\d{4}-\\d{2}-\\d{2}")) {
                return uiDate;
            }
            
            // Case 2: mm/dd/year (e.g., "02/07/2026")
            String[] parts = uiDate.split("/");
            if (parts.length == 3) {
                // mm/dd/year -> yyyy-mm-dd
                return parts[2] + "-" + String.format("%02d", Integer.parseInt(parts[0])) + "-" + String.format("%02d", Integer.parseInt(parts[1]));
            }
        } catch (Exception e) {
            System.err.println("❌ Date parsing error: " + uiDate + " - " + e.getMessage());
        }
        return null; // Return null if invalid to avoid causing 400 errors
    }
}

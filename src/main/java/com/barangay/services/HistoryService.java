package com.barangay.services;

import com.barangay.models.UserSession;
import com.barangay.utils.SupabaseClient;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.IOException;

/**
 * Service class for managing staff and resident activity history
 */
public class HistoryService {
    private static HistoryService instance;
    private final SupabaseClient supabase;
    private final String STAFF_ACTIVITY_TABLE = "staff_activity";

    private HistoryService() {
        this.supabase = SupabaseClient.getInstance();
    }

    public static synchronized HistoryService getInstance() {
        if (instance == null) {
            instance = new HistoryService();
        }
        return instance;
    }

    /**
     * Log a new staff activity
     * @param activity Description of the action performed
     */
    public void logActivity(String activity) {
        UserSession session = UserSession.getInstance();
        if (!session.isLoggedIn()) {
            System.out.println("⚠️ Cannot log activity (Not logged in): " + activity);
            return;
        }

        String userId = session.getUserId();
        final String fullName = session.getFullName();

        // Check if userId is a valid UUID, if not (like 'admin-001'), we need a fallback
        // to prevent Supabase/PostgreSQL from throwing an 'invalid input syntax for type uuid' error
        if (userId != null && !userId.matches("^[0-9a-fA-F-]{36}$")) {
            System.out.println("🔄 Converting non-UUID staff_id '" + userId + "' to placeholder UUID for logging.");
            if ("admin-001".equals(userId)) {
                userId = "00000000-0000-0000-0000-000000000001";
            } else {
                userId = null; // Let it be null if it's not a valid UUID
            }
        }
        
        final String finalUserId = userId;

        // Run in background thread to not freeze UI
        new Thread(() -> {
            try {
                JsonObject logEntry = new JsonObject();
                
                // 1. Manually generate a UUID for the 'id' column in case the database 
                // doesn't have a default (like gen_random_uuid())
                logEntry.addProperty("id", java.util.UUID.randomUUID().toString());
                
                // 2. Add staff_id (must be a valid UUID or null)
                if (finalUserId != null) {
                    logEntry.addProperty("staff_id", finalUserId);
                } else {
                    logEntry.add("staff_id", com.google.gson.JsonNull.INSTANCE);
                }
                
                // 3. Add other details
                logEntry.addProperty("staff_name", fullName != null ? fullName : "User");
                logEntry.addProperty("activity", activity);
                
                System.out.println("📝 Attempting to save activity log: " + activity);
                JsonArray result = supabase.insert(STAFF_ACTIVITY_TABLE, logEntry);
                
                if (result != null && result.size() > 0) {
                    System.out.println("✅ Activity log saved to database successfully.");
                } else {
                    System.err.println("⚠️ Activity log insert returned no result for: " + activity);
                }
            } catch (IOException e) {
                System.err.println("❌ Database ERROR while logging activity: " + e.getMessage());
                if (e.getMessage().contains("22P02")) {
                    System.err.println("💡 TIP: The 'staff_id' column in Supabase is set to UUID, but you sent a non-UUID string.");
                }
                e.printStackTrace();
            }
        }).start();
    }

    /**
     * Fetch all staff activity history
     */
    public JsonArray getStaffHistory() throws IOException {
        return supabase.select(STAFF_ACTIVITY_TABLE, "*", "order=created_at.desc");
    }

    /**
     * Fetch staff activity history with search filter
     */
    public JsonArray getStaffHistorySearch(String query) throws IOException {
        // Proper PostgREST 'or' filter for searching across multiple columns
        String filter = "or=(staff_name.ilike.*" + query + "*,activity.ilike.*" + query + "*)&order=created_at.desc";
        return supabase.select(STAFF_ACTIVITY_TABLE, "*", filter);
    }
}

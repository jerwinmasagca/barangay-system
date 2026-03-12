package com.barangay.services;

import com.barangay.utils.SupabaseClient;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.IOException;

/**
 * Service for managing Barangay Office Information and Officials
 */
public class BarangayInfoService {
    private static BarangayInfoService instance;
    private final SupabaseClient supabase;
    private final String TABLE_NAME = "barangay_info";

    private BarangayInfoService() {
        this.supabase = SupabaseClient.getInstance();
    }

    public static synchronized BarangayInfoService getInstance() {
        if (instance == null) {
            instance = new BarangayInfoService();
        }
        return instance;
    }

    /**
     * Get the current barangay information.
     * Assumes there is only one record with id = 1.
     */
    public JsonObject getInfo() throws IOException {
        JsonArray results = supabase.select(TABLE_NAME, "*", "id=eq.1");
        if (results != null && results.size() > 0) {
            return results.get(0).getAsJsonObject();
        }
        return null;
    }

    /**
     * Update barangay information
     */
    public boolean updateInfo(String address, String hours, String contacts, String email, 
                             String punongBarangay, String councilors, String skChair) throws IOException {
        JsonObject data = new JsonObject();
        data.addProperty("office_address", address);
        data.addProperty("office_hours", hours);
        data.addProperty("contact_numbers", contacts);
        data.addProperty("email", email);
        data.addProperty("punong_barangay", punongBarangay);
        data.addProperty("councilors", councilors);
        data.addProperty("sk_chairperson", skChair);

        // Check if record exists
        JsonObject existing = getInfo();
        if (existing == null) {
            // Insert initial record
            data.addProperty("id", 1);
            JsonArray response = supabase.insert(TABLE_NAME, data);
            return response != null && response.size() > 0;
        } else {
            // Update existing
            JsonArray response = supabase.update(TABLE_NAME, "id=eq.1", data);
            return response != null && response.size() > 0;
        }
    }
}

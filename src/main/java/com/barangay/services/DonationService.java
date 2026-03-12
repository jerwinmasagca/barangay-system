package com.barangay.services;

import com.barangay.utils.SupabaseClient;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.io.IOException;

/**
 * Service class for managing Donations
 */
public class DonationService {
    private static DonationService instance;
    private final SupabaseClient supabase;
    private final String DONATIONS_TABLE = "donations";
    private final String DONATION_ITEMS_TABLE = "donation_items";

    private DonationService() {
        this.supabase = SupabaseClient.getInstance();
    }

    public static synchronized DonationService getInstance() {
        if (instance == null) {
            instance = new DonationService();
        }
        return instance;
    }

    /**
     * Get all donations
     */
    public JsonArray getAllDonations() throws IOException {
        return supabase.select(DONATIONS_TABLE, "*", null);
    }

    /**
     * Get donations by status
     */
    public JsonArray getDonationsByStatus(String status) throws IOException {
        // ⭐ Optimized: Join profiles to get full_name in one request
        return supabase.select(DONATIONS_TABLE, "*, profiles!donor_id(full_name)", "status=eq." + status);
    }

    /**
     * Update donation status and sync with Inventory
     */
    public void updateDonationStatus(Long donationId, String status, String adminNotes) throws IOException {
        JsonObject data = new JsonObject();
        data.addProperty("status", status);
        
        // ⭐ Hidden Timestamp Hack: Prepend timestamp to notes for chronological sorting 
        // because the 'updated_at' column is missing from the database.
        String timestampTag = "[ACTION_TIME:" + java.time.OffsetDateTime.now().toString() + "]";
        String finalNotes = (adminNotes != null) ? (timestampTag + " " + adminNotes) : timestampTag;
        data.addProperty("admin_notes", finalNotes);

        supabase.update(DONATIONS_TABLE, "donation_id=eq." + donationId, data);

        // ⭐ Sync with Inventory if Approved
        if ("Approved".equals(status)) {
            syncToInventory(donationId);
        }
    }

    /**
     * Helper to sync approved donation items to the inventory table
     */
    private void syncToInventory(Long donationId) throws IOException {
        // Check if items from this donation are already in inventory
        JsonArray existing = supabase.select("inventory", "*", "donation_reference_id=eq." + donationId);
        
        if (existing.size() > 0) {
            // If they exist, update their status to Approved so they show up in Inventory UI
            JsonObject updateData = new JsonObject();
            updateData.addProperty("status", "Approved");
            updateData.addProperty("last_updated", java.time.LocalDateTime.now().toString());
            supabase.update("inventory", "donation_reference_id=eq." + donationId, updateData);
        } else {
            // If they don't exist yet, fetch from donation_items and insert into inventory
            JsonArray items = getDonationItems(donationId);
            for (int i = 0; i < items.size(); i++) {
                JsonObject item = items.get(i).getAsJsonObject();
                String name = item.get("item_name").getAsString();
                int qty = item.get("quantity").getAsInt();
                String unit = item.has("unit") && !item.get("unit").isJsonNull() ? item.get("unit").getAsString() : "pcs";
                
                // ⭐ If it's a Pack or Bundle, separate them into individual records
                if (name.toUpperCase().contains("PACK") || name.toUpperCase().contains("BUNDLE")) {
                    for (int q = 0; q < qty; q++) {
                        InventoryService.getInstance().addItem(name, 1, unit, 10, "Approved", donationId);
                    }
                } else {
                    // Regular items remain grouped
                    InventoryService.getInstance().addItem(name, qty, unit, 10, "Approved", donationId);
                }
            }
        }
        
        // Notify Inventory UI to refresh
        InventoryService.getInstance().notifyChange();
    }

    /**
     * Get donation items for a specific donation
     */
    public JsonArray getDonationItems(Long donationId) throws IOException {
        return supabase.select(DONATION_ITEMS_TABLE, "*", "donation_id=eq." + donationId);
    }

    /**
     * Get donation items with joined donation info by status
     */
    public JsonArray getDonationItemsByStatus(String status) throws IOException {
        // ⭐ Optimized: Join donations and profiles to get everything in one request
        return supabase.select(DONATION_ITEMS_TABLE, "*, " + DONATIONS_TABLE + "!inner(*, profiles!donor_id(full_name))", DONATIONS_TABLE + ".status=eq." + status);
    }

    public JsonArray getAllDonationItems() throws IOException {
        return supabase.select(DONATION_ITEMS_TABLE, "*, " + DONATIONS_TABLE + "!inner(*)", null);
    }

    /**
     * Get recent donation items with donor name
     */
    public JsonArray getRecentDonationItems(int limit) throws IOException {
        // Fetch recent items joined with donation and profile info
        return supabase.select(DONATION_ITEMS_TABLE, 
            "*, donations!inner(*, profiles!donor_id(full_name))", 
            "order=donations(created_at).desc&limit=" + limit);
    }

    /**
     * Get donor information (from profiles or users table - assuming profiles based on previous context)
     */
    public JsonObject getDonorInfo(String donorId) throws IOException {
        JsonArray results = supabase.select("profiles", "*", "id=eq." + donorId);
        if (results.size() > 0) {
            return results.get(0).getAsJsonObject();
        }
        return null;
    }

    /**
     * Convert money donation into inventory items
     * @param donationId The ID of the money donation
     * @param amountToDeduct The amount to use from the donation
     * @param itemsToAdd List of items to add to inventory (JsonObject with item_name, quantity, unit)
     */
    public void convertMoneyToItems(long donationId, double amountToDeduct, JsonArray itemsToAdd) throws IOException {
        // 1. Get donation
        JsonArray results = supabase.select(DONATIONS_TABLE, "*", "donation_id=eq." + donationId);
        if (results.size() == 0) throw new IOException("Donation not found");
        
        JsonObject donation = results.get(0).getAsJsonObject();
        double currentAmount = donation.get("amount").getAsDouble();
        
        if (currentAmount < amountToDeduct) {
            throw new IOException("Insufficient funds in donation");
        }
        
        // 2. Update donation amount
        JsonObject updateData = new JsonObject();
        updateData.addProperty("amount", currentAmount - amountToDeduct);
        
        // Add a note about the conversion with a hidden timestamp for sorting
        String rawNotes = donation.has("admin_notes") && !donation.get("admin_notes").isJsonNull() 
                         ? donation.get("admin_notes").getAsString() : "";
        
        // Strip previous timing tags if they exist to avoid nesting
        String cleanedNotes = rawNotes.replaceAll("\\[ACTION_TIME:[^\\]]+\\]", "").trim();
        String timestampTag = "[ACTION_TIME:" + java.time.OffsetDateTime.now().toString() + "]";
        String newNote = "\n[Converted " + amountToDeduct + " to items on " + java.time.LocalDateTime.now() + "]";
        
        updateData.addProperty("admin_notes", timestampTag + " " + cleanedNotes + newNote);
        
        supabase.update(DONATIONS_TABLE, "donation_id=eq." + donationId, updateData);
        
        // 3. Add items to inventory
        for (int i = 0; i < itemsToAdd.size(); i++) {
            JsonObject item = itemsToAdd.get(i).getAsJsonObject();
            String name = item.get("item_name").getAsString();
            int qty = item.get("quantity").getAsInt();
            String unit = item.has("unit") ? item.get("unit").getAsString() : "pcs";
            
            InventoryService.getInstance().addItem(name, qty, unit, 10, "Approved", donationId);
        }
        
        InventoryService.getInstance().notifyChange();
    }
}

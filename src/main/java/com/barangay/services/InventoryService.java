package com.barangay.services;

import com.barangay.utils.SupabaseClient;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.io.IOException;

/**
 * Service class for managing Inventory Items
 * Handles CRUD operations for inventory table
 */
public class InventoryService {
    
    private static InventoryService instance;
    private final SupabaseClient supabase;
    private final String TABLE_NAME = "inventory";
    private final java.util.List<Runnable> changeListeners = new java.util.ArrayList<>();
    
    // Private constructor for singleton
    private InventoryService() {
        this.supabase = SupabaseClient.getInstance();
    }
    
    /**
     * Get singleton instance
     */
    public static synchronized InventoryService getInstance() {
        if (instance == null) {
            instance = new InventoryService();
        }
        return instance;
    }
    
    /**
     * Get all inventory items
     * @return JsonArray of all items
     */
    public JsonArray getAllItems() throws IOException {
        return supabase.select(TABLE_NAME, "*", "order=item_id.asc");
    }
    
    /**
     * Get item by ID
     * @param itemId Item ID
     * @return JsonArray with single item (or empty if not found)
     */
    public JsonArray getItemById(long itemId) throws IOException {
        return supabase.select(TABLE_NAME, "*", "item_id=eq." + itemId);
    }
    
    /**
     * Search items by name
     * @param itemName Item name to search (case-insensitive)
     * @return JsonArray of matching items
     */
    public JsonArray searchByName(String itemName) throws IOException {
        return supabase.select(TABLE_NAME, "*", "item_name=ilike.*" + itemName + "*&order=item_id.asc");
    }
    
    /**
     * Get items by status
     * @param status Status to filter by (e.g., "Pending", "Approved", "Critical")
     * @return JsonArray of items with specified status
     */
    public JsonArray getItemsByStatus(String status) throws IOException {
        return supabase.select(TABLE_NAME, "*", "status=eq." + status + "&order=item_id.asc");
    }

    /**
     * Get only approved inventory items, including donation descriptions if available
     */
    public JsonArray getApprovedItems() throws IOException {
        return supabase.select(TABLE_NAME, "*, donations(item_description, profiles(full_name))", "status=eq.Approved&order=last_updated.desc");
    }

    /**
     * Search approved items by name
     */
    public JsonArray searchApprovedByName(String itemName) throws IOException {
        return supabase.select(TABLE_NAME, "*", "status=eq.Approved&item_name=ilike.*" + itemName + "*&order=last_updated.desc");
    }
    
    /**
     * Get items with critical stock levels
     * Items where quantity_on_hand is less than or equal to critical_level
     * @return JsonArray of critical items
     */
    public JsonArray getCriticalItems() throws IOException {
        JsonArray allItems = getAllItems();
        JsonArray criticalItems = new JsonArray();
        
        for (int i = 0; i < allItems.size(); i++) {
            JsonObject item = allItems.get(i).getAsJsonObject();
            int quantityOnHand = item.has("quantity_on_hand") && !item.get("quantity_on_hand").isJsonNull() 
                ? item.get("quantity_on_hand").getAsInt() : 0;
            int criticalLevel = item.has("critical_level") && !item.get("critical_level").isJsonNull() 
                ? item.get("critical_level").getAsInt() : 10;
            
            if (quantityOnHand <= criticalLevel) {
                criticalItems.add(item);
            }
        }
        
        return criticalItems;
    }
    
    /**
     * Get items with low stock (below critical level but not zero)
     * @return JsonArray of low stock items
     */
    public JsonArray getLowStockItems() throws IOException {
        JsonArray allItems = getAllItems();
        JsonArray lowStockItems = new JsonArray();
        
        for (int i = 0; i < allItems.size(); i++) {
            JsonObject item = allItems.get(i).getAsJsonObject();
            int quantityOnHand = item.has("quantity_on_hand") && !item.get("quantity_on_hand").isJsonNull() 
                ? item.get("quantity_on_hand").getAsInt() : 0;
            int criticalLevel = item.has("critical_level") && !item.get("critical_level").isJsonNull() 
                ? item.get("critical_level").getAsInt() : 10;
            
            if (quantityOnHand > 0 && quantityOnHand < criticalLevel) {
                lowStockItems.add(item);
            }
        }
        
        return lowStockItems;
    }
    
    /**
     * Add new inventory item
     */
    public JsonArray addItem(String itemName, int quantityOnHand, String unit, 
                            int criticalLevel, String status, Long donationReferenceId, String expiryDate) throws IOException {
        JsonObject newItem = new JsonObject();
        newItem.addProperty("item_name", itemName);
        newItem.addProperty("quantity_on_hand", quantityOnHand);
        newItem.addProperty("unit", unit);
        newItem.addProperty("critical_level", criticalLevel);
        newItem.addProperty("status", status != null ? status : "Pending");
        newItem.addProperty("last_updated", java.time.LocalDateTime.now().toString());
        
        if (donationReferenceId != null) {
            newItem.addProperty("donation_reference_id", donationReferenceId);
        }
        
        if (expiryDate != null && !expiryDate.isEmpty()) {
            newItem.addProperty("expiry_date", expiryDate);
        }
        
        JsonArray result = supabase.insert(TABLE_NAME, newItem);
        notifyChange();
        return result;
    }

    public JsonArray addItem(String itemName, int quantityOnHand, String unit, 
                            int criticalLevel, String status, Long donationReferenceId) throws IOException {
        return addItem(itemName, quantityOnHand, unit, criticalLevel, status, donationReferenceId, null);
    }
    
    public JsonArray addItem(String itemName, int quantityOnHand, String unit) throws IOException {
        return addItem(itemName, quantityOnHand, unit, 10, "Pending", null, null);
    }
    
    /**
     * Update item quantity
     */
    public JsonArray updateQuantity(long itemId, int newQuantity) throws IOException {
        if (newQuantity <= 0) {
            deleteItem(itemId);
            return new JsonArray(); 
        }
        JsonObject updateData = new JsonObject();
        updateData.addProperty("quantity_on_hand", newQuantity);
        updateData.addProperty("last_updated", java.time.LocalDateTime.now().toString());
        
        JsonArray result = supabase.update(TABLE_NAME, "item_id=eq." + itemId, updateData);
        notifyChange();
        return result;
    }
    
    /**
     * Update item status
     */
    public JsonArray updateStatus(long itemId, String newStatus) throws IOException {
        JsonObject updateData = new JsonObject();
        updateData.addProperty("status", newStatus);
        updateData.addProperty("last_updated", java.time.LocalDateTime.now().toString());
        
        JsonArray result = supabase.update(TABLE_NAME, "item_id=eq." + itemId, updateData);
        notifyChange();
        return result;
    }
    
    /**
     * Update only the expiration date of an item
     */
    public JsonArray updateExpiryDate(long itemId, String expiryDate) throws IOException {
        JsonObject updateData = new JsonObject();
        if (expiryDate != null && !expiryDate.isEmpty()) {
            updateData.addProperty("expiry_date", expiryDate);
        } else {
            updateData.addProperty("expiry_date", (String)null);
        }
        updateData.addProperty("last_updated", java.time.LocalDateTime.now().toString());
        
        JsonArray result = supabase.update(TABLE_NAME, "item_id=eq." + itemId, updateData);
        notifyChange();
        return result;
    }

    public JsonArray updateItem(long itemId, String itemName, int quantityOnHand, 
                               String unit, int criticalLevel, String status, String expiryDate) throws IOException {
        if (quantityOnHand <= 0) {
            deleteItem(itemId);
            return new JsonArray();
        }
        JsonObject updateData = new JsonObject();
        updateData.addProperty("item_name", itemName);
        updateData.addProperty("quantity_on_hand", quantityOnHand);
        updateData.addProperty("unit", unit);
        updateData.addProperty("critical_level", criticalLevel);
        updateData.addProperty("status", status);
        
        if (expiryDate != null && !expiryDate.isEmpty()) {
            updateData.addProperty("expiry_date", expiryDate);
        } else {
            updateData.add("expiry_date", com.google.gson.JsonNull.INSTANCE);
        }
        updateData.addProperty("last_updated", java.time.LocalDateTime.now().toString());
        
        JsonArray result = supabase.update(TABLE_NAME, "item_id=eq." + itemId, updateData);
        notifyChange();
        return result;
    }

    public JsonArray updateItem(long itemId, String itemName, int quantityOnHand, 
                               String unit, int criticalLevel, String status) throws IOException {
        return updateItem(itemId, itemName, quantityOnHand, unit, criticalLevel, status, null);
    }
    
    public boolean deleteItem(long itemId) throws IOException {
        boolean success = supabase.delete(TABLE_NAME, "item_id=eq." + itemId);
        if (success) notifyChange();
        return success;
    }
    
    public JsonArray addStock(long itemId, int amount) throws IOException {
        JsonArray current = getItemById(itemId);
        if (current.size() == 0) throw new IOException("Item not found");
        
        JsonObject item = current.get(0).getAsJsonObject();
        int currentQty = item.get("quantity_on_hand").getAsInt();
        return updateQuantity(itemId, currentQty + amount);
    }
    
    public JsonArray removeStock(long itemId, int amount) throws IOException {
        JsonArray current = getItemById(itemId);
        if (current.size() == 0) throw new IOException("Item not found");
        
        JsonObject item = current.get(0).getAsJsonObject();
        int currentQty = item.get("quantity_on_hand").getAsInt();
        return updateQuantity(itemId, Math.max(0, currentQty - amount));
    }

    /**
     * Find item by name and deduct stock
     */
    public void deductStockByName(String itemName, int amount) throws IOException {
        JsonArray results = searchByName(itemName);
        if (results.size() > 0) {
            JsonObject item = results.get(0).getAsJsonObject();
            long id = item.get("item_id").getAsLong();
            removeStock(id, amount);
        }
    }
    
    /**
     * Register a listener to be notified when inventory changes
     */
    public void addChangeListener(Runnable listener) {
        synchronized(changeListeners) {
            changeListeners.add(listener);
        }
    }

    /**
     * Notify all listeners that inventory data has changed
     */
    public void notifyChange() {
        synchronized(changeListeners) {
            for (Runnable listener : changeListeners) {
                javax.swing.SwingUtilities.invokeLater(listener);
            }
        }
    }

    /**
     * Repack items into a relief pack
     * @param packName Name of the relief pack to create
     * @param packQuantity Quantity of packs to create
     * @param sourceItems Map of item_id to quantity to deduct
     */
    public void repack(String packName, int packQuantity, java.util.Map<Long, Integer> sourceItems) throws IOException {
        // 1. Build a description of what went into this pack for future "Unpack" reference
        StringBuilder composition = new StringBuilder("Manual Repack contains: ");
        boolean first = true;
        
        // 2. Deduct source items and build description
        for (java.util.Map.Entry<Long, Integer> entry : sourceItems.entrySet()) {
            JsonArray itemResult = getItemById(entry.getKey());
            if (itemResult.size() > 0) {
                String name = itemResult.get(0).getAsJsonObject().get("item_name").getAsString();
                String unit = itemResult.get(0).getAsJsonObject().has("unit") ? itemResult.get(0).getAsJsonObject().get("unit").getAsString() : "pcs";
                
                if (!first) composition.append(", ");
                composition.append(entry.getValue() / packQuantity).append(unit).append(" ").append(name);
                first = false;
            }
            removeStock(entry.getKey(), entry.getValue());
        }

        // 3. Create an "Internal" donation record to "carry" the description
        // This allows the Unpack UI to "View Contents" for manual packs too
        JsonObject internalDonation = new JsonObject();
        internalDonation.addProperty("type", "Internal Repack");
        internalDonation.addProperty("item_description", composition.toString());
        internalDonation.addProperty("status", "Accepted");
        internalDonation.addProperty("admin_notes", "Automated log for repack batch: " + packName);
        
        JsonArray donResult = supabase.insert("donations", internalDonation);
        Long internalDonationId = null;
        if (donResult.size() > 0) {
            internalDonationId = donResult.get(0).getAsJsonObject().get("donation_id").getAsLong();
        }

        // 4. Create the packs in inventory as a single batch (consolidated)
        // This is much faster than individual entries and easier to manage/unpack
        addItem(packName, packQuantity, "pack", 10, "Approved", internalDonationId);
        
        notifyChange();
    }

    /**
     * Unpack relief packs back into individual items
     * @param packId ID of the relief pack to deduct
     * @param packQuantity Quantity of packs to unpack
     * @param targetItems List of items to add back (Name, Qty, Unit)
     */
    public void unpack(long packId, int packQuantity, java.util.List<JsonObject> targetItems) throws IOException {
        // 1. Deduct pack
        removeStock(packId, packQuantity);

        // 2. Add target items back
        for (JsonObject item : targetItems) {
            String name = item.get("item_name").getAsString();
            int qty = item.get("quantity").getAsInt();
            String unit = item.has("unit") ? item.get("unit").getAsString() : "pcs";

            // Check if item exists
            JsonArray existing = supabase.select(TABLE_NAME, "*", "item_name=eq." + name + "&status=eq.Approved");
            if (existing.size() > 0) {
                long itemId = existing.get(0).getAsJsonObject().get("item_id").getAsLong();
                addStock(itemId, qty);
            } else {
                addItem(name, qty, unit, 10, "Approved", null);
            }
        }
        
        notifyChange();
    }
}

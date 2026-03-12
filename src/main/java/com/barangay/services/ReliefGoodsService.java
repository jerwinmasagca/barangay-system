package com.barangay.services;

import com.barangay.utils.SupabaseClient;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.time.LocalDate;

/**
 * Service class for managing Relief Goods Items
 * Handles CRUD operations for reliefgoods_items_dummy table
 */
public class ReliefGoodsService {
    
    private static ReliefGoodsService instance;
    private final SupabaseClient supabase;
    private final String TABLE_NAME = "reliefgoods_items_dummy";
    
    // Private constructor for singleton
    private ReliefGoodsService() {
        this.supabase = SupabaseClient.getInstance();
    }
    
    /**
     * Get singleton instance
     */
    public static synchronized ReliefGoodsService getInstance() {
        if (instance == null) {
            instance = new ReliefGoodsService();
        }
        return instance;
    }
    
    /**
     * Get all relief goods items
     * @return JsonArray of all items
     */
    public JsonArray getAllItems() throws IOException {
        return supabase.select(TABLE_NAME, "*", null);
    }
    
    /**
     * Get item by ID
     * @param id Item ID
     * @return JsonArray with single item (or empty if not found)
     */
    public JsonArray getItemById(int id) throws IOException {
        return supabase.select(TABLE_NAME, "*", "id=eq." + id);
    }
    
    /**
     * Search items by name
     * @param itemName Item name to search (case-insensitive)
     * @return JsonArray of matching items
     */
    public JsonArray searchByName(String itemName) throws IOException {
        return supabase.select(TABLE_NAME, "*", "item_name=ilike.*" + itemName + "*");
    }
    
    /**
     * Get items with low quantity (less than specified amount)
     * @param threshold Quantity threshold
     * @return JsonArray of items below threshold
     */
    public JsonArray getLowStockItems(int threshold) throws IOException {
        return supabase.select(TABLE_NAME, "*", "quantity=lt." + threshold);
    }
    
    /**
     * Add new relief goods item
     * @param itemName Name of the item
     * @param quantity Quantity
     * @return JsonArray with inserted item
     */
    public JsonArray addItem(String itemName, int quantity) throws IOException {
        JsonObject newItem = new JsonObject();
        newItem.addProperty("item_name", itemName);
        newItem.addProperty("quantity", quantity);
        newItem.addProperty("date_added", LocalDate.now().toString());
        
        return supabase.insert(TABLE_NAME, newItem);
    }
    
    /**
     * Update item quantity
     * @param id Item ID
     * @param newQuantity New quantity value
     * @return JsonArray with updated item
     */
    public JsonArray updateQuantity(int id, int newQuantity) throws IOException {
        if (newQuantity <= 0) {
            deleteItem(id);
            return new JsonArray();
        }
        JsonObject updateData = new JsonObject();
        updateData.addProperty("quantity", newQuantity);
        
        return supabase.update(TABLE_NAME, "id=eq." + id, updateData);
    }
    
    /**
     * Update item name
     * @param id Item ID
     * @param newName New item name
     * @return JsonArray with updated item
     */
    public JsonArray updateItemName(int id, String newName) throws IOException {
        JsonObject updateData = new JsonObject();
        updateData.addProperty("item_name", newName);
        
        return supabase.update(TABLE_NAME, "id=eq." + id, updateData);
    }
    
    /**
     * Update entire item
     * @param id Item ID
     * @param itemName New item name
     * @param quantity New quantity
     * @return JsonArray with updated item
     */
    public JsonArray updateItem(int id, String itemName, int quantity) throws IOException {
        if (quantity <= 0) {
            deleteItem(id);
            return new JsonArray();
        }
        JsonObject updateData = new JsonObject();
        updateData.addProperty("item_name", itemName);
        updateData.addProperty("quantity", quantity);
        
        return supabase.update(TABLE_NAME, "id=eq." + id, updateData);
    }
    
    /**
     * Delete item by ID
     * @param id Item ID
     * @return true if successful
     */
    public boolean deleteItem(int id) throws IOException {
        return supabase.delete(TABLE_NAME, "id=eq." + id);
    }
    
    /**
     * Increase item quantity (add stock)
     * @param id Item ID
     * @param amount Amount to add
     * @return JsonArray with updated item
     */
    public JsonArray addStock(int id, int amount) throws IOException {
        // First get current quantity
        JsonArray current = getItemById(id);
        if (current.size() == 0) {
            throw new IOException("Item not found with id: " + id);
        }
        
        JsonObject item = current.get(0).getAsJsonObject();
        int currentQuantity = item.get("quantity").getAsInt();
        int newQuantity = currentQuantity + amount;
        
        return updateQuantity(id, newQuantity);
    }
    
    /**
     * Decrease item quantity (remove stock)
     * @param id Item ID
     * @param amount Amount to remove
     * @return JsonArray with updated item
     */
    public JsonArray removeStock(int id, int amount) throws IOException {
        // First get current quantity
        JsonArray current = getItemById(id);
        if (current.size() == 0) {
            throw new IOException("Item not found with id: " + id);
        }
        
        JsonObject item = current.get(0).getAsJsonObject();
        int currentQuantity = item.get("quantity").getAsInt();
        int newQuantity = Math.max(0, currentQuantity - amount); // Don't go below 0
        
        return updateQuantity(id, newQuantity);
    }
    
    /**
     * Get total count of all items
     * @return Total number of different items
     */
    public int getTotalItemCount() throws IOException {
        JsonArray items = getAllItems();
        return items.size();
    }
    
    /**
     * Get total quantity of all items combined
     * @return Sum of all quantities
     */
    public int getTotalQuantity() throws IOException {
        JsonArray items = getAllItems();
        int total = 0;
        
        for (int i = 0; i < items.size(); i++) {
            JsonObject item = items.get(i).getAsJsonObject();
            total += item.get("quantity").getAsInt();
        }
        
        return total;
    }
}

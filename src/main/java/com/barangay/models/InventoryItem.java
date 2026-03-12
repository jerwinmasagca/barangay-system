package com.barangay.models;

import com.google.gson.JsonObject;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Model class representing an Inventory Item
 * Maps to the 'inventory' table in the database
 */
public class InventoryItem {
    
    private Long itemId;
    private String itemName;
    private Integer quantityOnHand;
    private String unit;
    private Integer criticalLevel;
    private LocalDateTime lastUpdated;
    private String status;
    private Long donationReferenceId;
    private LocalDateTime expiryDate;
    private String itemDescription;
    
    // Default constructor
    public InventoryItem() {
        this.quantityOnHand = 0;
        this.criticalLevel = 10;
        this.status = "Pending";
    }
    
    // Constructor with essential fields
    public InventoryItem(String itemName, Integer quantityOnHand, String unit) {
        this();
        this.itemName = itemName;
        this.quantityOnHand = quantityOnHand;
        this.unit = unit;
    }
    
    // Full constructor
    public InventoryItem(Long itemId, String itemName, Integer quantityOnHand, 
                        String unit, Integer criticalLevel, LocalDateTime lastUpdated, 
                        String status, Long donationReferenceId, LocalDateTime expiryDate) {
        this.itemId = itemId;
        this.itemName = itemName;
        this.quantityOnHand = quantityOnHand;
        this.unit = unit;
        this.criticalLevel = criticalLevel;
        this.lastUpdated = lastUpdated;
        this.status = status;
        this.donationReferenceId = donationReferenceId;
        this.expiryDate = expiryDate;
    }

    public InventoryItem(Long itemId, String itemName, Integer quantityOnHand, 
                        String unit, Integer criticalLevel, LocalDateTime lastUpdated, 
                        String status, Long donationReferenceId, LocalDateTime expiryDate, String itemDescription) {
        this(itemId, itemName, quantityOnHand, unit, criticalLevel, lastUpdated, status, donationReferenceId, expiryDate);
        this.itemDescription = itemDescription;
    }
    
    /**
     * Create InventoryItem from JsonObject
     * @param json JsonObject from database
     * @return InventoryItem instance
     */
    public static InventoryItem fromJson(JsonObject json) {
        InventoryItem item = new InventoryItem();
        
        if (json.has("item_id") && !json.get("item_id").isJsonNull()) {
            item.setItemId(json.get("item_id").getAsLong());
        }
        
        if (json.has("item_name") && !json.get("item_name").isJsonNull()) {
            item.setItemName(json.get("item_name").getAsString());
        }
        
        if (json.has("quantity_on_hand") && !json.get("quantity_on_hand").isJsonNull()) {
            item.setQuantityOnHand(json.get("quantity_on_hand").getAsInt());
        }
        
        if (json.has("unit") && !json.get("unit").isJsonNull()) {
            item.setUnit(json.get("unit").getAsString());
        }
        
        if (json.has("critical_level") && !json.get("critical_level").isJsonNull()) {
            item.setCriticalLevel(json.get("critical_level").getAsInt());
        }
        
        if (json.has("last_updated") && !json.get("last_updated").isJsonNull()) {
            String dateStr = json.get("last_updated").getAsString();
            try {
                item.setLastUpdated(LocalDateTime.parse(dateStr, DateTimeFormatter.ISO_DATE_TIME));
            } catch (Exception e) {
                // If parsing fails, leave as null
            }
        }
        
        if (json.has("status") && !json.get("status").isJsonNull()) {
            item.setStatus(json.get("status").getAsString());
        }
        
        if (json.has("donation_reference_id") && !json.get("donation_reference_id").isJsonNull()) {
            item.setDonationReferenceId(json.get("donation_reference_id").getAsLong());
        }

        if (json.has("expiry_date") && !json.get("expiry_date").isJsonNull()) {
            String dateStr = json.get("expiry_date").getAsString();
            try {
                // Handle both ISO Date and ISO DateTime if needed
                if (dateStr.length() == 10) {
                    item.setExpiryDate(java.time.LocalDate.parse(dateStr).atStartOfDay());
                } else {
                    item.setExpiryDate(LocalDateTime.parse(dateStr, DateTimeFormatter.ISO_DATE_TIME));
                }
            } catch (Exception e) {}
        }

        // Handle joined donation description
        if (json.has("donations") && json.get("donations").isJsonObject()) {
            JsonObject donations = json.getAsJsonObject("donations");
            if (donations.has("item_description") && !donations.get("item_description").isJsonNull()) {
                item.setItemDescription(donations.get("item_description").getAsString());
            }
        }
        
        return item;
    }
    
    /**
     * Convert InventoryItem to JsonObject
     * @return JsonObject representation
     */
    public JsonObject toJson() {
        JsonObject json = new JsonObject();
        
        if (itemId != null) {
            json.addProperty("item_id", itemId);
        }
        
        if (itemName != null) {
            json.addProperty("item_name", itemName);
        }
        
        if (quantityOnHand != null) {
            json.addProperty("quantity_on_hand", quantityOnHand);
        }
        
        if (unit != null) {
            json.addProperty("unit", unit);
        }
        
        if (criticalLevel != null) {
            json.addProperty("critical_level", criticalLevel);
        }
        
        if (status != null) {
            json.addProperty("status", status);
        }
        
        if (donationReferenceId != null) {
            json.addProperty("donation_reference_id", donationReferenceId);
        }

        if (expiryDate != null) {
            json.addProperty("expiry_date", expiryDate.format(DateTimeFormatter.ISO_DATE_TIME));
        }

        if (itemDescription != null) {
            JsonObject don = new JsonObject();
            don.addProperty("item_description", itemDescription);
            json.add("donations", don);
        }
        
        return json;
    }
    
    /**
     * Check if item is at critical stock level
     * @return true if quantity is at or below critical level
     */
    public boolean isCritical() {
        return quantityOnHand != null && quantityOnHand == 0;
    }
    
    /**
     * Check if item is low on stock
     * @return true if quantity is below critical level but not zero
     */
    public boolean isLowStock() {
        return quantityOnHand != null && criticalLevel != null 
            && quantityOnHand > 0 && quantityOnHand < criticalLevel;
    }
    
    /**
     * Check if item is stable
     * @return true if quantity is above critical level
     */
    public boolean isStable() {
        return quantityOnHand != null && criticalLevel != null && quantityOnHand >= criticalLevel;
    }
    
    /**
     * Get appropriate status based on quantity
     * @return Status string ("Critical", "Low Stock", or "Stable")
     */
    public String getAutoStatus() {
        if (quantityOnHand == null || quantityOnHand == 0) {
            return "Critical";
        } else if (isExpired()) {
            return "Expired";
        } else if (isLowStock()) {
            return "Low";
        } else {
            return "Stable";
        }
    }

    public boolean isExpired() {
        return expiryDate != null && expiryDate.isBefore(LocalDateTime.now());
    }
    
    // Getters and Setters
    
    public Long getItemId() {
        return itemId;
    }
    
    public void setItemId(Long itemId) {
        this.itemId = itemId;
    }
    
    public String getItemName() {
        return itemName;
    }
    
    public void setItemName(String itemName) {
        this.itemName = itemName;
    }
    
    public Integer getQuantityOnHand() {
        return quantityOnHand;
    }
    
    public void setQuantityOnHand(Integer quantityOnHand) {
        this.quantityOnHand = quantityOnHand;
    }
    
    public String getUnit() {
        return unit;
    }
    
    public void setUnit(String unit) {
        this.unit = unit;
    }
    
    public Integer getCriticalLevel() {
        return criticalLevel;
    }
    
    public void setCriticalLevel(Integer criticalLevel) {
        this.criticalLevel = criticalLevel;
    }
    
    public LocalDateTime getLastUpdated() {
        return lastUpdated;
    }
    
    public void setLastUpdated(LocalDateTime lastUpdated) {
        this.lastUpdated = lastUpdated;
    }
    
    public String getStatus() {
        return status;
    }
    
    public void setStatus(String status) {
        this.status = status;
    }
    
    public Long getDonationReferenceId() {
        return donationReferenceId;
    }
    
    public void setDonationReferenceId(Long donationReferenceId) {
        this.donationReferenceId = donationReferenceId;
    }

    public LocalDateTime getExpiryDate() {
        return expiryDate;
    }

    public void setExpiryDate(LocalDateTime expiryDate) {
        this.expiryDate = expiryDate;
    }

    public String getItemDescription() {
        return itemDescription;
    }

    public void setItemDescription(String itemDescription) {
        this.itemDescription = itemDescription;
    }
    
    @Override
    public String toString() {
        return "InventoryItem{" +
                "itemId=" + itemId +
                ", itemName='" + itemName + '\'' +
                ", quantityOnHand=" + quantityOnHand +
                ", unit='" + unit + '\'' +
                ", criticalLevel=" + criticalLevel +
                ", lastUpdated=" + lastUpdated +
                ", status='" + status + '\'' +
                ", donationReferenceId=" + donationReferenceId +
                '}';
    }
}

package com.barangay.models;

import com.google.gson.JsonObject;

/**
 * Model class representing a Donation Item
 */
public class DonationItem {
    private Long id;
    private Long donationId;
    private String itemName;
    private Integer quantity;
    private String unit;

    public DonationItem() {}

    public static DonationItem fromJson(JsonObject json) {
        DonationItem item = new DonationItem();
        if (json.has("id") && !json.get("id").isJsonNull()) {
            item.setId(json.get("id").getAsLong());
        }
        if (json.has("donation_id") && !json.get("donation_id").isJsonNull()) {
            item.setDonationId(json.get("donation_id").getAsLong());
        }
        if (json.has("item_name") && !json.get("item_name").isJsonNull()) {
            item.setItemName(json.get("item_name").getAsString());
        }
        if (json.has("quantity") && !json.get("quantity").isJsonNull()) {
            item.setQuantity(json.get("quantity").getAsInt());
        }
        if (json.has("unit") && !json.get("unit").isJsonNull()) {
            item.setUnit(json.get("unit").getAsString());
        }
        return item;
    }

    public JsonObject toJson() {
        JsonObject json = new JsonObject();
        if (id != null) json.addProperty("id", id);
        if (donationId != null) json.addProperty("donation_id", donationId);
        if (itemName != null) json.addProperty("item_name", itemName);
        if (quantity != null) json.addProperty("quantity", quantity);
        if (unit != null) json.addProperty("unit", unit);
        return json;
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getDonationId() { return donationId; }
    public void setDonationId(Long donationId) { this.donationId = donationId; }
    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }
    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }
    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }
}

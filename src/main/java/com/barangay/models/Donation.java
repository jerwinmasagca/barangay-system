package com.barangay.models;

import com.google.gson.JsonObject;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Model class representing a Donation
 */
public class Donation {
    private Long donationId;
    private String donorId; // UUID
    private String type;
    private Double amount;
    private String itemDescription;
    private String proofImageUrl;
    private String status;
    private String adminNotes;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Boolean isAnonymous;
    private String referenceNumber;

    public Donation() {}

    public static Donation fromJson(JsonObject json) {
        Donation donation = new Donation();
        if (json.has("donation_id") && !json.get("donation_id").isJsonNull()) {
            donation.setDonationId(json.get("donation_id").getAsLong());
        }
        if (json.has("donor_id") && !json.get("donor_id").isJsonNull()) {
            donation.setDonorId(json.get("donor_id").getAsString());
        }
        if (json.has("type") && !json.get("type").isJsonNull()) {
            donation.setType(json.get("type").getAsString());
        }
        if (json.has("amount") && !json.get("amount").isJsonNull()) {
            donation.setAmount(json.get("amount").getAsDouble());
        }
        if (json.has("item_description") && !json.get("item_description").isJsonNull()) {
            donation.setItemDescription(json.get("item_description").getAsString());
        }
        if (json.has("proof_image_url") && !json.get("proof_image_url").isJsonNull()) {
            donation.setProofImageUrl(json.get("proof_image_url").getAsString());
        }
        if (json.has("status") && !json.get("status").isJsonNull()) {
            donation.setStatus(json.get("status").getAsString());
        }
        if (json.has("admin_notes") && !json.get("admin_notes").isJsonNull()) {
            donation.setAdminNotes(json.get("admin_notes").getAsString());
        }
        if (json.has("created_at") && !json.get("created_at").isJsonNull()) {
            String dateStr = json.get("created_at").getAsString();
            try {
                // Supabase returns timestamps with T and often Z or timezone offsets
                donation.setCreatedAt(LocalDateTime.parse(dateStr.substring(0, 19), DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss")));
            } catch (Exception e) {
                // Fallback or ignore
            }
        }
        if (json.has("updated_at") && !json.get("updated_at").isJsonNull()) {
            String dateStr = json.get("updated_at").getAsString();
            try {
                donation.setUpdatedAt(LocalDateTime.parse(dateStr.substring(0, 19), DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss")));
            } catch (Exception e) {}
        }
        if (json.has("is_anonymous") && !json.get("is_anonymous").isJsonNull()) {
            donation.setIsAnonymous(json.get("is_anonymous").getAsBoolean());
        }
        if (json.has("reference_number") && !json.get("reference_number").isJsonNull()) {
            donation.setReferenceNumber(json.get("reference_number").getAsString());
        }
        return donation;
    }

    public JsonObject toJson() {
        JsonObject json = new JsonObject();
        if (donationId != null) json.addProperty("donation_id", donationId);
        if (donorId != null) json.addProperty("donor_id", donorId);
        if (type != null) json.addProperty("type", type);
        if (amount != null) json.addProperty("amount", amount);
        if (itemDescription != null) json.addProperty("item_description", itemDescription);
        if (proofImageUrl != null) json.addProperty("proof_image_url", proofImageUrl);
        if (status != null) json.addProperty("status", status);
        if (adminNotes != null) json.addProperty("admin_notes", adminNotes);
        if (isAnonymous != null) json.addProperty("is_anonymous", isAnonymous);
        if (updatedAt != null) json.addProperty("updated_at", updatedAt.toString());
        if (referenceNumber != null) json.addProperty("reference_number", referenceNumber);
        return json;
    }

    // Getters and Setters
    public Long getDonationId() { return donationId; }
    public void setDonationId(Long donationId) { this.donationId = donationId; }
    public String getDonorId() { return donorId; }
    public void setDonorId(String donorId) { this.donorId = donorId; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public Double getAmount() { return amount; }
    public void setAmount(Double amount) { this.amount = amount; }
    public String getItemDescription() { return itemDescription; }
    public void setItemDescription(String itemDescription) { this.itemDescription = itemDescription; }
    public String getProofImageUrl() { return proofImageUrl; }
    public void setProofImageUrl(String proofImageUrl) { this.proofImageUrl = proofImageUrl; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getAdminNotes() { return adminNotes; }
    public void setAdminNotes(String adminNotes) { this.adminNotes = adminNotes; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public Boolean getIsAnonymous() { return isAnonymous; }
    public void setIsAnonymous(Boolean isAnonymous) { this.isAnonymous = isAnonymous; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public String getReferenceNumber() { return referenceNumber; }
    public void setReferenceNumber(String referenceNumber) { this.referenceNumber = referenceNumber; }
}

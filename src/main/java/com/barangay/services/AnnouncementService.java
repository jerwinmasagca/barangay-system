package com.barangay.services;

import com.barangay.utils.SupabaseClient;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.IOException;

/**
 * Service class for managing announcements, bookmarks, and post likes
 */
public class AnnouncementService {
    private static AnnouncementService instance;
    private SupabaseClient supabaseClient;
    
    private AnnouncementService() {
        try {
            this.supabaseClient = SupabaseClient.getInstance();
        } catch (Exception e) {
            System.err.println("Failed to initialize SupabaseClient: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    public static synchronized AnnouncementService getInstance() {
        if (instance == null) {
            instance = new AnnouncementService();
        }
        return instance;
    }
    
    // Create a new announcement
    public JsonObject createAnnouncement(String title, String body, String imageUrl, 
                                        String author, String type, Long linkedDriveId, 
                                        String affectedStreet, Integer familiesAffected,
                                        String eventDate, String eventTime, String location,
                                        Double latitude, Double longitude, String status) throws IOException {
        JsonObject announcementData = new JsonObject();
        announcementData.addProperty("title", title);
        announcementData.addProperty("body", body);
        if (imageUrl != null) {
            announcementData.addProperty("image_url", imageUrl);
        }
        announcementData.addProperty("author", author);
        announcementData.addProperty("type", type);
        if (linkedDriveId != null) {
            announcementData.addProperty("linked_drive_id", linkedDriveId);
        }
        if (affectedStreet != null) {
            announcementData.addProperty("affected_street", affectedStreet);
        }
        if (familiesAffected != null) {
            announcementData.addProperty("families_affected", familiesAffected);
        }
        if (eventDate != null) {
            announcementData.addProperty("event_date", eventDate);
        }
        if (eventTime != null) {
            announcementData.addProperty("event_time", eventTime);
        }
        if (location != null) {
            announcementData.addProperty("location", location);
        }
        if (latitude != null) {
            announcementData.addProperty("latitude", latitude);
        }
        if (longitude != null) {
            announcementData.addProperty("longitude", longitude);
        }
        
        // Use provided status or default to Pending
        announcementData.addProperty("status", status != null ? status : "Pending");
        
        JsonArray result = supabaseClient.insert("announcements", announcementData);
        if (result != null && result.size() > 0) {
            return result.get(0).getAsJsonObject();
        }
        return null;
    }
    
    // Get all announcements
    public JsonArray getAllAnnouncements() throws IOException {
        return supabaseClient.select("announcements", "*", "order=created_at.desc");
    }
    
    // Get announcement by ID
    public JsonObject getAnnouncementById(long postId) throws IOException {
        JsonArray result = supabaseClient.select("announcements", "*", "post_id=eq." + postId);
        if (result.size() > 0) {
            return result.get(0).getAsJsonObject();
        }
        return null;
    }
    
    // Get announcements by type
    public JsonArray getAnnouncementsByType(String type) throws IOException {
        return supabaseClient.select("announcements", "*", "type=eq." + type + "&order=created_at.desc");
    }

    // Get announcements by type pattern (using ilike)
    public JsonArray getAnnouncementsByTypeLike(String pattern) throws IOException {
        return supabaseClient.select("announcements", "*", "type=ilike.*" + pattern + "*&order=created_at.desc");
    }
    
    // Update announcement
    public void updateAnnouncement(long postId, JsonObject updateData) throws IOException {
        supabaseClient.update("announcements", "post_id=eq." + postId, updateData);
    }
    
    // Delete announcement
    public void deleteAnnouncement(long postId) throws IOException {
        supabaseClient.delete("announcements", "post_id=eq." + postId);
    }
    
    // Increment like count
    public void incrementLikeCount(long postId) throws IOException {
        JsonObject announcement = getAnnouncementById(postId);
        if (announcement != null) {
            int currentLikes = announcement.has("like_count") ? announcement.get("like_count").getAsInt() : 0;
            JsonObject updateData = new JsonObject();
            updateData.addProperty("like_count", currentLikes + 1);
            updateAnnouncement(postId, updateData);
        }
    }
    
    // Decrement like count
    public void decrementLikeCount(long postId) throws IOException {
        JsonObject announcement = getAnnouncementById(postId);
        if (announcement != null) {
            int currentLikes = announcement.has("like_count") ? announcement.get("like_count").getAsInt() : 0;
            JsonObject updateData = new JsonObject();
            updateData.addProperty("like_count", Math.max(0, currentLikes - 1));
            updateAnnouncement(postId, updateData);
        }
    }

    // Upload announcement image and return public URL
    public String uploadAnnouncementImage(java.io.File file) throws IOException {
        String filename = System.currentTimeMillis() + "_" + file.getName();
        // Changed bucket from "announcements" to "images" to match your dashboard
        return supabaseClient.uploadFile("images", filename, file);
    }
    
    // Get announcement by linked drive ID
    public JsonArray getAnnouncementsByDriveId(long driveId) throws IOException {
        return supabaseClient.select("announcements", "*", "linked_drive_id=eq." + driveId);
    }
}

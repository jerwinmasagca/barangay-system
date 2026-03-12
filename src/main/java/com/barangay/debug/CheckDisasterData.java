package com.barangay.debug;

import com.barangay.services.AnnouncementService;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

public class CheckDisasterData {
    public static void main(String[] args) {
        try {
            System.out.println("--- DISASTER DATA AUDIT ---");
            JsonArray announcements = AnnouncementService.getInstance().getAllAnnouncements();
            System.out.println("Total Announcements: " + announcements.size());
            
            for (JsonElement el : announcements) {
                JsonObject ann = el.getAsJsonObject();
                String type = ann.has("type") ? ann.get("type").getAsString() : "N/A";
                String status = ann.has("status") ? ann.get("status").getAsString() : "N/A";
                String street = ann.has("affected_street") ? ann.get("affected_street").getAsString() : "N/A";
                int families = ann.has("families_affected") && !ann.get("families_affected").isJsonNull() 
                               ? ann.get("families_affected").getAsInt() : -1;
                
                System.out.println(String.format("ID: %s | Type: %s | Status: %s | Street: %s | Families: %d", 
                    ann.get("post_id"), type, status, street, families));
            }
            System.out.println("--- END AUDIT ---");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}

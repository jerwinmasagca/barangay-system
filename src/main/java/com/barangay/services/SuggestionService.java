package com.barangay.services;

import com.barangay.utils.SupabaseClient;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.IOException;

/**
 * Service class for managing resident suggestions
 */
public class SuggestionService {
    private static SuggestionService instance;
    private SupabaseClient supabaseClient;
    
    private SuggestionService() {
        try {
            this.supabaseClient = SupabaseClient.getInstance();
        } catch (Exception e) {
            System.err.println("Failed to initialize SupabaseClient: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    public static synchronized SuggestionService getInstance() {
        if (instance == null) {
            instance = new SuggestionService();
        }
        return instance;
    }
    
    // Get all suggestions with profile information
    public JsonArray getAllSuggestions() throws IOException {
        try {
            // Try automatic join first
            return supabaseClient.select("suggestions", "*, profiles!user_id(full_name, email)", "order=created_at.desc");
        } catch (Exception e) {
            // Manual fallback join if database relationship is missing
            JsonArray suggestions = supabaseClient.select("suggestions", "*", "order=created_at.desc");
            return enrichWithProfiles(suggestions);
        }
    }
    
    // Get recent suggestions (limit)
    public JsonArray getRecentSuggestions(int limit) throws IOException {
        try {
            return supabaseClient.select("suggestions", "*, profiles!user_id(full_name, email)", 
                                        "order=created_at.desc&limit=" + limit);
        } catch (Exception e) {
            JsonArray suggestions = supabaseClient.select("suggestions", "*", "order=created_at.desc&limit=" + limit);
            return enrichWithProfiles(suggestions);
        }
    }
    
    // Helper to manually join profiles when PostgREST join fails
    private JsonArray enrichWithProfiles(JsonArray suggestions) {
        for (int i = 0; i < suggestions.size(); i++) {
            JsonObject suggestion = suggestions.get(i).getAsJsonObject();
            if (suggestion.has("user_id") && !suggestion.get("user_id").isJsonNull()) {
                String userId = suggestion.get("user_id").getAsString();
                try {
                    // Fetch profile for this user
                    JsonArray profiles = supabaseClient.select("profiles", "full_name, email", "id=eq." + userId);
                    if (profiles.size() > 0) {
                        suggestion.add("profiles", profiles.get(0));
                    }
                } catch (Exception e) {
                    // Ignore enrichment errors
                }
            }
        }
        return suggestions;
    }
    
    // Get suggestion by ID
    public JsonObject getSuggestionById(long suggestionId) throws IOException {
        JsonArray result = supabaseClient.select("suggestions", "*, profiles(full_name, email)", 
                                                "suggestion_id=eq." + suggestionId);
        if (result.size() > 0) {
            return result.get(0).getAsJsonObject();
        }
        return null;
    }
    
    // Create a new suggestion
    public JsonObject createSuggestion(String userId, String message) throws IOException {
        JsonObject suggestionData = new JsonObject();
        suggestionData.addProperty("user_id", userId);
        suggestionData.addProperty("message", message);
        
        JsonArray result = supabaseClient.insert("suggestions", suggestionData);
        if (result != null && result.size() > 0) {
            return result.get(0).getAsJsonObject();
        }
        return null;
    }
    
    // Delete suggestion
    public void deleteSuggestion(long suggestionId) throws IOException {
        supabaseClient.delete("suggestions", "suggestion_id=eq." + suggestionId);
    }
}

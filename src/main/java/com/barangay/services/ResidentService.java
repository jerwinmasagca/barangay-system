package com.barangay.services;

import com.barangay.utils.SupabaseClient;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.IOException;

/**
 * Service class for managing residents and household members
 */
public class ResidentService {
    private static ResidentService instance;
    private final SupabaseClient supabase;
    private final String HOUSEHOLD_TABLE = "household_members";
    private final String PROFILES_TABLE = "profiles";

    private ResidentService() {
        this.supabase = SupabaseClient.getInstance();
    }

    public static synchronized ResidentService getInstance() {
        if (instance == null) {
            instance = new ResidentService();
        }
        return instance;
    }

    /**
     * Get all household heads from profiles table
     */
    public JsonArray getAllHeads() throws IOException {
        // We filter by Approved status. We exclude staff if possible, but mainly we want all approved accounts 
        // that are considered residents. Some might not have the 'type' field set correctly yet.
        return supabase.select(PROFILES_TABLE, "id,full_name,household_id,contact_number,house_number,street,barangay,city,current_evacuation_center,created_at", "account_status=eq.Approved&type=neq.staff&order=full_name.asc");
    }

    /**
     * Get all profile contacts for mapping (unfiltered)
     */
    public JsonArray getProfileContacts() throws IOException {
        return supabase.select(PROFILES_TABLE, "id,contact_number", "");
    }

    /**
     * Get all family members from household_members table
     */
    public JsonArray getAllMembers() throws IOException {
        return supabase.select(HOUSEHOLD_TABLE, "*", "order=full_name.asc");
    }

    /**
     * Search heads by name
     */
    public JsonArray searchHeads(String query) throws IOException {
        return supabase.select(PROFILES_TABLE, "id,full_name,household_id,contact_number", "account_status=eq.Approved&type=neq.staff&full_name=ilike.*" + query + "*&order=full_name.asc");
    }

    /**
     * Search members by name
     */
    public JsonArray searchMembers(String query) throws IOException {
        return supabase.select(HOUSEHOLD_TABLE, "*", "full_name=ilike.*" + query + "*&order=full_name.asc");
    }

    /**
     * Get family members by head_id
     */
    public JsonArray getMembersByHeadId(String headId) throws IOException {
        return supabase.select(HOUSEHOLD_TABLE, "*", "head_id=eq." + headId + "&order=full_name.asc");
    }

    /**
     * Get residents by household_id
     */
    public JsonArray getResidentsByHousehold(String householdId) throws IOException {
        return supabase.select(HOUSEHOLD_TABLE, "*", "household_id=eq." + householdId + "&order=full_name.asc");
    }

    /**
     * Add a new resident to household_members
     */
    public JsonArray addMember(JsonObject data) throws IOException {
        return supabase.insert(HOUSEHOLD_TABLE, data);
    }

    /**
     * Update an existing resident
     */
    public JsonArray updateResident(String memberId, JsonObject data) throws IOException {
        return supabase.update(HOUSEHOLD_TABLE, "member_id=eq." + memberId, data);
    }

    /**
     * Delete a resident
     */
    public boolean deleteResident(String memberId) throws IOException {
        return supabase.delete(HOUSEHOLD_TABLE, "member_id=eq." + memberId);
    }

    /**
     * Update a profile in the profiles table (e.g., for address updates)
     */
    public JsonArray updateProfile(String profileId, JsonObject data) throws IOException {
        return supabase.update(PROFILES_TABLE, "id=eq." + profileId, data);
    }
}

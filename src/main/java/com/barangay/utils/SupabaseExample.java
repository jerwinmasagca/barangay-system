package com.barangay.utils;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

/**
 * Example usage of SupabaseClient
 * Demonstrates how to perform CRUD operations with Supabase REST API
 */
public class SupabaseExample {
    
    public static void main(String[] args) {
        try {
            // Get Supabase client instance
            SupabaseClient supabase = SupabaseClient.getInstance();
            
            // Test connection
            System.out.println("Testing Supabase connection...");
            if (supabase.testConnection()) {
                System.out.println("✅ Connected to Supabase successfully!");
            } else {
                System.out.println("❌ Failed to connect to Supabase");
                return;
            }
            
            // Example 1: SELECT - Fetch all records from a table
            System.out.println("\n--- Example 1: SELECT all records ---");
            try {
                JsonArray users = supabase.select("users", "*", null);
                System.out.println("Users: " + users.toString());
            } catch (Exception e) {
                System.out.println("Note: 'users' table might not exist yet");
            }
            
            // Example 2: SELECT with filter - Fetch specific record
            System.out.println("\n--- Example 2: SELECT with filter ---");
            try {
                JsonArray filteredUsers = supabase.select("users", "*", "id=eq.1");
                System.out.println("User with id=1: " + filteredUsers.toString());
            } catch (Exception e) {
                System.out.println("Note: Filter query failed - " + e.getMessage());
            }
            
            // Example 3: INSERT - Add new record
            System.out.println("\n--- Example 3: INSERT new record ---");
            try {
                JsonObject newUser = new JsonObject();
                newUser.addProperty("name", "John Doe");
                newUser.addProperty("email", "john@example.com");
                newUser.addProperty("role", "resident");
                
                JsonArray inserted = supabase.insert("users", newUser);
                System.out.println("Inserted user: " + inserted.toString());
            } catch (Exception e) {
                System.out.println("Insert failed: " + e.getMessage());
            }
            
            // Example 4: UPDATE - Modify existing record
            System.out.println("\n--- Example 4: UPDATE record ---");
            try {
                JsonObject updateData = new JsonObject();
                updateData.addProperty("name", "John Updated");
                
                JsonArray updated = supabase.update("users", "id=eq.1", updateData);
                System.out.println("Updated user: " + updated.toString());
            } catch (Exception e) {
                System.out.println("Update failed: " + e.getMessage());
            }
            
            // Example 5: DELETE - Remove record
            System.out.println("\n--- Example 5: DELETE record ---");
            try {
                boolean deleted = supabase.delete("users", "id=eq.999");
                System.out.println("Delete successful: " + deleted);
            } catch (Exception e) {
                System.out.println("Delete failed: " + e.getMessage());
            }
            
            System.out.println("\n✅ All examples completed!");
            
        } catch (Exception e) {
            System.err.println("❌ Error: " + e.getMessage());
            e.printStackTrace();
        }
    }
}

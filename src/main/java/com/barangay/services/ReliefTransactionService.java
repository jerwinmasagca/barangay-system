package com.barangay.services;

import com.barangay.utils.SupabaseClient;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.IOException;

/**
 * Service class for managing relief goods distribution transactions
 */
public class ReliefTransactionService {
    private static ReliefTransactionService instance;
    private SupabaseClient supabaseClient;
    
    private ReliefTransactionService() {
        try {
            this.supabaseClient = SupabaseClient.getInstance();
        } catch (Exception e) {
            System.err.println("Failed to initialize SupabaseClient: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    public static synchronized ReliefTransactionService getInstance() {
        if (instance == null) {
            instance = new ReliefTransactionService();
        }
        return instance;
    }
    
    // Create a new relief transaction
    public JsonObject createTransaction(String recipientId, String proxyName, String batchName,
                                       String itemsReceived, String facilitatorId) throws IOException {
        JsonObject transactionData = new JsonObject();
        transactionData.addProperty("recipient_id", recipientId);
        if (proxyName != null && !proxyName.isEmpty()) {
            transactionData.addProperty("proxy_name", proxyName);
        }
        if (batchName != null && !batchName.isEmpty()) {
            transactionData.addProperty("batch_name", batchName);
        }
        transactionData.addProperty("items_received", itemsReceived);
        if (facilitatorId != null && !facilitatorId.isEmpty()) {
            transactionData.addProperty("facilitator_id", facilitatorId);
        }
        
        JsonArray result = supabaseClient.insert("relief_transactions", transactionData);
        if (result != null && result.size() > 0) {
            return result.get(0).getAsJsonObject();
        }
        return null;
    }
    
    // Get all transactions with recipient profile information
    public JsonArray getAllTransactions() throws IOException {
        return supabaseClient.select("relief_transactions", "*, profiles(full_name, household_id, contact_number)", 
                                    "order=date_claimed.desc");
    }
    
    // Get transactions by date range
    public JsonArray getTransactionsByDateRange(String startDate, String endDate) throws IOException {
        String filter = "date_claimed=gte." + startDate + "&date_claimed=lte." + endDate + "&order=date_claimed.desc";
        return supabaseClient.select("relief_transactions", "*, profiles(full_name, household_id, contact_number)", filter);
    }
    
    // Get transactions by recipient
    public JsonArray getTransactionsByRecipient(String recipientId) throws IOException {
        return supabaseClient.select("relief_transactions", "*, profiles(full_name, household_id, contact_number)", 
                                    "recipient_id=eq." + recipientId + "&order=date_claimed.desc");
    }
    
    // Get transaction by ID
    public JsonObject getTransactionById(String transId) throws IOException {
        JsonArray result = supabaseClient.select("relief_transactions", "*, profiles(full_name, household_id, contact_number)", 
                                                "trans_id=eq." + transId);
        if (result.size() > 0) {
            return result.get(0).getAsJsonObject();
        }
        return null;
    }
    
    // Get transactions by batch name
    public JsonArray getTransactionsByBatch(String batchName) throws IOException {
        return supabaseClient.select("relief_transactions", "*, profiles(full_name, household_id, contact_number)", 
                                    "batch_name=eq." + batchName + "&order=date_claimed.desc");
    }
}

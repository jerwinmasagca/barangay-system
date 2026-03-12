package com.barangay.utils;
import com.google.gson.JsonArray;
import java.io.IOException;

public class DataCheck {
    public static void main(String[] args) {
        SupabaseClient client = SupabaseClient.getInstance();
        try {
            System.out.println("Relief Transactions: " + client.select("relief_transactions", "*", null).size());
            System.out.println("Profiles with login: " + client.select("profiles", "*", "last_sign_in_at=not.is.null").size());
            System.out.println("Approved Inventory Items: " + client.select("inventory", "*", "status=eq.Approved").size());
            
            JsonArray inv = client.select("inventory", "quantity_on_hand", "status=eq.Approved");
            int total = 0;
            for (int i=0; i<inv.size(); i++) {
                total += inv.get(i).getAsJsonObject().get("quantity_on_hand").getAsInt();
            }
            System.out.println("Total Quantity on Hand (Approved): " + total);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}

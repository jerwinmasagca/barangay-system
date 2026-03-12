package com.barangay;

import com.barangay.services.DonationService;
import com.google.gson.JsonArray;
import com.google.gson.GsonBuilder;

public class CheckDonationKeys {
    public static void main(String[] args) {
        try {
            DonationService service = DonationService.getInstance();
            System.out.println("--- Pending Items ---");
            JsonArray pendingItems = service.getDonationItemsByStatus("Pending");
            if (pendingItems.size() > 0) {
                System.out.println(new GsonBuilder().setPrettyPrinting().create().toJson(pendingItems.get(0)));
            } else {
                System.out.println("No pending items found.");
            }
            
            System.out.println("\n--- Pending Donations ---");
            JsonArray pendingDonations = service.getDonationsByStatus("Pending");
            if (pendingDonations.size() > 0) {
                System.out.println(new GsonBuilder().setPrettyPrinting().create().toJson(pendingDonations.get(0)));
            } else {
                System.out.println("No pending donations found.");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}

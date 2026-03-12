package com.barangay.utils;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * OTP Service for Two-Factor Authentication
 * Manages OTP generation, storage, and verification
 */
public class OTPService {
    
    private static OTPService instance;
    private final Map<String, OTPData> otpStorage;
    private final SecureRandom random;
    private static final int OTP_LENGTH = 6;
    private static final int OTP_EXPIRY_MINUTES = 5;
    
    private static class OTPData {
        String otp;
        LocalDateTime expiryTime;
        
        OTPData(String otp, LocalDateTime expiryTime) {
            this.otp = otp;
            this.expiryTime = expiryTime;
        }
        
        boolean isExpired() {
            return LocalDateTime.now().isAfter(expiryTime);
        }
    }
    
    private OTPService() {
        this.otpStorage = new ConcurrentHashMap<>();
        this.random = new SecureRandom();
    }
    
    /**
     * Get singleton instance
     */
    public static synchronized OTPService getInstance() {
        if (instance == null) {
            instance = new OTPService();
        }
        return instance;
    }
    
    /**
     * Generate a new OTP for the given email
     * @param email User email address
     * @return Generated 6-digit OTP
     */
    public String generateOTP(String email) {
        // Generate 6-digit OTP
        int otpValue = 100000 + random.nextInt(900000);
        String otp = String.valueOf(otpValue);
        
        // Calculate expiry time
        LocalDateTime expiryTime = LocalDateTime.now().plusMinutes(OTP_EXPIRY_MINUTES);
        
        // Store OTP with expiry
        otpStorage.put(email.toLowerCase(), new OTPData(otp, expiryTime));
        
        System.out.println("🔐 Generated OTP for " + email + ": " + otp + " (expires in " + OTP_EXPIRY_MINUTES + " minutes)");
        
        return otp;
    }
    
    /**
     * Verify the OTP for the given email
     * @param email User email address
     * @param otp OTP to verify
     * @return true if OTP is valid and not expired
     */
    public boolean verifyOTP(String email, String otp) {
        String emailKey = email.toLowerCase();
        OTPData otpData = otpStorage.get(emailKey);
        
        if (otpData == null) {
            System.out.println("❌ No OTP found for: " + email);
            return false;
        }
        
        if (otpData.isExpired()) {
            System.out.println("⏰ OTP expired for: " + email);
            otpStorage.remove(emailKey);
            return false;
        }
        
        boolean isValid = otpData.otp.equals(otp);
        
        if (isValid) {
            System.out.println("✅ OTP verified successfully for: " + email);
            otpStorage.remove(emailKey); // Remove OTP after successful verification
        } else {
            System.out.println("❌ Invalid OTP for: " + email);
        }
        
        return isValid;
    }
    
    /**
     * Clear OTP for the given email
     * @param email User email address
     */
    public void clearOTP(String email) {
        otpStorage.remove(email.toLowerCase());
        System.out.println("🗑️ Cleared OTP for: " + email);
    }
    
    /**
     * Check if OTP exists and is not expired
     * @param email User email address
     * @return true if valid OTP exists
     */
    public boolean hasValidOTP(String email) {
        OTPData otpData = otpStorage.get(email.toLowerCase());
        return otpData != null && !otpData.isExpired();
    }
    
    /**
     * Get remaining time in seconds for OTP
     * @param email User email address
     * @return Remaining seconds, or 0 if no valid OTP
     */
    public long getRemainingSeconds(String email) {
        OTPData otpData = otpStorage.get(email.toLowerCase());
        if (otpData == null || otpData.isExpired()) {
            return 0;
        }
        
        return java.time.Duration.between(LocalDateTime.now(), otpData.expiryTime).getSeconds();
    }
    
    /**
     * Clean up expired OTPs (can be called periodically)
     */
    public void cleanupExpiredOTPs() {
        otpStorage.entrySet().removeIf(entry -> entry.getValue().isExpired());
    }
}

package com.barangay.utils;

import io.github.cdimascio.dotenv.Dotenv;
import okhttp3.*;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

/**
 * Supabase Authentication Handler
 * Manages user login, signup, and session management
 */
public class SupabaseAuth {
    
    private static SupabaseAuth instance;
    private final String supabaseUrl;
    private final String supabaseKey;
    private final String serviceRoleKey; // New: For admin operations
    private final OkHttpClient client;
    private final Gson gson;
    
    // Store current session
    private String accessToken;
    private String refreshToken;
    private JsonObject currentUser;
    
    // Private constructor for singleton
    private SupabaseAuth() {
        Dotenv dotenv = Dotenv.configure()
                .directory(".")
                .ignoreIfMissing()
                .load();
        
        this.supabaseUrl = dotenv.get("SUPABASE_URL");
        this.supabaseKey = dotenv.get("SUPABASE_ANON_KEY");
        this.serviceRoleKey = dotenv.get("SUPABASE_SERVICE_ROLE_KEY"); // Load from .env
        
        if (supabaseUrl == null || supabaseKey == null) {
            throw new IllegalStateException("Supabase credentials not found in .env file");
        }
        
        this.client = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .build();
        
        this.gson = new Gson();
    }
    
    /**
     * Creates a user as an admin (Auto-Confirms)
     * Requires SUPABASE_SERVICE_ROLE_KEY in .env
     */
    public JsonObject createAdminUser(String email, String password, JsonObject metadata) throws IOException {
        if (serviceRoleKey == null || serviceRoleKey.isEmpty()) {
            throw new IOException("SUPABASE_SERVICE_ROLE_KEY is missing in .env. Admin operations required.");
        }

        JsonObject requestBody = new JsonObject();
        requestBody.addProperty("email", email);
        requestBody.addProperty("password", password);
        requestBody.addProperty("email_confirm", true); // ⭐ BYPASS EMAIL CONFIRMATION
        
        if (metadata != null) {
            requestBody.add("user_metadata", metadata);
        }
        
        RequestBody body = RequestBody.create(
                gson.toJson(requestBody),
                MediaType.parse("application/json")
        );
        
        Request request = new Request.Builder()
                .url(supabaseUrl + "/auth/v1/admin/users")
                .addHeader("apikey", serviceRoleKey)
                .addHeader("Authorization", "Bearer " + serviceRoleKey)
                .addHeader("Content-Type", "application/json")
                .post(body)
                .build();
        
        try (Response response = client.newCall(request).execute()) {
            String responseBody = response.body().string();
            
            if (!response.isSuccessful()) {
                throw new IOException("Admin user creation failed: " + response.code() + " - " + responseBody);
            }
            
            return gson.fromJson(responseBody, JsonObject.class);
        }
    }
    
    /**
     * Get singleton instance
     */
    public static synchronized SupabaseAuth getInstance() {
        if (instance == null) {
            instance = new SupabaseAuth();
        }
        return instance;
    }
    
    /**
     * Sign up a new user and log them in (sets current session)
     */
    public JsonObject signUp(String email, String password, JsonObject metadata) throws IOException {
        JsonObject result = registerUser(email, password, metadata);
        
        // Store session if successful
        if (result.has("access_token")) {
            this.accessToken = result.get("access_token").getAsString();
            this.refreshToken = result.get("refresh_token").getAsString();
            this.currentUser = result.getAsJsonObject("user");
        }
        
        return result;
    }

    /**
     * Register a user WITHOUT changing the current singleton session
     * (Useful for Admin creating other accounts)
     */
    public JsonObject registerExternalUser(String email, String password, JsonObject metadata) throws IOException {
        return registerUser(email, password, metadata);
    }

    /**
     * Internal helper to make the signup request
     */
    private JsonObject registerUser(String email, String password, JsonObject metadata) throws IOException {
        JsonObject requestBody = new JsonObject();
        requestBody.addProperty("email", email);
        requestBody.addProperty("password", password);
        
        if (metadata != null) {
            requestBody.add("data", metadata);
        }
        
        RequestBody body = RequestBody.create(
                gson.toJson(requestBody),
                MediaType.parse("application/json")
        );
        
        Request request = new Request.Builder()
                .url(supabaseUrl + "/auth/v1/signup")
                .addHeader("apikey", supabaseKey)
                .addHeader("Content-Type", "application/json")
                .post(body)
                .build();
        
        try (Response response = client.newCall(request).execute()) {
            String responseBody = response.body().string();
            
            if (!response.isSuccessful()) {
                throw new IOException("Sign up failed: " + response.code() + " - " + responseBody);
            }
            
            return gson.fromJson(responseBody, JsonObject.class);
        }
    }
    
    /**
     * Sign in with email and password
     * @param email User email
     * @param password User password
     * @return JsonObject with user data and session
     */
    public JsonObject signIn(String email, String password) throws IOException {
        JsonObject requestBody = new JsonObject();
        requestBody.addProperty("email", email);
        requestBody.addProperty("password", password);
        
        RequestBody body = RequestBody.create(
                gson.toJson(requestBody),
                MediaType.parse("application/json")
        );
        
        Request request = new Request.Builder()
                .url(supabaseUrl + "/auth/v1/token?grant_type=password")
                .addHeader("apikey", supabaseKey)
                .addHeader("Content-Type", "application/json")
                .post(body)
                .build();
        
        try (Response response = client.newCall(request).execute()) {
            String responseBody = response.body().string();
            
            if (!response.isSuccessful()) {
                throw new IOException("Sign in failed: " + response.code() + " - " + responseBody);
            }
            
            JsonObject result = gson.fromJson(responseBody, JsonObject.class);
            
            // Store session
            if (result.has("access_token")) {
                this.accessToken = result.get("access_token").getAsString();
                this.refreshToken = result.get("refresh_token").getAsString();
                this.currentUser = result.getAsJsonObject("user");
            }
            
            return result;
        }
    }
    
    /**
     * Sign out current user
     */
    public void signOut() throws IOException {
        if (accessToken == null) {
            return;
        }
        
        Request request = new Request.Builder()
                .url(supabaseUrl + "/auth/v1/logout")
                .addHeader("apikey", supabaseKey)
                .addHeader("Authorization", "Bearer " + accessToken)
                .post(RequestBody.create("", MediaType.parse("application/json")))
                .build();
        
        try (Response response = client.newCall(request).execute()) {
            // Clear session regardless of response
            this.accessToken = null;
            this.refreshToken = null;
            this.currentUser = null;
        }
    }
    
    /**
     * Get current user
     * @return JsonObject with user data or null if not logged in
     */
    public JsonObject getCurrentUser() {
        return currentUser;
    }
    
    /**
     * Check if user is logged in
     * @return true if user has active session
     */
    public boolean isLoggedIn() {
        return accessToken != null && currentUser != null;
    }
    
    /**
     * Get current access token
     * @return Access token or null
     */
    public String getAccessToken() {
        return accessToken;
    }
    
    /**
     * Reset password for email
     * @param email User email
     */
    public void resetPassword(String email) throws IOException {
        JsonObject requestBody = new JsonObject();
        requestBody.addProperty("email", email);
        
        RequestBody body = RequestBody.create(
                gson.toJson(requestBody),
                MediaType.parse("application/json")
        );
        
        Request request = new Request.Builder()
                .url(supabaseUrl + "/auth/v1/recover")
                .addHeader("apikey", supabaseKey)
                .addHeader("Content-Type", "application/json")
                .post(body)
                .build();
        
        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new IOException("Password reset failed: " + response.code());
            }
        }
    }

    /**
     * Verify OTP for a specific type (recovery, signup, magiclink)
     * @param email User email
     * @param token OTP token
     * @param type Verification type ("recovery", "signup", "magiclink", "invite")
     * @return JsonObject with session if successful
     */
    public JsonObject verifyOtp(String email, String token, String type) throws IOException {
        JsonObject requestBody = new JsonObject();
        requestBody.addProperty("email", email);
        requestBody.addProperty("token", token);
        requestBody.addProperty("type", type);
        
        RequestBody body = RequestBody.create(
                gson.toJson(requestBody),
                MediaType.parse("application/json")
        );
        
        Request request = new Request.Builder()
                .url(supabaseUrl + "/auth/v1/verify")
                .addHeader("apikey", supabaseKey)
                .addHeader("Content-Type", "application/json")
                .post(body)
                .build();
        
        try (Response response = client.newCall(request).execute()) {
            String responseBody = response.body().string();
            
            if (!response.isSuccessful()) {
                throw new IOException("OTP verification failed: " + response.code() + " - " + responseBody);
            }
            
            JsonObject result = gson.fromJson(responseBody, JsonObject.class);
            
            // Store session if successful
            if (result.has("access_token")) {
                this.accessToken = result.get("access_token").getAsString();
                this.refreshToken = result.get("refresh_token").getAsString();
                this.currentUser = result.getAsJsonObject("user");
            }
            
            return result;
        }
    }
    
    /**
     * Update user metadata
     * @param metadata New metadata
     */
    public JsonObject updateUser(JsonObject metadata) throws IOException {
        if (accessToken == null) {
            throw new IllegalStateException("User not logged in");
        }
        
        JsonObject requestBody = new JsonObject();
        requestBody.add("data", metadata);
        
        RequestBody body = RequestBody.create(
                gson.toJson(requestBody),
                MediaType.parse("application/json")
        );
        
        Request request = new Request.Builder()
                .url(supabaseUrl + "/auth/v1/user")
                .addHeader("apikey", supabaseKey)
                .addHeader("Authorization", "Bearer " + accessToken)
                .addHeader("Content-Type", "application/json")
                .put(body)
                .build();
        
        try (Response response = client.newCall(request).execute()) {
            String responseBody = response.body().string();
            
            if (!response.isSuccessful()) {
                throw new IOException("Update user failed: " + response.code() + " - " + responseBody);
            }
            
            JsonObject result = gson.fromJson(responseBody, JsonObject.class);
            this.currentUser = result;
            
            return result;
        }
    }
    
    /**
     * Change user password
     * @param newPassword New password
     * @return JsonObject with updated user data
     */
    public JsonObject changePassword(String newPassword) throws IOException {
        if (accessToken == null) {
            throw new IllegalStateException("User not logged in");
        }
        
        JsonObject requestBody = new JsonObject();
        requestBody.addProperty("password", newPassword);
        
        RequestBody body = RequestBody.create(
                gson.toJson(requestBody),
                MediaType.parse("application/json")
        );
        
        Request request = new Request.Builder()
                .url(supabaseUrl + "/auth/v1/user")
                .addHeader("apikey", supabaseKey)
                .addHeader("Authorization", "Bearer " + accessToken)
                .addHeader("Content-Type", "application/json")
                .put(body)
                .build();
        
        try (Response response = client.newCall(request).execute()) {
            String responseBody = response.body().string();
            
            if (!response.isSuccessful()) {
                throw new IOException("Change password failed: " + response.code() + " - " + responseBody);
            }
            
            JsonObject result = gson.fromJson(responseBody, JsonObject.class);
            
            return result;
        }
    }
}

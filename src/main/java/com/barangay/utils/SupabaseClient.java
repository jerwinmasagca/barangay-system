package com.barangay.utils;

import io.github.cdimascio.dotenv.Dotenv;
import okhttp3.*;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonArray;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

/**
 * Supabase REST API Client
 * Handles all database operations via Supabase REST API
 */
public class SupabaseClient {
    
    private static SupabaseClient instance;
    private final String supabaseUrl;
    private final String supabaseKey;
    private final OkHttpClient client;
    private final Gson gson;
    
    // Private constructor for singleton pattern
    private SupabaseClient() {
        // Load environment variables from .env file
        Dotenv dotenv = Dotenv.configure()
                .directory(".")
                .ignoreIfMissing()
                .load();
        
        this.supabaseUrl = dotenv.get("SUPABASE_URL");
        this.supabaseKey = dotenv.get("SUPABASE_ANON_KEY");
        
        // Validate credentials
        if (supabaseUrl == null || supabaseKey == null) {
            throw new IllegalStateException("Supabase credentials not found in .env file");
        }
        
        // Initialize HTTP client with timeout settings
        this.client = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .build();
        
        this.gson = new Gson();
    }
    
    /**
     * Get singleton instance
     */
    public static synchronized SupabaseClient getInstance() {
        if (instance == null) {
            instance = new SupabaseClient();
        }
        return instance;
    }
    
    /**
     * SELECT - Fetch data from a table
     * @param table Table name
     * @param select Columns to select (e.g., "*" or "id,name,email")
     * @param filter Optional filter (e.g., "id=eq.1" or "status=eq.active")
     * @return JsonArray of results
     */
    public JsonArray select(String table, String select, String filter) throws IOException {
        HttpUrl.Builder urlBuilder = HttpUrl.parse(supabaseUrl + "/rest/v1/" + table).newBuilder();
        urlBuilder.addQueryParameter("select", select);
        
        if (filter != null && !filter.isEmpty()) {
            String[] params = filter.split("&");
            for (String param : params) {
                String[] parts = param.split("=", 2);
                if (parts.length == 2) {
                    urlBuilder.addQueryParameter(parts[0], parts[1]);
                }
            }
        }
        
        Request request = new Request.Builder()
                .url(urlBuilder.build())
                .addHeader("apikey", supabaseKey)
                .addHeader("Authorization", "Bearer " + supabaseKey)
                .get()
                .build();
        
        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                String errorBody = response.body() != null ? response.body().string() : "No error body";
                throw new IOException("Request failed: " + response.code() + " - " + response.message() + " - " + errorBody);
            }
            
            String responseBody = response.body().string();
            return gson.fromJson(responseBody, JsonArray.class);
        }
    }
    
    /**
     * INSERT - Insert new record(s)
     * @param table Table name
     * @param data JSON object or array to insert
     * @return JsonArray of inserted records
     */
    public JsonArray insert(String table, Object data) throws IOException {
        String jsonData = gson.toJson(data);
        
        RequestBody body = RequestBody.create(
                jsonData,
                MediaType.parse("application/json")
        );
        
        Request request = new Request.Builder()
                .url(supabaseUrl + "/rest/v1/" + table)
                .addHeader("apikey", supabaseKey)
                .addHeader("Authorization", "Bearer " + supabaseKey)
                .addHeader("Content-Type", "application/json")
                .addHeader("Prefer", "return=representation")
                .post(body)
                .build();
        
        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                String errorBody = response.body() != null ? response.body().string() : "No error body";
                throw new IOException("Insert failed: " + response.code() + " - " + response.message() + " - " + errorBody);
            }
            
            String responseBody = response.body().string();
            return gson.fromJson(responseBody, JsonArray.class);
        }
    }
    
    /**
     * UPDATE - Update existing record(s)
     * @param table Table name
     * @param filter Filter to identify records (e.g., "id=eq.1")
     * @param data JSON object with updated values
     * @return JsonArray of updated records
     */
    public JsonArray update(String table, String filter, JsonObject data) throws IOException {
        String jsonData = gson.toJson(data);
        
        HttpUrl.Builder urlBuilder = HttpUrl.parse(supabaseUrl + "/rest/v1/" + table).newBuilder();
        
        if (filter != null && !filter.isEmpty()) {
            String[] params = filter.split("&");
            for (String param : params) {
                String[] parts = param.split("=", 2);
                if (parts.length == 2) {
                    urlBuilder.addQueryParameter(parts[0], parts[1]);
                }
            }
        }
        
        RequestBody body = RequestBody.create(
                jsonData,
                MediaType.parse("application/json")
        );
        
        Request request = new Request.Builder()
                .url(urlBuilder.build())
                .addHeader("apikey", supabaseKey)
                .addHeader("Authorization", "Bearer " + supabaseKey)
                .addHeader("Content-Type", "application/json")
                .addHeader("Prefer", "return=representation")
                .patch(body)
                .build();
        
        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                String errorBody = response.body() != null ? response.body().string() : "No error details";
                throw new IOException("Update failed: " + response.code() + " - " + response.message() + " - " + errorBody);
            }
            
            String responseBody = response.body().string();
            return gson.fromJson(responseBody, JsonArray.class);
        }
    }
    
    /**
     * DELETE - Delete record(s)
     * @param table Table name
     * @param filter Filter to identify records (e.g., "id=eq.1")
     * @return true if successful
     */
    public boolean delete(String table, String filter) throws IOException {
        HttpUrl.Builder urlBuilder = HttpUrl.parse(supabaseUrl + "/rest/v1/" + table).newBuilder();
        
        if (filter != null && !filter.isEmpty()) {
            String[] params = filter.split("&");
            for (String param : params) {
                String[] parts = param.split("=", 2);
                if (parts.length == 2) {
                    urlBuilder.addQueryParameter(parts[0], parts[1]);
                }
            }
        }
        
        Request request = new Request.Builder()
                .url(urlBuilder.build())
                .addHeader("apikey", supabaseKey)
                .addHeader("Authorization", "Bearer " + supabaseKey)
                .delete()
                .build();
        
        try (Response response = client.newCall(request).execute()) {
            return response.isSuccessful();
        }
    }
    
    /**
     * RPC - Call a Supabase database function
     * @param functionName Name of the function to call
     * @param params Parameters to pass to the function (can be null)
     * @return JsonArray of results
     */
    public JsonArray rpc(String functionName, JsonObject params) throws IOException {
        String url = supabaseUrl + "/rest/v1/rpc/" + functionName;
        
        RequestBody body = RequestBody.create(
                params != null ? gson.toJson(params) : "{}",
                MediaType.parse("application/json")
        );
        
        Request request = new Request.Builder()
                .url(url)
                .addHeader("apikey", supabaseKey)
                .addHeader("Authorization", "Bearer " + supabaseKey)
                .addHeader("Content-Type", "application/json")
                .post(body)
                .build();
        
        try (Response response = client.newCall(request).execute()) {
            String responseBody = response.body().string();
            if (!response.isSuccessful()) {
                throw new IOException("RPC failed: " + response.code() + " - " + response.message() + " - " + responseBody);
            }
            // Supabase RPC can return an array or a single object.
            // If it's a single object, wrap it in an array for consistency.
            try {
                return gson.fromJson(responseBody, JsonArray.class);
            } catch (Exception e) {
                JsonArray result = new JsonArray();
                result.add(gson.fromJson(responseBody, JsonObject.class));
                return result;
            }
        }
    }
    
    /**
     * Test connection to Supabase
     * @return true if connection is successful
     */
    public boolean testConnection() {
        try {
            Request request = new Request.Builder()
                    .url(supabaseUrl + "/rest/v1/")
                    .addHeader("apikey", supabaseKey)
                    .addHeader("Authorization", "Bearer " + supabaseKey)
                    .get()
                    .build();
            
            try (Response response = client.newCall(request).execute()) {
                return response.isSuccessful();
            }
        } catch (IOException e) {
            System.err.println("Connection test failed: " + e.getMessage());
            return false;
        }
    }
    
    /**
     * UPLOAD - Upload file to Supabase Storage
     * @param bucket Bucket name
     * @param path Path within bucket (filename)
     * @param file File to upload
     * @return Public URL of the uploaded file
     */
    public String uploadFile(String bucket, String path, java.io.File file) throws IOException {
        // 1. Sanitize the filename (replace spaces and special characters with underscores)
        String sanitizedPath = path.replaceAll("[^a-zA-Z0-9._-]", "_");
        
        String url = supabaseUrl + "/storage/v1/object/" + bucket + "/" + sanitizedPath;
        
        // Determine media type
        String contentType = "image/png";
        String lowerPath = sanitizedPath.toLowerCase();
        if (lowerPath.endsWith(".jpg") || lowerPath.endsWith(".jpeg")) {
            contentType = "image/jpeg";
        } else if (lowerPath.endsWith(".gif")) {
            contentType = "image/gif";
        }
        
        RequestBody body = RequestBody.create(
                file,
                MediaType.parse(contentType)
        );
        
        Request request = new Request.Builder()
                .url(url)
                .addHeader("apikey", supabaseKey)
                .addHeader("Authorization", "Bearer " + supabaseKey)
                .addHeader("Content-Type", contentType)
                .post(body)
                .build();
        
        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                String errorBody = response.body() != null ? response.body().string() : "No error body";
                throw new IOException("Upload failed (" + response.code() + "): " + errorBody);
            }
            
            // Return the public URL
            return supabaseUrl + "/storage/v1/object/public/" + bucket + "/" + sanitizedPath;
        }
    }

    /**
     * Get Gson instance for JSON parsing
     */
    public Gson getGson() {
        return gson;
    }
}

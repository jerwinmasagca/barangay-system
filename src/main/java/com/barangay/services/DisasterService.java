package com.barangay.services;

import com.barangay.models.DisasterReport;
import com.barangay.models.DisasterReport.*;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import javax.net.ssl.*;
import java.security.cert.X509Certificate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Service for managing disaster reports and external API integration
 */
public class DisasterService {
    
    // Sta. Lucia Barangay boundaries (Santa Lucia, Quezon City)
    public static final double STA_LUCIA_MIN_LAT = 14.7020;
    public static final double STA_LUCIA_MAX_LAT = 14.7110;
    public static final double STA_LUCIA_MIN_LNG = 121.0450;
    public static final double STA_LUCIA_MAX_LNG = 121.0580;

    // Official Sitio and Street Scope
    public static final java.util.Map<String, java.util.List<String>> SITIO_STREET_MAP = java.util.Map.of(
        "Sitio 1", java.util.List.of("J.P. Rizal St.", "Paguio St.", "Galvez St.", "Sta. Marcela St.", "Castro St.", "Pamana St.", "Rivera St.", "Cursilista St.", "Plain Ville", "Dona Field"),
        "Sitio 2", java.util.List.of("Marco Polo St.", "J.P. Rizal St.", "Diego Silang St.", "J. Luna St.", "E. Jacinto St.", "Gen. Malvar St.", "F. Balagtas St.", "Dela Cruz St.", "M. Aquino St.", "M.H. Del Pilar St.", "Panganiban St.", "Villa Hermano 4"),
        "Sitio 3", java.util.List.of("M. Aquino St.", "J.P. Rizal St.", "P. Bukaneg St.", "E. Aguinaldo St.", "Lopez Jaena St.", "Francisco Park", "Lower Visayas Ave.", "Upper Visayas", "Valbuena Compd."),
        "Sitio 4", java.util.List.of("J. Abad Santos St.", "Humabon St.", "A. Bonifacio St.", "Gomez St.", "Burgos St.", "Zamora St.", "Naning Ponce St.", "J. Basa St.", "J.P. Rizal St.", "A. Mabini St.", "Upper Visayas"),
        "Sitio 5", java.util.List.of("J. Abad Santos St.", "T. Alonzo St.", "A. Bonifacio St.", "Sta. Lucia Ave.", "P. Paterno St.", "Natividad Subd.", "Rajah Soliman St.", "A. Mabini St."),
        "Sitio 6", java.util.List.of("J. Abad Santos St.", "P. Paterno St.", "F. Agoncillo St.", "T. Alonzo St."),
        "Sitio 7", java.util.List.of("F. Calderon St.", "J. Palma St.", "Lapu Lapu St.", "Tarha Ville")
    );
    
    // API endpoints
    private static final String PHIVOLCS_API = "https://earthquake.phivolcs.dost.gov.ph/EQLatest-Monthly.json";
    
    // Singleton instance
    private static DisasterService instance;
    
    // In-memory storage (replace with database in production)
    private List<DisasterReport> disasters;
    
    private DisasterService() {
        this.disasters = new ArrayList<>();
        // Automatically fetch real data from DB on startup
        refreshData();
    }
    
    public static synchronized DisasterService getInstance() {
        if (instance == null) {
            instance = new DisasterService();
        }
        return instance;
    }
    
    /**
     * Get all active disasters within barangay boundaries
     */
    public List<DisasterReport> getActiveDisasters() {
        List<DisasterReport> activeDisasters = new ArrayList<>();
        for (DisasterReport disaster : disasters) {
            if (disaster.getStatus() == Status.ACTIVE && isWithinBarangay(disaster)) {
                activeDisasters.add(disaster);
            }
        }
        return activeDisasters;
    }
    
    /**
     * Get disasters by type
     */
    public List<DisasterReport> getDisastersByType(DisasterType type) {
        List<DisasterReport> filtered = new ArrayList<>();
        for (DisasterReport disaster : getActiveDisasters()) {
            if (disaster.getDisasterType() == type) {
                filtered.add(disaster);
            }
        }
        return filtered;
    }
    
    /**
     * Add a new disaster report
     */
    public void addDisaster(DisasterReport disaster) {
        disaster.setId((long) (disasters.size() + 1));
        disaster.setCreatedAt(LocalDateTime.now());
        disaster.setUpdatedAt(LocalDateTime.now());
        disasters.add(disaster);
        System.out.println("✅ Added disaster: " + disaster);
    }
    
    /**
     * Update disaster status
     */
    public void updateDisasterStatus(Long id, Status newStatus) {
        for (DisasterReport disaster : disasters) {
            if (disaster.getId().equals(id)) {
                disaster.setStatus(newStatus);
                disaster.setUpdatedAt(LocalDateTime.now());
                System.out.println("✅ Updated disaster #" + id + " status to " + newStatus);
                return;
            }
        }
    }
    
    /**
     * Get all disasters
     */
    public List<DisasterReport> getAllDisasters() {
        return new ArrayList<>(disasters);
    }
    
    /**
     * Fetch earthquake data from PHIVOLCS API
     */
    public List<DisasterReport> fetchPhivolcsEarthquakes() {
        List<DisasterReport> earthquakes = new ArrayList<>();
        
        try {
            System.out.println("🌍 Fetching earthquake data from PHIVOLCS...");
            
            // ⭐ SSL FIX: Create a trust manager that does not validate certificate chains
            TrustManager[] trustAllCerts = new TrustManager[] {
                new X509TrustManager() {
                    public X509Certificate[] getAcceptedIssuers() { return null; }
                    public void checkClientTrusted(X509Certificate[] certs, String authType) { }
                    public void checkServerTrusted(X509Certificate[] certs, String authType) { }
                }
            };
            
            SSLContext sc = SSLContext.getInstance("SSL");
            sc.init(null, trustAllCerts, new java.security.SecureRandom());
            HttpsURLConnection.setDefaultSSLSocketFactory(sc.getSocketFactory());

            URL url = URI.create(PHIVOLCS_API).toURL();
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(5000);
            
            int responseCode = conn.getResponseCode();
            if (responseCode == 200) {
                BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder response = new StringBuilder();
                String line;
                
                while ((line = in.readLine()) != null) {
                    response.append(line);
                }
                in.close();
                
                // Parse JSON response
                JSONObject jsonResponse = new JSONObject(response.toString());
                JSONArray earthquakeArray = jsonResponse.getJSONArray("earthquakes");
                
                for (int i = 0; i < earthquakeArray.length(); i++) {
                    JSONObject eq = earthquakeArray.getJSONObject(i);
                    
                    double lat = eq.getDouble("latitude");
                    double lng = eq.getDouble("longitude");
                    double magnitude = eq.getDouble("magnitude");
                    
                    // Only include earthquakes within barangay and magnitude > 3.0
                    if (isWithinBarangayBounds(lat, lng) && magnitude >= 3.0) {
                        DisasterReport earthquake = new DisasterReport();
                        earthquake.setDisasterType(DisasterType.EARTHQUAKE);
                        earthquake.setLatitude(lat);
                        earthquake.setLongitude(lng);
                        earthquake.setAffectedArea("Sta. Lucia");
                        earthquake.setDescription("Magnitude " + magnitude + " earthquake");
                        earthquake.setReportedBy("PHIVOLCS");
                        
                        // Set severity based on magnitude
                        if (magnitude >= 6.0) {
                            earthquake.setSeverity(Severity.CRITICAL);
                        } else if (magnitude >= 5.0) {
                            earthquake.setSeverity(Severity.HIGH);
                        } else if (magnitude >= 4.0) {
                            earthquake.setSeverity(Severity.MEDIUM);
                        } else {
                            earthquake.setSeverity(Severity.LOW);
                        }
                        
                        earthquakes.add(earthquake);
                        System.out.println("📍 Found earthquake: Magnitude " + magnitude + " at (" + lat + ", " + lng + ")");
                    }
                }
                
                System.out.println("✅ Fetched " + earthquakes.size() + " earthquakes within barangay");
                
            } else {
                System.err.println("❌ PHIVOLCS API returned status: " + responseCode);
            }
            
        } catch (Exception e) {
            System.err.println("❌ Error fetching PHIVOLCS data: " + e.getMessage());
            e.printStackTrace();
        }
        
        return earthquakes;
    }
    
    /**
     * Fetch flood/typhoon data from PAGASA API
     * Note: This is a placeholder - adjust based on actual PAGASA API structure
     */
    public List<DisasterReport> fetchPagasaFloods() {
        List<DisasterReport> floods = new ArrayList<>();
        
        try {
            System.out.println("🌊 Fetching flood/typhoon data from PAGASA...");
            
            // TODO: Replace with actual PAGASA API endpoint
            // String PAGASA_API = "https://api.pagasa.dost.gov.ph/weather/floods";
            
            // For now, return empty list
            // In production, implement similar to fetchPhivolcsEarthquakes()
            
            System.out.println("⚠️ PAGASA API integration pending - using local data only");
            
        } catch (Exception e) {
            System.err.println("❌ Error fetching PAGASA data: " + e.getMessage());
            e.printStackTrace();
        }
        
        return floods;
    }
    
    /**
     * Fetch fire incident data from Fire Department API or local database
     * Note: This is a placeholder - adjust based on your fire incident data source
     */
    public List<DisasterReport> fetchFireIncidents() {
        List<DisasterReport> fires = new ArrayList<>();
        
        try {
            System.out.println("🔥 Fetching fire incident data...");
            
            // TODO: Implement fire incident API integration
            // Options:
            // 1. Local fire department database
            // 2. BFP (Bureau of Fire Protection) API if available
            // 3. Manual reporting system
            
            System.out.println("⚠️ Fire incident API integration pending - using local data only");
            
        } catch (Exception e) {
            System.err.println("❌ Error fetching fire incident data: " + e.getMessage());
            e.printStackTrace();
        }
        
        return fires;
    }
    
    /**
     * Fetch all disaster data from multiple APIs and manual reports
     */
    public List<DisasterReport> fetchAllExternalData() {
        List<DisasterReport> allDisasters = new ArrayList<>();
        
        System.out.println("🔄 Fetching data from all external APIs...");
        
        // 1. Fetch from external APIs
        allDisasters.addAll(fetchPhivolcsEarthquakes());
        allDisasters.addAll(fetchPagasaFloods());
        allDisasters.addAll(fetchFireIncidents());
        
        // 2. Fetch manual reports from database
        try {
            System.out.println("📋 Fetching manual disaster reports from database...");
            com.google.gson.JsonArray manualReports = AnnouncementService.getInstance().getAnnouncementsByTypeLike("Disaster");
            System.out.println("🔍 Found " + manualReports.size() + " manual announcements in DB.");
            
            for (int i = 0; i < manualReports.size(); i++) {
                com.google.gson.JsonObject reportJson = manualReports.get(i).getAsJsonObject();
                
                String statusStr = reportJson.has("status") ? reportJson.get("status").getAsString() : "Pending";
                
                // Skip Pending or Rejected reports - they shouldn't be on the map
                if (statusStr.equalsIgnoreCase("Pending") || statusStr.equalsIgnoreCase("Rejected")) continue;

                DisasterType type = DisasterType.FLOOD; // Default
            String typeStr = reportJson.has("type") ? reportJson.get("type").getAsString().toLowerCase() : "";
            if (typeStr.contains("fire")) type = DisasterType.FIRE;
            else if (typeStr.contains("earthquake")) type = DisasterType.EARTHQUAKE;
            else if (typeStr.contains("flood") || typeStr.contains("typhoon")) type = DisasterType.FLOOD;
                
                double lat = reportJson.has("latitude") && !reportJson.get("latitude").isJsonNull() ? reportJson.get("latitude").getAsDouble() : 0;
                double lng = reportJson.has("longitude") && !reportJson.get("longitude").isJsonNull() ? reportJson.get("longitude").getAsDouble() : 0;
                
                if (lat != 0 && lng != 0) {
                    DisasterReport report = new DisasterReport();
                    report.setId(reportJson.has("post_id") ? reportJson.get("post_id").getAsLong() : (long)(Math.random() * 1000));
                    report.setDisasterType(type);
                    report.setSeverity(Severity.HIGH); 
                    report.setLatitude(lat);
                    report.setLongitude(lng);
                    report.setAffectedArea(reportJson.has("affected_street") ? reportJson.get("affected_street").getAsString() : "Sta. Lucia");
                    report.setDescription(reportJson.has("body") ? reportJson.get("body").getAsString() : "");
                    report.setReportedBy(reportJson.has("author") ? reportJson.get("author").getAsString() : "Staff");
                    report.setAffectedFamilies(reportJson.has("families_affected") ? reportJson.get("families_affected").getAsInt() : 0);
                    
                    // Map DB status to internal Model status
                    if (statusStr.equalsIgnoreCase("Resolved")) {
                        report.setStatus(Status.RESOLVED);
                    } else {
                        report.setStatus(Status.ACTIVE); // "Approved" becomes "Active" on map
                    }
                    
                    allDisasters.add(report);
                    System.out.println("📍 Mapped DB report: " + report.getAffectedArea() + " [Status: " + statusStr + "]");
                }
            }
        } catch (Exception e) {
            System.err.println("❌ Error fetching manual reports: " + e.getMessage());
        }
        
        System.out.println("✅ Total disasters identified (external + manual): " + allDisasters.size());
        
        return allDisasters;
    }
    
    /**
     * Convert disasters to GeoJSON format for Mapbox
     */
    public String toGeoJSON() {
        JSONObject featureCollection = new JSONObject();
        featureCollection.put("type", "FeatureCollection");
        
        JSONArray features = new JSONArray();
        
        for (DisasterReport disaster : getActiveDisasters()) {
            JSONObject feature = new JSONObject();
            feature.put("type", "Feature");
            
            // Properties
            JSONObject properties = new JSONObject();
            properties.put("id", disaster.getId());
            properties.put("disasterType", disaster.getDisasterType().name());
            properties.put("severity", disaster.getSeverity().name());
            properties.put("affectedArea", disaster.getAffectedArea());
            properties.put("description", disaster.getDescription() != null ? disaster.getDescription() : "");
            properties.put("reportedBy", disaster.getReportedBy() != null ? disaster.getReportedBy() : "");
            properties.put("reportedAt", disaster.getReportedAt().toString());
            properties.put("status", disaster.getStatus().name());
            properties.put("affectedFamilies", disaster.getAffectedFamilies());
            properties.put("color", disaster.getDisasterType().getColor());
            properties.put("colorWithOpacity", disaster.getColorWithOpacity());
            feature.put("properties", properties);
            
            // Geometry (Point)
            JSONObject geometry = new JSONObject();
            geometry.put("type", "Point");
            JSONArray coordinates = new JSONArray();
            coordinates.put(disaster.getLongitude());
            coordinates.put(disaster.getLatitude());
            geometry.put("coordinates", coordinates);
            feature.put("geometry", geometry);
            
            features.put(feature);
        }
        
        featureCollection.put("features", features);
        
        return featureCollection.toString(2); // Pretty print with 2-space indent
    }
    
    /**
     * Check if disaster is within barangay boundaries
     */
    private boolean isWithinBarangay(DisasterReport disaster) {
        return isWithinBarangayBounds(disaster.getLatitude(), disaster.getLongitude());
    }
    
    private boolean isWithinBarangayBounds(double lat, double lng) {
        return lat >= STA_LUCIA_MIN_LAT && lat <= STA_LUCIA_MAX_LAT &&
               lng >= STA_LUCIA_MIN_LNG && lng <= STA_LUCIA_MAX_LNG;
    }
    
    /**
     * Initialize with sample disaster data for testing
     */
    private void initializeSampleData() {
        // Sample data removed for production - now only loads real database/API reports
        System.out.println("✅ Disaster System initialized (Clean state)");
    }
    
    /**
     * Refresh all disaster data (call this periodically)
     */
    public void refreshData() {
        System.out.println("🔄 Refreshing disaster data from all sources...");
        
        // Fetch new disasters from all external APIs
        List<DisasterReport> newDisasters = fetchAllExternalData();
        
        // Sync new data with current memory
        for (DisasterReport newD : newDisasters) {
            boolean exists = false;
            for (DisasterReport existing : disasters) {
                // Match by Type + Location
                if (existing.getDisasterType() == newD.getDisasterType() &&
                    Math.abs(existing.getLatitude() - newD.getLatitude()) < 0.001 &&
                    Math.abs(existing.getLongitude() - newD.getLongitude()) < 0.001) {
                    
                    // NEW: Update status if database report changed
                    if (existing.getStatus() != newD.getStatus()) {
                        existing.setStatus(newD.getStatus());
                    }
                    exists = true;
                    break;
                }
            }
            if (!exists) {
                addDisaster(newD);
            }
        }
        
        System.out.println("✅ Data refresh complete - Total disasters: " + disasters.size());
    }
}

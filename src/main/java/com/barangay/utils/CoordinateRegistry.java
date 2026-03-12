package com.barangay.utils;

import java.util.HashMap;
import java.util.Map;

/**
 * Registry for mapping Sitio and Street names to geographic coordinates
 * within Barangay Santa Lucia.
 */
public class CoordinateRegistry {
    
    private static final Map<String, double[]> coordinates = new HashMap<>();
    
    // Default/Barangay Center
    private static final double[] DEFAULT_COORDS = {14.7073111, 121.0532961}; // lat, lng
    
    static {
        // Approximate centers for the 7 Sitios
        coordinates.put("Sitio 1", new double[]{14.7088, 121.0545});
        coordinates.put("Sitio 2", new double[]{14.7082, 121.0520});
        coordinates.put("Sitio 3", new double[]{14.7065, 121.0555});
        coordinates.put("Sitio 4", new double[]{14.7095, 121.0505});
        coordinates.put("Sitio 5", new double[]{14.7075, 121.0495});
        coordinates.put("Sitio 6", new double[]{14.7055, 121.0475});
        coordinates.put("Sitio 7", new double[]{14.7035, 121.0490});
        
        // Individual Streets (Mapping to their Sitio's center or slightly offset)
        // Sitio 1 Streets
        coordinates.put("J.P. Rizal St.", new double[]{14.7085, 121.0540});
        coordinates.put("Paguio St.", new double[]{14.7089, 121.0542});
        coordinates.put("Galvez St.", new double[]{14.7090, 121.0544});
        
        // Sitio 4 Streets
        coordinates.put("J. Abad Santos St.", new double[]{14.7098, 121.0508});
        coordinates.put("A. Bonifacio St.", new double[]{14.7094, 121.0502});
        
        // Common Landmarks
        coordinates.put("Barangay Hall", new double[]{14.7073, 121.0533});
        coordinates.put("Sta. Lucia Health Center", new double[]{14.7075, 121.0535});
        coordinates.put("Sta. Lucia Plaza", new double[]{14.7071, 121.0530});
        coordinates.put("Sta. Lucia Covered Court", new double[]{14.7078, 121.0538});
        coordinates.put("Sta. Lucia Elementary School", new double[]{14.7085, 121.0550});
        coordinates.put("Our Lady of Fatima Parish", new double[]{14.7090, 121.0560});
        
        // ... We can expand this list as needed, or default to the Sitio center
    }
    
    /**
     * Get coordinates for a street or location name.
     * Searches for exact matches and handles Sitio prefixes.
     * @return double[] {latitude, longitude}
     */
    public static double[] getCoordinates(String location) {
        if (location == null || location.isEmpty()) return DEFAULT_COORDS;
        
        // Check for direct match
        if (coordinates.containsKey(location)) {
            return coordinates.get(location);
        }
        
        // Check if location contains a Sitio name
        for (int i = 1; i <= 7; i++) {
            if (location.contains("Sitio " + i)) {
                return coordinates.get("Sitio " + i);
            }
        }
        
        return DEFAULT_COORDS;
    }
}

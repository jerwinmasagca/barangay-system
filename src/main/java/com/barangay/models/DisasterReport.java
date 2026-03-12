package com.barangay.models;

import java.time.LocalDateTime;

/**
 * Model class for disaster reports
 * Represents incidents like floods, fires, and earthquakes
 */
public class DisasterReport {
    
    // Disaster types
    public enum DisasterType {
        FLOOD("Flood/Typhoon", "#2196F3"),
        FIRE("Fire", "#F44336"),
        EARTHQUAKE("Earthquake", "#FFEB3B");
        
        private final String displayName;
        private final String color;
        
        DisasterType(String displayName, String color) {
            this.displayName = displayName;
            this.color = color;
        }
        
        public String getDisplayName() { return displayName; }
        public String getColor() { return color; }
    }
    
    // Severity levels
    public enum Severity {
        LOW(0.5),
        MEDIUM(0.7),
        HIGH(0.85),
        CRITICAL(1.0);
        
        private final double opacity;
        
        Severity(double opacity) {
            this.opacity = opacity;
        }
        
        public double getOpacity() { return opacity; }
    }
    
    // Status
    public enum Status {
        ACTIVE,
        MONITORING,
        RESOLVED
    }
    
    // Fields
    private Long id;
    private DisasterType disasterType;
    private Severity severity;
    private double latitude;
    private double longitude;
    private String affectedArea;
    private String description;
    private String reportedBy;
    private LocalDateTime reportedAt;
    private Status status;
    private int affectedFamilies;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    
    // Constructors
    public DisasterReport() {
        this.reportedAt = LocalDateTime.now();
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        this.status = Status.ACTIVE;
    }
    
    public DisasterReport(DisasterType type, Severity severity, double lat, double lng, String area) {
        this();
        this.disasterType = type;
        this.severity = severity;
        this.latitude = lat;
        this.longitude = lng;
        this.affectedArea = area;
    }
    
    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
    public DisasterType getDisasterType() { return disasterType; }
    public void setDisasterType(DisasterType disasterType) { this.disasterType = disasterType; }
    
    public Severity getSeverity() { return severity; }
    public void setSeverity(Severity severity) { this.severity = severity; }
    
    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }
    
    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }
    
    public String getAffectedArea() { return affectedArea; }
    public void setAffectedArea(String affectedArea) { this.affectedArea = affectedArea; }
    
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    
    public String getReportedBy() { return reportedBy; }
    public void setReportedBy(String reportedBy) { this.reportedBy = reportedBy; }
    
    public LocalDateTime getReportedAt() { return reportedAt; }
    public void setReportedAt(LocalDateTime reportedAt) { this.reportedAt = reportedAt; }
    
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    
    public int getAffectedFamilies() { return affectedFamilies; }
    public void setAffectedFamilies(int affectedFamilies) { this.affectedFamilies = affectedFamilies; }
    
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    
    // Utility methods
    public String getColorWithOpacity() {
        String hex = disasterType.getColor().substring(1); // Remove #
        int r = Integer.parseInt(hex.substring(0, 2), 16);
        int g = Integer.parseInt(hex.substring(2, 4), 16);
        int b = Integer.parseInt(hex.substring(4, 6), 16);
        return String.format("rgba(%d, %d, %d, %.2f)", r, g, b, severity.getOpacity());
    }
    
    public boolean isWithinBounds(double minLat, double maxLat, double minLng, double maxLng) {
        return latitude >= minLat && latitude <= maxLat &&
               longitude >= minLng && longitude <= maxLng;
    }
    
    @Override
    public String toString() {
        return String.format("DisasterReport{id=%d, type=%s, severity=%s, location=(%.6f, %.6f), area='%s', status=%s}",
            id, disasterType, severity, latitude, longitude, affectedArea, status);
    }
}

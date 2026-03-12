package com.barangay.components;

import com.barangay.services.DisasterService;
import com.barangay.models.DisasterReport;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * Simple Disaster Map Panel (Fallback - No JavaFX)
 * Shows disaster markers on a static map background
 */
public class SimpleDisasterMapPanel extends JPanel {
    
    private DisasterService disasterService;
    private JPanel mapPanel;
    
    public SimpleDisasterMapPanel() {
        setLayout(new BorderLayout());
        setBackground(new Color(230, 240, 250));
        setPreferredSize(new Dimension(800, 400));
        setOpaque(true); // Ensure proper painting
        
        // Initialize disaster service
        disasterService = DisasterService.getInstance();
        
        // Create map display
        mapPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g;
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                
                // Draw map background
                drawMapBackground(g2d);
                
                // Draw disaster markers
                drawDisasterMarkers(g2d);
                
                // Draw legend
                drawLegend(g2d);
            }
        };
        mapPanel.setBackground(new Color(230, 240, 250));
        mapPanel.setOpaque(true); // Ensure proper painting
        
        add(mapPanel, BorderLayout.CENTER);
        
        System.out.println("✅ Simple disaster map panel created (JavaFX-free)");
    }
    
    private void drawMapBackground(Graphics2D g2d) {
        int width = getWidth();
        int height = getHeight();
        
        // Draw barangay boundary
        g2d.setColor(new Color(39, 134, 155, 50)); // Teal with transparency
        g2d.fillRoundRect(50, 50, width - 100, height - 100, 20, 20);
        
        g2d.setColor(new Color(39, 134, 155)); // Teal border
        g2d.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 0, new float[]{10, 5}, 0));
        g2d.drawRoundRect(50, 50, width - 100, height - 100, 20, 20);
        
        // Draw title
        g2d.setColor(new Color(39, 134, 155));
        g2d.setFont(new Font("Arial", Font.BOLD, 16));
        g2d.drawString("Sta. Lucia Barangay", 70, 80);
        
        g2d.setFont(new Font("Arial", Font.PLAIN, 12));
        g2d.setColor(Color.GRAY);
        g2d.drawString("Live Disaster Monitoring", 70, 100);
    }
    
    private void drawDisasterMarkers(Graphics2D g2d) {
        List<DisasterReport> disasters = disasterService.getAllDisasters();
        
        int centerX = getWidth() / 2;
        int centerY = getHeight() / 2;
        
        for (int i = 0; i < disasters.size(); i++) {
            DisasterReport disaster = disasters.get(i);
            
            // Position markers in a circle pattern
            double angle = (2 * Math.PI * i) / disasters.size();
            int x = centerX + (int)(80 * Math.cos(angle));
            int y = centerY + (int)(80 * Math.sin(angle));
            
            // Get color based on disaster type
            Color markerColor = getDisasterColor(disaster);
            
            // Draw marker shadow
            g2d.setColor(new Color(0, 0, 0, 50));
            g2d.fillOval(x - 12, y - 10, 24, 24);
            
            // Draw marker
            g2d.setColor(markerColor);
            g2d.fillOval(x - 15, y - 15, 30, 30);
            
            // Draw marker border
            g2d.setColor(Color.WHITE);
            g2d.setStroke(new BasicStroke(2));
            g2d.drawOval(x - 15, y - 15, 30, 30);
            
            // Draw severity indicator (inner circle)
            int severitySize = getSeveritySize(disaster);
            g2d.setColor(new Color(255, 255, 255, 200));
            g2d.fillOval(x - severitySize/2, y - severitySize/2, severitySize, severitySize);
            
            // Draw label
            g2d.setColor(Color.BLACK);
            g2d.setFont(new Font("Arial", Font.BOLD, 10));
            String label = disaster.getDisasterType().toString().substring(0, 1);
            g2d.drawString(label, x - 4, y + 4);
        }
        
        // Draw disaster count
        g2d.setColor(new Color(39, 134, 155));
        g2d.setFont(new Font("Arial", Font.BOLD, 14));
        g2d.drawString("Active Disasters: " + disasters.size(), centerX - 60, centerY + 120);
    }
    
    private void drawLegend(Graphics2D g2d) {
        int x = getWidth() - 180;
        int y = getHeight() - 120;
        
        // Legend background
        g2d.setColor(new Color(255, 255, 255, 230));
        g2d.fillRoundRect(x, y, 160, 100, 10, 10);
        
        g2d.setColor(new Color(39, 134, 155));
        g2d.setStroke(new BasicStroke(2));
        g2d.drawRoundRect(x, y, 160, 100, 10, 10);
        
        // Legend title
        g2d.setColor(Color.BLACK);
        g2d.setFont(new Font("Arial", Font.BOLD, 12));
        g2d.drawString("Legend", x + 10, y + 20);
        
        // Legend items
        g2d.setFont(new Font("Arial", Font.PLAIN, 11));
        
        // Flood
        g2d.setColor(new Color(33, 150, 243));
        g2d.fillOval(x + 10, y + 30, 15, 15);
        g2d.setColor(Color.BLACK);
        g2d.drawString("Flood/Typhoon", x + 30, y + 42);
        
        // Fire
        g2d.setColor(new Color(244, 67, 54));
        g2d.fillOval(x + 10, y + 50, 15, 15);
        g2d.setColor(Color.BLACK);
        g2d.drawString("Fire", x + 30, y + 62);
        
        // Earthquake
        g2d.setColor(new Color(255, 152, 0));
        g2d.fillOval(x + 10, y + 70, 15, 15);
        g2d.setColor(Color.BLACK);
        g2d.drawString("Earthquake", x + 30, y + 82);
    }
    
    private Color getDisasterColor(DisasterReport disaster) {
        switch (disaster.getDisasterType()) {
            case FLOOD:
                return new Color(33, 150, 243); // Blue
            case FIRE:
                return new Color(244, 67, 54); // Red
            case EARTHQUAKE:
                return new Color(255, 152, 0); // Orange
            default:
                return Color.GRAY;
        }
    }
    
    private int getSeveritySize(DisasterReport disaster) {
        switch (disaster.getSeverity()) {
            case CRITICAL:
                return 16;
            case HIGH:
                return 14;
            case MEDIUM:
                return 12;
            case LOW:
                return 10;
            default:
                return 12;
        }
    }
    
    public void refresh() {
        repaint();
    }
}

package com.barangay.components;

import com.barangay.services.DisasterService;
import com.barangay.models.DisasterReport;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;

/**
 * Static Disaster Map Panel (No Custom Painting)
 * Shows disaster information using standard Swing components
 */
public class StaticDisasterMapPanel extends JPanel {
    
    private DisasterService disasterService;
    
    public StaticDisasterMapPanel() {
        setLayout(new BorderLayout());
        setBackground(new Color(230, 240, 250));
        setPreferredSize(new Dimension(800, 400));
        setOpaque(true);
        setBorder(new EmptyBorder(20, 20, 20, 20));
        
        // Initialize disaster service
        disasterService = DisasterService.getInstance();
        
        // Create content
        createContent();
        
        System.out.println("✅ Static disaster map panel created");
    }
    
    private void createContent() {
        // Main container
        JPanel container = new JPanel(new BorderLayout(10, 10));
        container.setBackground(new Color(230, 240, 250));
        container.setOpaque(true);
        
        // Title
        JLabel titleLabel = new JLabel("Sta. Lucia Barangay - Active Disasters");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 18));
        titleLabel.setForeground(new Color(39, 134, 155));
        titleLabel.setHorizontalAlignment(SwingConstants.CENTER);
        container.add(titleLabel, BorderLayout.NORTH);
        
        // Disaster list
        JPanel disasterList = createDisasterList();
        container.add(disasterList, BorderLayout.CENTER);
        
        // Legend
        JPanel legend = createLegend();
        container.add(legend, BorderLayout.SOUTH);
        
        add(container, BorderLayout.CENTER);
    }
    
    private JPanel createDisasterList() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(Color.WHITE);
        panel.setOpaque(true);
        panel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(39, 134, 155), 2),
            new EmptyBorder(15, 15, 15, 15)
        ));
        
        List<DisasterReport> disasters = disasterService.getAllDisasters();
        
        if (disasters.isEmpty()) {
            JLabel noDataLabel = new JLabel("No active disasters reported");
            noDataLabel.setFont(new Font("Arial", Font.ITALIC, 14));
            noDataLabel.setForeground(Color.GRAY);
            noDataLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
            panel.add(noDataLabel);
        } else {
            for (DisasterReport disaster : disasters) {
                panel.add(createDisasterCard(disaster));
                panel.add(Box.createVerticalStrut(10));
            }
        }
        
        return panel;
    }
    
    private JPanel createDisasterCard(DisasterReport disaster) {
        JPanel card = new JPanel(new BorderLayout(10, 5));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 80));
        card.setBackground(Color.WHITE);
        card.setOpaque(true);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(getDisasterColor(disaster), 3),
            new EmptyBorder(10, 10, 10, 10)
        ));
        
        // Icon/Marker
        JPanel iconPanel = new JPanel();
        iconPanel.setLayout(new BoxLayout(iconPanel, BoxLayout.Y_AXIS));
        iconPanel.setBackground(Color.WHITE);
        iconPanel.setOpaque(true);
        
        JLabel iconLabel = new JLabel("●");
        iconLabel.setFont(new Font("Arial", Font.BOLD, 40));
        iconLabel.setForeground(getDisasterColor(disaster));
        iconLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        iconPanel.add(iconLabel);
        
        card.add(iconPanel, BorderLayout.WEST);
        
        // Info
        JPanel infoPanel = new JPanel();
        infoPanel.setLayout(new BoxLayout(infoPanel, BoxLayout.Y_AXIS));
        infoPanel.setBackground(Color.WHITE);
        infoPanel.setOpaque(true);
        
        JLabel typeLabel = new JLabel(disaster.getDisasterType().toString());
        typeLabel.setFont(new Font("Arial", Font.BOLD, 16));
        typeLabel.setForeground(Color.BLACK);
        
        JLabel locationLabel = new JLabel("📍 " + disaster.getAffectedArea());
        locationLabel.setFont(new Font("Arial", Font.PLAIN, 12));
        locationLabel.setForeground(Color.DARK_GRAY);
        
        JLabel severityLabel = new JLabel("Severity: " + disaster.getSeverity());
        severityLabel.setFont(new Font("Arial", Font.PLAIN, 12));
        severityLabel.setForeground(getSeverityColor(disaster));
        
        infoPanel.add(typeLabel);
        infoPanel.add(Box.createVerticalStrut(3));
        infoPanel.add(locationLabel);
        infoPanel.add(Box.createVerticalStrut(3));
        infoPanel.add(severityLabel);
        
        card.add(infoPanel, BorderLayout.CENTER);
        
        return card;
    }
    
    private JPanel createLegend() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 10));
        panel.setBackground(new Color(230, 240, 250));
        panel.setOpaque(true);
        
        panel.add(createLegendItem("Flood/Typhoon", new Color(33, 150, 243)));
        panel.add(createLegendItem("Fire", new Color(244, 67, 54)));
        panel.add(createLegendItem("Earthquake", new Color(255, 152, 0)));
        
        return panel;
    }
    
    private JPanel createLegendItem(String label, Color color) {
        JPanel item = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        item.setBackground(new Color(230, 240, 250));
        item.setOpaque(true);
        
        JLabel colorLabel = new JLabel("●");
        colorLabel.setFont(new Font("Arial", Font.BOLD, 20));
        colorLabel.setForeground(color);
        
        JLabel textLabel = new JLabel(label);
        textLabel.setFont(new Font("Arial", Font.PLAIN, 12));
        
        item.add(colorLabel);
        item.add(textLabel);
        
        return item;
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
    
    private Color getSeverityColor(DisasterReport disaster) {
        switch (disaster.getSeverity()) {
            case CRITICAL:
                return new Color(211, 47, 47); // Dark red
            case HIGH:
                return new Color(255, 87, 34); // Orange-red
            case MEDIUM:
                return new Color(255, 152, 0); // Orange
            case LOW:
                return new Color(76, 175, 80); // Green
            default:
                return Color.GRAY;
        }
    }
    
    public void refresh() {
        removeAll();
        createContent();
        revalidate();
        repaint();
    }
}

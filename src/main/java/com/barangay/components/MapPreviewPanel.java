package com.barangay.components;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.net.URL;
import com.barangay.services.DisasterService;
import com.barangay.models.DisasterReport;
import java.util.ArrayList;
import java.util.List;

/**
 * Map Preview Panel with Overlay Button
 * Shows a static map preview with a centered transparent button to open the interactive map
 */
public class MapPreviewPanel extends JPanel {
    
    private JButton overlayButton;
    private List<DisasterMarker> disasterMarkers = new ArrayList<>();
    private DisasterService disasterService;
    private Timer glowTimer;
    private Timer refreshTimer;
    private float glowPhase = 0f;
    
    // Helper class to store disaster marker data
    private static class DisasterMarker {
        double lat, lon;
        String type;
        String title;
        Color color;
        
        DisasterMarker(double lat, double lon, String type, String title) {
            this.lat = lat;
            this.lon = lon;
            this.type = type;
            this.title = title;
            
            // Standard colors as requested by user
            if (type != null) {
                String typeLower = type.toLowerCase();
                if (typeLower.contains("flood") || typeLower.contains("typhoon")) {
                    this.color = new Color(33, 150, 243); // Blue
                } else if (typeLower.contains("fire")) {
                    this.color = new Color(244, 67, 54); // Red
                } else if (typeLower.contains("earthquake")) {
                    this.color = new Color(255, 235, 59); // Yellow
                } else {
                    this.color = new Color(156, 39, 176); // Purple
                }
            } else {
                this.color = new Color(156, 39, 176);
            }
        }
    }
    
    public MapPreviewPanel() {
        setLayout(new BorderLayout());
        setPreferredSize(new Dimension(800, 450));
        setMinimumSize(new Dimension(400, 450));
        setBackground(new Color(15, 23, 42)); // Technical Dark Background
        setOpaque(true);
        
        // Create container with overlay layout
        JPanel container = new JPanel();
        container.setLayout(new OverlayLayout(container));
        container.setOpaque(false);
        
        // Background map preview (behind)
        JPanel mapBackground = createMapBackground();
        mapBackground.setAlignmentX(0.5f);
        mapBackground.setAlignmentY(0.5f);
        
        // Overlay button panel (on top)
        JPanel overlayPanel = createOverlayButton();
        overlayPanel.setAlignmentX(0.5f);
        overlayPanel.setAlignmentY(0.5f);
        
        // Add in reverse order (last added is on top)
        container.add(overlayPanel);
        container.add(mapBackground);
        
        add(container, BorderLayout.CENTER);
        
        // Initialize service and load disaster data
        disasterService = DisasterService.getInstance();
        loadDisasterReports();
        
        // Glow animation timer (smooth pulsing)
        glowTimer = new Timer(50, e -> {
            glowPhase += 0.1f;
            if (glowPhase > 2 * Math.PI) glowPhase = 0;
            repaint();
        });
        glowTimer.start();
        
        // Periodic refresh timer (every 10 seconds)
        refreshTimer = new Timer(10000, e -> loadDisasterReports());
        refreshTimer.start();
        
        System.out.println("✅ Map Preview Panel: System Online");
    }
    
    private void loadDisasterReports() {
        try {
            // Trigger a background refresh to ensure we have latest DB data
            new Thread(() -> {
                disasterService.refreshData();
                SwingUtilities.invokeLater(() -> {
                    // ⭐ ONLY LOAD ACTIVE DISASTERS (Filters out Resolved/Pending)
                    List<DisasterReport> disasters = disasterService.getActiveDisasters();
                    disasterMarkers.clear();
                    
                    for (DisasterReport disaster : disasters) {
                        if (disaster.getDisasterType() == null) continue;
                        
                        String disasterType = disaster.getDisasterType().toString();
                        String area = disaster.getAffectedArea();
                        double lat = disaster.getLatitude();
                        double lon = disaster.getLongitude();
                        
                        disasterMarkers.add(new DisasterMarker(lat, lon, disasterType, area));
                    }
                    repaint();
                });
            }).start();
        } catch (Exception e) {
            System.err.println("❌ Error loading disasters into preview: " + e.getMessage());
        }
    }
    
    private JPanel createMapBackground() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(new Color(15, 23, 42));
        panel.setOpaque(true);
        
        try {
            String path = "/com/barangay/assets/santa_lucia_map.png";
            URL imgURL = getClass().getResource(path);
            final Image mapImage = (imgURL != null) ? ImageIO.read(imgURL) : null;
            
            JPanel imagePanel = new JPanel() {
                @Override
                protected void paintComponent(Graphics g) {
                    super.paintComponent(g);
                    Graphics2D g2d = (Graphics2D) g;
                    g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    
                    int w = getWidth();
                    int h = getHeight();
                    
                    if (mapImage != null) {
                        // 1. Draw original map with lower saturation/opacity to hide old baked-in pins
                        g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.4f));
                        g2d.drawImage(mapImage, 0, 0, w, h, this);
                        g2d.setComposite(AlphaComposite.SrcOver);
                        
                        // 2. Add technical dark atmospheric overlay
                        g2d.setColor(new Color(15, 23, 42, 100));
                        g2d.fillRect(0, 0, w, h);
                    } else {
                        // Fallback technical grid
                        drawTechnicalBackground(g2d, w, h);
                    }
                    
                    // 3. Draw grid system
                    drawGrid(g2d, w, h);
                    
                    // 4. Draw LIVE disaster markers on top of everything
                    drawLiveMarkers(g2d, w, h);
                    
                    // 5. Draw labels
                    g2d.setColor(new Color(56, 189, 248)); // Sky Blue
                    g2d.setFont(new Font("Segoe UI", Font.BOLD, 18));
                    g2d.drawString("STA. LUCIA LIVE DISASTER SCOPE", 25, 35);
                    
                    g2d.setFont(new Font("Segoe UI", Font.PLAIN, 12));
                    g2d.setColor(new Color(148, 163, 184));
                    g2d.drawString("REAL-TIME MONITORING ACTIVE • COORDINATES SYNCED", 25, 55);
                }
            };
            imagePanel.setOpaque(false);
            panel.add(imagePanel, BorderLayout.CENTER);
            
        } catch (Exception e) {
            System.err.println("❌ Map Image Error: " + e.getMessage());
        }
        
        return panel;
    }
    
    private void drawTechnicalBackground(Graphics2D g2d, int w, int h) {
        g2d.setColor(new Color(15, 23, 42));
        g2d.fillRect(0, 0, w, h);
    }
    
    private void drawGrid(Graphics2D g2d, int w, int h) {
        g2d.setStroke(new BasicStroke(0.5f));
        g2d.setColor(new Color(51, 65, 85, 80));
        
        for (int i = 0; i < w; i += 50) g2d.drawLine(i, 0, i, h);
        for (int i = 0; i < h; i += 50) g2d.drawLine(0, i, w, i);
    }
    
    private void drawLiveMarkers(Graphics2D g2d, int w, int h) {
        if (disasterMarkers.isEmpty()) return;
        
        for (DisasterMarker marker : disasterMarkers) {
            // Coordinate projection using DisasterService constant bounds
            double minLat = DisasterService.STA_LUCIA_MIN_LAT;
            double maxLat = DisasterService.STA_LUCIA_MAX_LAT;
            double minLon = DisasterService.STA_LUCIA_MIN_LNG;
            double maxLon = DisasterService.STA_LUCIA_MAX_LNG;
            
            int x = (int) ((marker.lon - minLon) / (maxLon - minLon) * w);
            int y = (int) ((1 - (marker.lat - minLat) / (maxLat - minLat)) * h);
            
            // Draw marker with intense pulse
            drawPremiumMarker(g2d, x, y, marker.color, marker.type);
        }
    }
    
    private void drawPremiumMarker(Graphics2D g2d, int x, int y, Color color, String type) {
        float pulse = (float) (0.5 + 0.5 * Math.sin(glowPhase));
        
        // 1. External Pulse Ring (Dynamic & Sleeker)
        g2d.setStroke(new BasicStroke(1.5f));
        g2d.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), (int)(100 * (1 - pulse))));
        int ringSize = (int) (15 + 45 * pulse);
        g2d.drawOval(x - ringSize/2, y - ringSize/2, ringSize, ringSize);
        
        // 2. Glow Soft Aura
        RadialGradientPaint glow = new RadialGradientPaint(x, y, 30, 
            new float[]{0.0f, 1.0f}, 
            new Color[]{new Color(color.getRed(), color.getGreen(), color.getBlue(), 60), 
                        new Color(color.getRed(), color.getGreen(), color.getBlue(), 0)});
        g2d.setPaint(glow);
        g2d.fillOval(x - 30, y - 30, 60, 60);
        
        // 3. Central Nucleus (Glassmorphic Point)
        g2d.setColor(new Color(255, 255, 255, 220));
        g2d.fillOval(x - 6, y - 6, 12, 12);
        
        g2d.setStroke(new BasicStroke(2));
        g2d.setColor(color);
        g2d.drawOval(x - 8, y - 8, 16, 16);
        
        // 4. Label (Mission Control Style)
        g2d.setFont(new Font("Inter", Font.BOLD, 9));
        String label = type.toUpperCase().replace("/TYPHOON", "");
        int labelWidth = g2d.getFontMetrics().stringWidth(label);
        
        // Label Background with Glassmorphism
        int lx = x - labelWidth/2 - 6;
        int ly = y + 18;
        int lw = labelWidth + 12;
        int lh = 18;
        
        g2d.setColor(new Color(15, 23, 42, 230)); // Darker technical background
        g2d.fillRoundRect(lx, ly, lw, lh, 4, 4);
        
        // Accent line on top of label
        g2d.setColor(color);
        g2d.fillRect(lx, ly, lw, 2);
        
        g2d.setColor(Color.WHITE);
        g2d.drawString(label, x - labelWidth/2, ly + 13);
    }
    
    private JPanel createOverlayButton() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setOpaque(false);
        
        overlayButton = new JButton("<html><center>📡<br><b>OPEN OPERATIONS HUB</b></center></html>") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                
                // Mission Control Style Button
                boolean isRolling = getModel().isRollover();
                Color base = isRolling ? new Color(14, 165, 233) : new Color(3, 105, 161);
                
                g2d.setColor(new Color(base.getRed(), base.getGreen(), base.getBlue(), 200));
                g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                
                g2d.setColor(new Color(255, 255, 255, 200));
                g2d.setStroke(new BasicStroke(2));
                g2d.drawRoundRect(1, 1, getWidth() - 2, getHeight() - 2, 12, 12);
                
                g2d.dispose();
                super.paintComponent(g);
            }
        };
        
        overlayButton.setFont(new Font("Segoe UI", Font.BOLD, 14));
        overlayButton.setForeground(Color.WHITE);
        overlayButton.setFocusPainted(false);
        overlayButton.setBorderPainted(false);
        overlayButton.setContentAreaFilled(false);
        overlayButton.setPreferredSize(new Dimension(240, 70));
        overlayButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        overlayButton.addActionListener(e -> openInteractiveMap());
        
        panel.add(overlayButton);
        return panel;
    }
    
    private String getMapboxToken() {
        try {
            io.github.cdimascio.dotenv.Dotenv dotenv = io.github.cdimascio.dotenv.Dotenv.configure().ignoreIfMissing().load();
            String token = dotenv.get("MAPBOX_ACCESS_TOKEN");
            if (token != null) return token;
        } catch (Exception e) {}
        return "";
    }

    private void openInteractiveMap() {
        try {
            String htmlAsset = "/com/barangay/assets/disaster-map-web.html";
            String geoJsonAsset = "/com/barangay/assets/barangay-santa-lucia-qc.geojson";
            
            java.nio.file.Path tempDir = Files.createTempDirectory("barangay_map");
            java.nio.file.Path htmlPath = tempDir.resolve("disaster-map-web.html");
            java.nio.file.Path geoJsonPath = tempDir.resolve("barangay-santa-lucia-qc.geojson");
            
            try (InputStream htmlIn = getClass().getResourceAsStream(htmlAsset);
                 InputStream geoIn = getClass().getResourceAsStream(geoJsonAsset)) {
                
                if (htmlIn != null && geoIn != null) {
                    Files.copy(geoIn, geoJsonPath, StandardCopyOption.REPLACE_EXISTING);
                    String htmlContent = new String(htmlIn.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
                    
                    disasterService.refreshData();
                    String liveGeoJSON = disasterService.toGeoJSON();
                    String mapboxToken = getMapboxToken();
                    
                    // Injecting live data with color pass-through
                    String injectedData = "const localData = " + liveGeoJSON + ".features.map(f => ({\n" +
                        "                title: f.properties.affectedArea + ' - ' + f.properties.disasterType,\n" +
                        "                desc: f.properties.description,\n" +
                        "                coords: f.geometry.coordinates,\n" +
                        "                severity: f.properties.severity,\n" +
                        "                source: f.properties.reportedBy,\n" +
                        "                color: f.properties.color\n" +
                        "            }));\n";
                    
                    htmlContent = htmlContent.replace("const local = [", injectedData + "            const local = [");
                    htmlContent = htmlContent.replace("local.forEach(d => {", "localData.concat(local).forEach(d => {");
                    
                    // Also inject the Mapbox token
                    htmlContent = htmlContent.replace("YOUR_MAPBOX_ACCESS_TOKEN_HERE", mapboxToken);
                    
                    Files.write(htmlPath, htmlContent.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                    Desktop.getDesktop().browse(htmlPath.toUri());
                }
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }
}

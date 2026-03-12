package com.barangay.components;

import com.barangay.services.DisasterService;
import io.github.cdimascio.dotenv.Dotenv;
import javafx.application.Platform;
import javafx.embed.swing.JFXPanel;
import javafx.scene.Scene;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;

import javax.swing.*;
import java.awt.*;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.Timer;
import java.util.TimerTask;

/**
 * Mapbox Disaster Monitoring Map Component
 * Embeds Mapbox GL JS map in Swing application using JavaFX WebView
 */
public class DisasterMapPanel extends JPanel {
    
    private JFXPanel jfxPanel;
    private WebEngine webEngine;
    private DisasterService disasterService;
    private Timer refreshTimer;
    
    // Mapbox access token (load from .env file or environment variable)
    private static final String MAPBOX_TOKEN = getMapboxToken();
    
    private static String getMapboxToken() {
        try {
            // Try to load from .env file first
            Dotenv dotenv = Dotenv.configure().ignoreIfMissing().load();
            String token = dotenv.get("MAPBOX_ACCESS_TOKEN");
            if (token != null && !token.isEmpty()) {
                System.out.println("✅ Mapbox token loaded from .env file");
                return token;
            }
        } catch (Exception e) {
            System.out.println("⚠️ Could not load .env file: " + e.getMessage());
        }
        
        // Fallback to environment variable
        String envToken = System.getenv("MAPBOX_ACCESS_TOKEN");
        if (envToken != null && !envToken.isEmpty()) {
            System.out.println("✅ Mapbox token loaded from environment variable");
            return envToken;
        }
        
        // Last resort: hardcoded token (REMOVE IN PRODUCTION - USE .env FILE)
        System.out.println("⚠️ Mapbox token not found in .env or environment variables");
        return null;
    }
    
    public DisasterMapPanel() {
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);
        
        // Initialize disaster service
        disasterService = DisasterService.getInstance();
        
        // Initialize JavaFX
        initializeJavaFX();
        
        // Start auto-refresh timer (every 5 minutes)
        startAutoRefresh();
    }
    
    /**
     * Initialize JavaFX WebView
     */
    private void initializeJavaFX() {
        // Create JFXPanel (this initializes JavaFX toolkit)
        jfxPanel = new JFXPanel();
        jfxPanel.setBackground(new Color(240, 240, 240)); // Light gray background for visibility
        add(jfxPanel, BorderLayout.CENTER);
        
        System.out.println("🎨 JFXPanel created with visible background");
        
        // Initialize JavaFX components on JavaFX thread
        Platform.runLater(() -> {
            try {
                // Create WebView
                WebView webView = new WebView();
                webEngine = webView.getEngine();
                
                // Enable JavaScript
                webEngine.setJavaScriptEnabled(true);
                
                // Load HTML content
                String htmlContent = loadMapHTML();
                
                // Replace Mapbox token in HTML
                if (MAPBOX_TOKEN != null && !MAPBOX_TOKEN.isEmpty()) {
                    htmlContent = htmlContent.replace("YOUR_MAPBOX_ACCESS_TOKEN_HERE", MAPBOX_TOKEN);
                } else {
                    System.err.println("⚠️ WARNING: MAPBOX_ACCESS_TOKEN not set in environment variables!");
                    System.err.println("   Please set it using: export MAPBOX_ACCESS_TOKEN=your_token_here");
                }
                
                // Load HTML into WebView
                webEngine.loadContent(htmlContent);
                
                // Wait for page to load, then send initial data
                webEngine.getLoadWorker().stateProperty().addListener((obs, oldState, newState) -> {
                    if (newState == javafx.concurrent.Worker.State.SUCCEEDED) {
                        System.out.println("✅ Mapbox map loaded successfully");
                        updateMapData();
                    }
                });
                
                // Create scene and set it
                Scene scene = new Scene(webView);
                jfxPanel.setScene(scene);
                
                System.out.println("✅ JavaFX WebView initialized");
                
            } catch (Exception e) {
                System.err.println("❌ Error initializing JavaFX WebView: " + e.getMessage());
                e.printStackTrace();
            }
        });
    }
    
    /**
     * Load HTML content from resources
     */
    private String loadMapHTML() {
        try {
            InputStream is = getClass().getResourceAsStream("/mapbox-disaster-map.html");
            if (is == null) {
                System.err.println("❌ Could not find mapbox-disaster-map.html in resources");
                return getDefaultHTML();
            }
            
            BufferedReader reader = new BufferedReader(new InputStreamReader(is));
            StringBuilder html = new StringBuilder();
            String line;
            
            while ((line = reader.readLine()) != null) {
                html.append(line).append("\n");
            }
            
            reader.close();
            
            String htmlContent = html.toString();
            
            // DEBUG: Check if we have the correct coordinates
            if (htmlContent.contains("121.0532961, 14.7073111")) {
                System.out.println("✅ HTML loaded with SANTA LUCIA coordinates (121.0532961, 14.7073111)");
            } else if (htmlContent.contains("121.0250, 14.6050")) {
                System.err.println("⚠️ HTML loaded with OLD PLACEHOLDER coordinates (121.0250, 14.6050)");
                System.err.println("⚠️ The HTML file in target/classes is outdated!");
            } else {
                System.err.println("⚠️ Could not find expected coordinates in HTML");
            }
            
            // Add cache-busting meta tag to prevent WebView caching
            htmlContent = htmlContent.replace("<head>", 
                "<head>\n<meta http-equiv=\"Cache-Control\" content=\"no-cache, no-store, must-revalidate\">\n" +
                "<meta http-equiv=\"Pragma\" content=\"no-cache\">\n" +
                "<meta http-equiv=\"Expires\" content=\"0\">");
            
            return htmlContent;
            
        } catch (Exception e) {
            System.err.println("❌ Error loading HTML: " + e.getMessage());
            e.printStackTrace();
            return getDefaultHTML();
        }
    }
    
    /**
     * Get default HTML if file not found
     */
    private String getDefaultHTML() {
        return "<html><body><h1>Error: Map HTML not found</h1></body></html>";
    }
    
    /**
     * Update map with latest disaster data
     */
    public void updateMapData() {
        Platform.runLater(() -> {
            try {
                // Get disaster data as GeoJSON
                String geojson = disasterService.toGeoJSON();
                
                // Escape for JavaScript (escape backslashes first, then quotes)
                geojson = geojson.replace("\\", "\\\\");
                geojson = geojson.replace("'", "\\'");
                geojson = geojson.replace("\n", "");
                geojson = geojson.replace("\r", "");
                
                // Call JavaScript function to update map
                String script = String.format("updateFromJava('%s');", geojson);
                webEngine.executeScript(script);
                
                System.out.println("✅ Map data updated");
                
            } catch (Exception e) {
                System.err.println("❌ Error updating map data: " + e.getMessage());
                e.printStackTrace();
            }
        });
    }
    
    /**
     * Start auto-refresh timer
     */
    private void startAutoRefresh() {
        refreshTimer = new Timer("DisasterMapRefresh", true);
        
        // Refresh every 5 minutes (300,000 ms)
        refreshTimer.scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() {
                System.out.println("🔄 Auto-refreshing disaster data...");
                
                // Refresh data from external APIs
                disasterService.refreshData();
                
                // Update map
                updateMapData();
            }
        }, 60000, 300000); // First refresh after 1 minute, then every 5 minutes
        
        System.out.println("✅ Auto-refresh timer started (every 5 minutes)");
    }
    
    /**
     * Stop auto-refresh timer
     */
    public void stopAutoRefresh() {
        if (refreshTimer != null) {
            refreshTimer.cancel();
            System.out.println("⏹️ Auto-refresh timer stopped");
        }
    }
    
    /**
     * Manually refresh disaster data
     */
    public void refresh() {
        System.out.println("🔄 Manual refresh triggered");
        disasterService.refreshData();
        updateMapData();
    }
    
    /**
     * Cleanup when panel is disposed
     */
    public void dispose() {
        stopAutoRefresh();
        Platform.runLater(() -> {
            if (webEngine != null) {
                webEngine.load(null);
            }
        });
    }
}

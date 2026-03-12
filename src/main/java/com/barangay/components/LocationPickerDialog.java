package com.barangay.components;

import com.barangay.services.DisasterService;
import com.barangay.utils.SupabaseClient;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import io.github.cdimascio.dotenv.Dotenv;

import javax.swing.*;
import java.awt.*;
import java.io.*;
import java.net.InetSocketAddress;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

/**
 * A dialog that launches an external browser for precise location pinning.
 * Uses a tiny local server to receive the coordinates back from the browser.
 */
public class LocationPickerDialog extends JDialog {

    public interface LocationCallback {
        void onLocationPicked(double lat, double lng, String address);
    }

    private LocationCallback callback;
    private HttpServer server;
    private int port;
    private boolean received = false;
    private String htmlAsset = "/location-picker.html"; // Default

    public LocationPickerDialog(Frame parent, LocationCallback callback) {
        this(parent, "/location-picker.html", callback);
    }

    public LocationPickerDialog(Frame parent, String htmlAsset, LocationCallback callback) {
        this(parent, "Manual Location Picker", htmlAsset, callback);
    }

    public LocationPickerDialog(Frame parent, String title, String htmlAsset, LocationCallback callback) {
        super(parent, title, true);
        this.callback = callback;
        this.htmlAsset = htmlAsset;

        // Visual "Awaiting" panel
        setSize(400, 250);
        setLocationRelativeTo(parent);
        setLayout(new BorderLayout());
        getContentPane().setBackground(new Color(13, 17, 23));

        JPanel panel = new JPanel(new GridBagLayout());
        panel.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridwidth = GridBagConstraints.REMAINDER;
        gbc.insets = new Insets(10, 20, 10, 20);

        JLabel statusLabel = new JLabel("🛰️ " + title.toUpperCase());
        statusLabel.setForeground(htmlAsset.contains("announcement") ? new Color(16, 185, 129) : new Color(56, 189, 248));
        statusLabel.setFont(new Font("Arial", Font.BOLD, 18));
        panel.add(statusLabel, gbc);

        JLabel descLabel = new JLabel("<html><center>The interactive " + (htmlAsset.contains("announcement") ? "venue search" : "map picker") + " has opened in your browser.<br>Select a location there and click Confirm.</center></html>");
        descLabel.setForeground(Color.GRAY);
        descLabel.setHorizontalAlignment(JLabel.CENTER);
        panel.add(descLabel, gbc);

        JButton cancelBtn = new JButton("Cancel Mapping");
        cancelBtn.addActionListener(e -> stopAndClose());
        panel.add(cancelBtn, gbc);

        add(panel, BorderLayout.CENTER);

        startLocalServer();
        launchBrowser();
    }

    private void startLocalServer() {
        try {
            // Find an available port
            server = HttpServer.create(new InetSocketAddress(0), 0);
            port = server.getAddress().getPort();
            
            server.createContext("/picked", new HttpHandler() {
                @Override
                public void handle(HttpExchange exchange) throws IOException {
                    try {
                        System.out.println("🔵 Received coordinate request from browser");
                        String query = exchange.getRequestURI().getQuery();
                        System.out.println("Query string: " + query);
                        double lat = 0, lng = 0;
                        String address = "Unknown Location";
                        
                        if (query != null) {
                            for (String param : query.split("&")) {
                                String[] pair = param.split("=");
                                if (pair.length > 1) {
                                    String key = pair[0];
                                    String value = java.net.URLDecoder.decode(pair[1], "UTF-8");
                                    if (key.equals("lat")) lat = Double.parseDouble(value);
                                    if (key.equals("lng")) lng = Double.parseDouble(value);
                                    if (key.equals("address")) address = value;
                                }
                            }
                        }

                        final double finalLat = lat;
                        final double finalLng = lng;
                        final String finalAddress = address;
                        System.out.println("📍 Parsed coordinates: " + finalLat + ", " + finalLng + " | Address: " + finalAddress);

                        String response = "<html><body style='background:#0b0e14;color:#38bdf8;font-family:sans-serif;display:flex;justify-content:center;align-items:center;height:100vh;flex-direction:column;'>" +
                                "<h1>✅ Location Locked!</h1>" +
                                "<p style='font-size:18px;'>📍 " + finalAddress + "</p>" +
                                "<p style='font-size:14px; color:#94a3b8;'>Coordinates: " + String.format("%.6f", lat) + ", " + String.format("%.6f", lng) + "</p>" +
                                "<p style='color:#94a3b8;'>Data has been synchronized with the form.</p>" +
                                "<p style='color:#94a3b8;'>You can close this tab now.</p>" +
                                "</body></html>";
                        
                        byte[] responseBytes = response.getBytes(java.nio.charset.StandardCharsets.UTF_8);
                        exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
                        exchange.sendResponseHeaders(200, responseBytes.length);
                        try (OutputStream os = exchange.getResponseBody()) {
                            os.write(responseBytes);
                        }

                        // Only process the first valid coordinate reception
                        if (!received) {
                            received = true;
                            System.out.println("✅ Calling callback with data...");
                            SwingUtilities.invokeLater(() -> {
                                try {
                                    System.out.println("🔄 Executing callback on EDT...");
                                    if (callback != null) {
                                        callback.onLocationPicked(finalLat, finalLng, finalAddress);
                                        System.out.println("✅ Callback executed successfully!");
                                    } else {
                                        System.err.println("❌ Callback is null!");
                                    }
                                    stopAndClose();
                                } catch (Exception ex) {
                                    System.err.println("❌ Error in callback execution:");
                                    ex.printStackTrace();
                                }
                            });
                        } else {
                            System.out.println("⚠️ Duplicate request ignored (already processed)");
                        }
                    } catch (Exception e) {
                        System.err.println("❌ Error handling request: " + e.getMessage());
                        e.printStackTrace();
                        String errorMsg = "Internal Server Error";
                        byte[] errorBytes = errorMsg.getBytes(java.nio.charset.StandardCharsets.UTF_8);
                        exchange.sendResponseHeaders(500, errorBytes.length);
                        try (OutputStream os = exchange.getResponseBody()) {
                            os.write(errorBytes);
                        }
                    }
                }
            });
            
            server.start();
            System.out.println("✅ Pick-Link Server active on port: " + port);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void launchBrowser() {
        try {
            java.nio.file.Path tempDir = Files.createTempDirectory("barangay_picker");
            // Add timestamp to force browser to load fresh file instead of cache
            String timestamp = String.valueOf(System.currentTimeMillis());
            String tempFileName = htmlAsset.substring(htmlAsset.lastIndexOf("/") + 1).replace(".html", "") + "-" + timestamp + ".html";
            java.nio.file.Path htmlPath = tempDir.resolve(tempFileName);

            try (InputStream is = getClass().getResourceAsStream(htmlAsset)) {
                if (is != null) {
                    byte[] encoded = is.readAllBytes();
                    String html = new String(encoded, java.nio.charset.StandardCharsets.UTF_8);

                    // Inject Tokens and Port
                    String mapboxToken = getMapboxToken();
                    String googleKey = ""; // You can pull from .env if available in future
                    
                    
                    // Only inject disaster data for disaster report picker, not announcement picker
                    boolean isDisasterPicker = htmlAsset.contains("location-picker.html");
                    String liveGeoJSON = "null";
                    
                    if (isDisasterPicker) {
                        DisasterService.getInstance().refreshData();
                        liveGeoJSON = DisasterService.getInstance().toGeoJSON();
                    }

                    String bridgeUrl = "fetch('http://127.0.0.1:' + " + port + " + '/picked?lat=' + lat + '&lng=' + lng + '&address=' + encodeURIComponent(addr))" +
                                       ".then(() => { if(typeof showSuccessAlert === 'function') showSuccessAlert(); else alert('✅ Location synced!'); });";
                    
                    html = html.replace("YOUR_MAPBOX_ACCESS_TOKEN_HERE", mapboxToken);
                    html = html.replace("YOUR_GOOGLE_KEY_HERE", googleKey);
                    
                    // Flexible Disaster Data replacement
                    if (html.contains("let EXISTING_DISASTERS = null;")) {
                        html = html.replace("let EXISTING_DISASTERS = null;", "let EXISTING_DISASTERS = " + liveGeoJSON + ";");
                    } else {
                        html = html.replace("const EXISTING_DISASTERS = null;", "const EXISTING_DISASTERS = " + liveGeoJSON + ";");
                    }
                    
                    html = html.replace("/*JAVA_BRIDGE_PLACEHOLDER*/", bridgeUrl);
                    html = html.replace("/*RE-INJECTED_VIA_JAVA*/", bridgeUrl);

                    Files.write(htmlPath, html.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                    System.out.println("✅ Map picker HTML written to: " + htmlPath);
                    System.out.println("🔗 Server listening on port: " + port);
                    Desktop.getDesktop().browse(htmlPath.toUri());
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void stopAndClose() {
        if (server != null) server.stop(0);
        dispose();
    }

    private String getMapboxToken() {
        try {
            Dotenv dotenv = Dotenv.configure().ignoreIfMissing().load();
            String token = dotenv.get("MAPBOX_ACCESS_TOKEN");
            if (token != null) return token;
        } catch (Exception e) {}
        return "";
    }
}

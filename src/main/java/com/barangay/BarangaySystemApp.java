package com.barangay;

import com.barangay.components.SidebarPanel;
import com.barangay.utils.InactivityMonitor;
import com.formdev.flatlaf.FlatLightLaf;
import javax.swing.*;
import java.awt.*;

/**
 * Main Application Frame
 * Manages page switching using CardLayout
 * Sidebar only visible after successful login
 */
public class BarangaySystemApp extends JFrame {
    private static final long serialVersionUID = 1L;
    private CardLayout cardLayout;
    private JPanel contentPanel;
    private JPanel mainPanel;
    private SidebarPanel sidebarPanel;
    private boolean isLoggedIn = false;
    private boolean isFullScreen = true; // ⭐ Track full screen state
    
    private java.util.Set<String> createdPages = new java.util.HashSet<>();

    public BarangaySystemApp() {
        setTitle("Barangay System");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        
        // ⭐ Initialize window state: Full screen borderless by default
        setUndecorated(true);
        setResizable(false);
        setExtendedState(JFrame.MAXIMIZED_BOTH);
        
        setLayout(new BorderLayout());
        
        // Create main panel that will hold sidebar + content
        mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBackground(Color.WHITE);
        
        // Add CardLayout for page switching
        cardLayout = new CardLayout();
        contentPanel = new JPanel(cardLayout);
        contentPanel.setBackground(Color.WHITE);
        
        // Show login page initially
        add(contentPanel, BorderLayout.CENTER);
        showPage("LOGIN");
        
        // ⭐ Add F11 key listener to toggle full screen
        setupFullScreenToggle();
        
        setVisible(true);
    }
    
    /**
     * Set up F11 key listener to toggle between true full-screen and windowed-maximized
     */
    private void setupFullScreenToggle() {
        // We use KeyboardFocusManager to capture the F11 key regardless of which component has focus
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(e -> {
            if (e.getID() == java.awt.event.KeyEvent.KEY_PRESSED && e.getKeyCode() == java.awt.event.KeyEvent.VK_F11) {
                toggleFullScreen();
                return true; // Consume the event
            }
            return false;
        });
    }

    /**
     * Toggles between borderless full-screen and bordered maximized window
     */
    public void toggleFullScreen() {
        isFullScreen = !isFullScreen;
        
        // Hide temporarily to change decoration
        setVisible(false);
        dispose(); 
        
        // Remove exclusive mode if it was active
        GraphicsDevice gd = GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice();
        gd.setFullScreenWindow(null);
        
        setUndecorated(isFullScreen);
        setResizable(!isFullScreen);
        
        if (isFullScreen) {
            setExtendedState(JFrame.MAXIMIZED_BOTH);
        } else {
            setExtendedState(JFrame.MAXIMIZED_BOTH);
        }
        
        // Bring back and ensure it is active
        setVisible(true);
        toFront();
        requestFocus();
        
        // Force layout refresh
        revalidate();
        repaint();
    }
    
    /**
     * Called when user logs in successfully
     * Shows sidebar at full height with header only spanning content area
     */
    public void handleLogin() {
        isLoggedIn = true;
        
        remove(contentPanel);
        
        // ⭐ Create sidebar (full height on left)
        sidebarPanel = new SidebarPanel(this);
        
        // ⭐ Create panel for header + content (on right side)
        JPanel rightPanel = new JPanel(new BorderLayout());
        rightPanel.setBackground(Color.WHITE);
        
        // Header only spans the content area (not over sidebar)
        com.barangay.components.HeaderPanel headerPanel = new com.barangay.components.HeaderPanel();
        rightPanel.add(headerPanel, BorderLayout.NORTH);
        
        rightPanel.add(contentPanel, BorderLayout.CENTER);
        
        // Add sidebar (full height) and right panel
        mainPanel.removeAll();
        mainPanel.add(sidebarPanel, BorderLayout.WEST); // ⭐ Sidebar full height on left
        mainPanel.add(rightPanel, BorderLayout.CENTER); // ⭐ Header + content on right
        
        // Add the restructured mainPanel
        add(mainPanel, BorderLayout.CENTER);
        
        // Refresh the frame
        revalidate();
        repaint();
        
        // Show dashboard after login
        showPage("DASHBOARD");
        
        // ⭐ Start inactivity monitoring with user-defined timeout
        int userTimeout = com.barangay.models.UserSession.getInstance().getSessionTimeout();
        InactivityMonitor monitor = InactivityMonitor.getInstance();
        monitor.setTimeout(userTimeout);
        monitor.startMonitoring(this, () -> {
            logout();
        });
    }
    
    /**
     * Switch between pages - Lazy Loading implementation
     */
    public void showPage(String pageName) {
        if (!createdPages.contains(pageName)) {
            JPanel page = null;
            switch(pageName) {
                case "LOGIN": page = new com.barangay.pages.LoginPage(this); break;
                case "DASHBOARD": page = new com.barangay.pages.DashboardPage(); break;
                case "RESIDENTS": page = new com.barangay.pages.ResidentsPage(); break;
                case "APPROVAL": page = new com.barangay.pages.ApprovalPage(); break;
                case "INVENTORY": page = new com.barangay.pages.InventoryPage(); break;
                case "DISASTER": page = new com.barangay.pages.DisasterReportPage(); break;
                case "ANNOUNCEMENTS": page = new com.barangay.pages.AnnouncementsPage(); break;
                case "RELEASING": page = new com.barangay.pages.ReleasingPage(); break;
                case "DONATIONS": page = new com.barangay.pages.DonationsPage(); break;
                case "SETTINGS": page = new com.barangay.pages.AccountSettingsPage(this); break;
                case "ADD_STAFF": page = new com.barangay.pages.AddStaffPage(); break;
                case "HISTORY": page = new com.barangay.pages.HistoryPage(); break;
                case "ADMIN_ANNOUNCEMENTS": page = new com.barangay.pages.AdminAnnouncementsPage(); break;
                case "ADMIN_SETTINGS": page = new com.barangay.pages.AdminSettingsPage(this); break;
                case "EVACUATION": page = new com.barangay.pages.EvacuationPage(); break;
            }
            if (page != null) {
                contentPanel.add(page, pageName);
                createdPages.add(pageName);
            }
        }
        cardLayout.show(contentPanel, pageName);
    }
    
    /**
     * Logout functionality
     * Efficiently resets the app without massive re-initialization
     */
    public void logout() {
        isLoggedIn = false;
        
        // Stop inactivity monitoring
        InactivityMonitor.getInstance().stopMonitoring();
        
        // Clear user session
        com.barangay.models.UserSession.getInstance().logout();

        // Restore Layout: Remove mainPanel (with sidebar) and put contentPanel back at root
        remove(mainPanel);
        add(contentPanel, BorderLayout.CENTER);
        
        // Optimization: Clear all created pages except Login to refresh state on next login
        // but keep the Login page to avoid re-creation lag
        contentPanel.removeAll();
        createdPages.clear();
        
        revalidate();
        repaint();

        // Show login page again (will be re-created by showPage)
        showPage("LOGIN");
    }

    public boolean isLoggedIn() {
        return isLoggedIn;
    }
    
    public static void main(String[] args) {
        // ⭐ Initialize FlatLaf BEFORE creating any Swing components
        try {
            FlatLightLaf.setup(); // Modern light theme
            
            // ⭐ Customize FlatLaf for modern table appearance
            UIManager.put("Table.showHorizontalLines", false);  // No horizontal lines
            UIManager.put("Table.showVerticalLines", false);    // No vertical lines
            UIManager.put("Table.intercellSpacing", new Dimension(0, 0)); // No cell spacing
            
            // Rounded corners for components
            UIManager.put("Button.arc", 10);
            UIManager.put("Component.arc", 10);
            UIManager.put("TextComponent.arc", 10);
            UIManager.put("Table.arc", 20);  // Rounded table corners
            
            // Modern scrollbars
            UIManager.put("ScrollBar.showButtons", false);
            UIManager.put("ScrollBar.width", 12);
            UIManager.put("ScrollBar.trackArc", 999);
            UIManager.put("ScrollBar.thumbArc", 999);
            
            // Panel styling
            UIManager.put("Panel.arc", 20);  // Rounded panel corners
            
        } catch (Exception ex) {
            System.err.println("Failed to initialize FlatLaf");
            ex.printStackTrace();
        }
        
        // ⭐ Initialize OpenCV and Webcam Driver (Graceful Fallback)
        try {
            nu.pattern.OpenCV.loadShared();
            
            // On Windows, the default driver is often more stable than the OpenCV driver for this library.
            // We only force the OpenCV driver on macOS to fix specific compatibility issues there.
            String osName = System.getProperty("os.name").toLowerCase();
            if (osName.contains("mac")) {
                try {
                    Class<?> driverClass = Class.forName("com.github.sarxos.webcam.ds.opencv.OpenCVDriver");
                    com.github.sarxos.webcam.Webcam.setDriver((com.github.sarxos.webcam.WebcamDriver) driverClass.getDeclaredConstructor().newInstance());
                    System.out.println("✅ Camera: OpenCV Desktop Driver initialized (Required for macOS).");
                } catch (Exception ex) {
                    System.err.println("⚠️ Camera: Failed to load OpenCV driver for webcam. Using default.");
                }
            } else {
                System.out.println("ℹ️ Camera: Using Default System Driver (More stable on Windows/Linux).");
            }
        } catch (Throwable e) {
            System.err.println("⚠️ Camera: OpenCV Core failed to load. Face ID may not work, but basic camera should.");
        }
        
        // ⭐ Launch directly to avoid white screen delay
        SwingUtilities.invokeLater(() -> {
            new BarangaySystemApp();
        });
    }
}

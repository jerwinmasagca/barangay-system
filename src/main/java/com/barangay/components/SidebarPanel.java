package com.barangay.components;

import com.barangay.BarangaySystemApp;
import com.barangay.utils.UIHelper;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.awt.RenderingHints;

public class SidebarPanel extends JPanel {
    private JButton[] navButtons;
    private BarangaySystemApp app;
    private JLabel versionLabel;
    private JPanel menuPanel;
    private JPanel bottomPanel;
    private JPanel logoPanel;
    private JLabel logoIcon;
    private JLabel logoText;
    private JButton currentActiveButton; 
    
    // ⭐ Icon Cache to prevent redundant scaling (Performance boost)
    private static final java.util.Map<String, ImageIcon> iconCache = new java.util.HashMap<>();

    // ⭐ Updated color theme to match reference design
    private final Color hoverColor = Color.decode("#CAEDF5"); // Light blue for hover
    private final Color activeColor = Color.decode("#CAEDF5"); // Light blue for active
    private final Color defaultColor = Color.WHITE; // Clean white background
    
    // ⭐ Collapsible sidebar dimensions
    private static final int COLLAPSED_WIDTH = 70;
    private static final int EXPANDED_WIDTH = 250;
    private boolean isExpanded = false;
    
    // ⭐ Animation timer
    private Timer animationTimer;
    private int currentWidth = COLLAPSED_WIDTH;
    
    // ⭐ Store menu items for dynamic text restoration
    private String[] currentMenuItems;

    public SidebarPanel(BarangaySystemApp app) {
        this.app = app;

        setLayout(new BorderLayout());
        setBackground(Color.WHITE); // Updated to white
        setPreferredSize(new Dimension(COLLAPSED_WIDTH, 0));
        
        // ⭐ Add shadow border for visual separation
        setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 0, 2, new Color(220, 220, 220)), // Right border
            new EmptyBorder(20, 5, 20, 5) // Reduced inner padding for collapsed state
        ));

        // ⭐ Add hover listeners to expand/collapse
        // We use a MouseAdapter that checks if the mouse actually left the sidebar area
        MouseAdapter hoverAdapter = new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                expandSidebar();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                // Use a more robust check: convert point to SidebarPanel coordinates
                // to see if cursor is genuinely outside the sidebar area
                Point p = e.getPoint();
                if (!contains(p)) {
                    collapseSidebar();
                }
            }
        };
        addMouseListener(hoverAdapter);

        // ⭐ LOGO PANEL at the top
        logoPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 25)); // Center by default (collapsed)
        logoPanel.setBackground(Color.WHITE);
        logoPanel.setPreferredSize(new Dimension(COLLAPSED_WIDTH, 97));
        logoPanel.addMouseListener(hoverAdapter); 
        
        // Logo icon - proportionally scaled to fix compression and increase height
        try {
            ImageIcon rawLogo = new ImageIcon(getClass().getResource("/com/barangay/assets/logo.png"));
            // -1 as width preserves the original aspect ratio relative to the 55 height
            Image scaledLogoImg = rawLogo.getImage().getScaledInstance(-1, 55, Image.SCALE_SMOOTH);
            logoIcon = new JLabel(new ImageIcon(scaledLogoImg));
        } catch (Exception e) {
            // Fallback if direct resource load fails for some reason
            Image scaledLogoImg = UIHelper.loadIcon(getClass(), "/com/barangay/assets/logo.png", 55, 55);
            logoIcon = new JLabel(new ImageIcon(scaledLogoImg));
        }
        logoPanel.add(logoIcon);
        
        // Logo text "DAWNASYON" - hidden initially
        logoText = new JLabel("DAWNASYON");
        logoText.setFont(new Font("Poppins", Font.BOLD, 16));
        logoText.setForeground(Color.decode("#2F8A9F")); // Teal text on white background
        logoText.setVisible(false); // Hidden in collapsed state
        logoPanel.add(logoText);
        
        add(logoPanel, BorderLayout.NORTH);

        // MAIN MENU PANEL (without Logout)
        menuPanel = new JPanel();
        menuPanel.setBackground(Color.WHITE);
        menuPanel.setBorder(new EmptyBorder(20, 0, 0, 0));
        menuPanel.addMouseListener(hoverAdapter); // ⭐ Consistent expansion

        // ⭐ RBAC: Get current user role to determine menu items
        com.barangay.models.UserSession session = com.barangay.models.UserSession.getInstance();
        boolean isAdmin = session.isAdmin();
        
        String[] menuItems;
        String[] pageNames;
        String[] iconFiles;
        
        if (isAdmin) {
            // ⭐ ADMIN MENU (6 items)
            menuItems = new String[]{
                "Dashboard",
                "Add Staff",
                "Inventory",
                "Announcements",
                "History",
                "Settings"
            };
            
            pageNames = new String[]{
                "DASHBOARD",
                "ADD_STAFF",
                "INVENTORY",
                "ADMIN_ANNOUNCEMENTS",
                "HISTORY",
                "ADMIN_SETTINGS"
            };
            
            iconFiles = new String[]{
                "dashboard icon1.png",
                "approval1.png",  // Reusing approval icon for Add Staff
                "inventoryicon1.png",
                "announcement icon1.png",
                "disaster-report icon1.png", // Reusing disaster icon for History
                "account setting icon1.png"
            };
        } else {
            // ⭐ STAFF MENU (9 items)
            menuItems = new String[]{
                "Dashboard",
                "Residents", // Added here
                "Approval",
                "Inventory",
                "Disaster Report",
                "Announcements",
                "Evacuation",
                "Releasing",
                "Donations",
                "Account Settings"
            };
            
            pageNames = new String[]{
                "DASHBOARD",
                "RESIDENTS", // Added here
                "APPROVAL",
                "INVENTORY",
                "DISASTER",
                "ANNOUNCEMENTS",
                "EVACUATION",
                "RELEASING",
                "DONATIONS",
                "SETTINGS"
            };
            
            iconFiles = new String[]{
                "dashboard icon1.png",
                "resident_profile", // Special identifier for custom painted icon
                "approval1.png",
                "inventoryicon1.png",
                "disaster-report icon1.png",
                "announcement icon1.png",
                "disaster-report icon1.png", // Using disaster icon for evacuation
                "releasing icon1.png",
                "donations icon1.png",
                "account setting icon1.png"
            };
        }
        
        // ⭐ Store menu items for text restoration
        this.currentMenuItems = menuItems;
        
        // Set grid layout based on number of menu items
        menuPanel.setLayout(new GridLayout(menuItems.length, 1, 0, 10));

        navButtons = new JButton[menuItems.length + 1]; // +1 for Logout

        for (int i = 0; i < menuItems.length; i++) {
            navButtons[i] = createNavButton(menuItems[i], pageNames[i], iconFiles[i]);
            menuPanel.add(navButtons[i]);
        }

        add(menuPanel, BorderLayout.CENTER);

        // BOTTOM PANEL for Logout + Version Text
        bottomPanel = new JPanel();
        bottomPanel.setLayout(new BorderLayout());
        bottomPanel.setBackground(Color.WHITE);
        bottomPanel.addMouseListener(hoverAdapter); // ⭐ Consistent expansion

        // Logout button
        navButtons[menuItems.length] = createNavButton("Logout", "LOGIN", "logouticon1.png");
        JPanel logoutPanel = new JPanel(new BorderLayout()); // Use BorderLayout to stretch
        logoutPanel.setName("logoutPanel"); 
        logoutPanel.setBackground(Color.WHITE);
        logoutPanel.add(navButtons[menuItems.length], BorderLayout.CENTER);
        bottomPanel.add(logoutPanel, BorderLayout.NORTH);

        // Version label
        versionLabel = new JLabel("<html>Smart Relief Distribution System<br>V. 1.0.0</html>");
        versionLabel.setForeground(Color.decode("#000000"));
        versionLabel.setFont(new Font("Poppins", Font.PLAIN, 10));
        versionLabel.setHorizontalAlignment(SwingConstants.CENTER);
        versionLabel.setBorder(new EmptyBorder(10, 0, 10, 0));
        versionLabel.setVisible(false); // ⭐ Hidden by default in collapsed state
        bottomPanel.add(versionLabel, BorderLayout.SOUTH);

        add(bottomPanel, BorderLayout.SOUTH);
    }
    
    // ⭐ Smooth expand animation
    private void expandSidebar() {
        if (isExpanded) return;
        isExpanded = true;
        
        if (animationTimer != null && animationTimer.isRunning()) {
            animationTimer.stop();
        }
        
        // ⭐ START ALIGNMENT UPDATES IMMEDIATELY
        ((FlowLayout)logoPanel.getLayout()).setAlignment(FlowLayout.LEFT);
        ((FlowLayout)logoPanel.getLayout()).setHgap(10);
        
        // Show button text and align left
        for (JButton btn : navButtons) {
            if (btn != null) {
                btn.setHorizontalAlignment(SwingConstants.LEFT);
                restoreButtonText(btn);
            }
        }

        animationTimer = new Timer(20, e -> { 
            if (currentWidth < EXPANDED_WIDTH) {
                currentWidth += 60; 
                if (currentWidth > EXPANDED_WIDTH) {
                    currentWidth = EXPANDED_WIDTH;
                }
                updateSidebarWidth();
            } else {
                animationTimer.stop();
                versionLabel.setVisible(true);
                logoText.setVisible(true);
                revalidate();
                repaint();
            }
        });
        animationTimer.start();
    }
    
    // ⭐ Smooth collapse animation
    private void collapseSidebar() {
        if (!isExpanded) return;
        isExpanded = false;
        versionLabel.setVisible(false); 
        logoText.setVisible(false); 
        
        if (animationTimer != null && animationTimer.isRunning()) {
            animationTimer.stop();
        }
        
        // ⭐ START ALIGNMENT UPDATES IMMEDIATELY
        ((FlowLayout)logoPanel.getLayout()).setAlignment(FlowLayout.CENTER);
        ((FlowLayout)logoPanel.getLayout()).setHgap(0);
        
        // Center icons and hide text
        for (JButton btn : navButtons) {
            if (btn != null) {
                btn.setHorizontalAlignment(SwingConstants.CENTER);
                btn.setText("");
            }
        }

        animationTimer = new Timer(20, e -> { 
            if (currentWidth > COLLAPSED_WIDTH) {
                currentWidth -= 60; 
                if (currentWidth < COLLAPSED_WIDTH) {
                    currentWidth = COLLAPSED_WIDTH;
                }
                updateSidebarWidth();
            } else {
                animationTimer.stop();
                revalidate();
                repaint();
            }
        });
        animationTimer.start();
    }
    
    // ⭐ Update sidebar width during animation
    private void updateSidebarWidth() {
        setPreferredSize(new Dimension(currentWidth, getHeight()));
        
        // ⭐ Update containers that might have fixed widths
        logoPanel.setPreferredSize(new Dimension(currentWidth, 97));
        
        revalidate();
        
        // Revalidate parent for frame layout update
        Container parent = getParent();
        if (parent != null) {
            parent.revalidate();
        }
        repaint();
        
        // Update button text visibility based on width (smoothly hide text)
        for (JButton btn : navButtons) {
            if (btn != null) {
                if (currentWidth < EXPANDED_WIDTH - 80) {
                    if (!"".equals(btn.getText())) {
                        btn.setText("");
                    }
                } else if (isExpanded) {
                    if ("".equals(btn.getText())) {
                        restoreButtonText(btn);
                    }
                }
            }
        }
    }
    
    // ⭐ Helper to restore button text
    private void restoreButtonText(JButton button) {
        for (int i = 0; i < navButtons.length - 1; i++) {
            if (navButtons[i] == button && i < currentMenuItems.length) {
                button.setText(currentMenuItems[i]);
                return;
            }
        }
        // Check if it's the logout button
        if (navButtons[navButtons.length - 1] == button) {
            button.setText("Logout");
        }
    }

    private JButton createNavButton(String text, String pageName, String iconFile) {
        ImageIcon icon = null;
        
        // ⭐ OPTIMIZATION: Check cache first to avoid slow image scaling on every creation
        if (iconCache.containsKey(iconFile)) {
            icon = iconCache.get(iconFile);
        } else if ("resident_profile".equals(iconFile)) {
            // ⭐ CUSTOM PAINTED ICON: Match resident suggestion profile look in teal
            int size = 30;
            BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2 = img.createGraphics();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            
            // White circle
            g2.setColor(Color.WHITE);
            g2.fillOval(0, 0, size, size);
            
            // Teal border
            g2.setColor(Color.decode("#2F8A9F"));
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawOval(0, 0, size - 1, size - 1);
            
            // Teal person silhouette
            g2.setColor(Color.decode("#2F8A9F"));
            g2.fillOval(size * 12/32, size * 8/32, size * 8/32, size * 8/32); // Head
            g2.fillArc(size * 6/32, size * 18/32, size * 20/32, size * 12/32, 0, 180); // Body
            
            g2.dispose();
            icon = new ImageIcon(img);
            iconCache.put(iconFile, icon);
        } else {
            icon = UIHelper.loadImageIcon(getClass(), "/com/barangay/assets/" + iconFile, 30, 30);
            iconCache.put(iconFile, icon); // Cache it!
        }

        JButton button = new JButton("", icon); 
        button.setBackground(defaultColor);
        button.setForeground(Color.DARK_GRAY);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(12, 10, 12, 10));
        button.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        button.setHorizontalAlignment(SwingConstants.CENTER); // ⭐ Center icons initially
        button.setIconTextGap(15);

        button.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent e) {
                expandSidebar(); // ⭐ Ensure sidebar expands when icon is hovered
                // Only apply hover color if this is NOT the active button
                if (button != currentActiveButton) {
                    button.setBackground(hoverColor);
                }
            }

            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
                // Robust exit detection: check if moved outside the entire SidebarPanel
                Point p = SwingUtilities.convertPoint(button, e.getPoint(), SidebarPanel.this);
                if (!SidebarPanel.this.contains(p)) {
                    collapseSidebar();
                }
                
                // Reset to default color if this is NOT the active button
                if (button != currentActiveButton) {
                    button.setBackground(defaultColor);
                }
            }
        });

        button.addActionListener(e -> {
            if (text.equals("Logout")) {
                app.logout();
            } else {
                app.showPage(pageName);
            }
            setActiveButton(button);
        });

        return button;
    }

    private void setActiveButton(JButton activeBtn) {
        currentActiveButton = activeBtn; // ⭐ Track the active button
        for (JButton btn : navButtons) {
            if (btn == activeBtn) {
                btn.setBackground(activeColor);
                btn.setForeground(Color.decode("#2F8A9F")); // ⭐ Teal text on light blue background
            } else {
                btn.setBackground(defaultColor);
                btn.setForeground(Color.DARK_GRAY); // ⭐ Dark gray text on default background
            }
        }
    }
}

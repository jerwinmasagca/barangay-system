package com.barangay.components;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Top Header Component - appears on all pages except login
 * Displays welcome message and staff profile
 */
public class HeaderPanel extends JPanel {
    public HeaderPanel() {
        setLayout(new BorderLayout());
        setBackground(Color.decode("#2F8A9F")); // ⭐ Updated to dark teal
        setPreferredSize(new Dimension(0, 97));
        
        // ⭐ No border needed with colored background
        setBorder(new EmptyBorder(20, 20, 20, 20));
        
        // ⭐ LEFT SIDE: Welcome message
        JLabel welcomeLabel = new JLabel("Welcome Back!");
        welcomeLabel.setFont(new Font("Arial", Font.BOLD, 20));
        welcomeLabel.setForeground(Color.WHITE); // Updated to white for dark background
        add(welcomeLabel, BorderLayout.WEST);
        
        // Right side: Profile section (Pill-shaped white panel)
        JPanel profileContainer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        profileContainer.setOpaque(false);
        
        JPanel pillPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 10)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Color.WHITE);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 40, 40);
                g2.dispose();
            }
        };
        pillPanel.setOpaque(false);
        pillPanel.setBorder(new EmptyBorder(0, 5, 0, 20));
        
        // ⭐ Logo on the left of the pill
        java.net.URL logoUrl = getClass().getResource("/com/barangay/assets/brgyLogo.png");
        if (logoUrl != null) {
            ImageIcon logoIcon = new ImageIcon(new ImageIcon(logoUrl).getImage().getScaledInstance(50, 35, Image.SCALE_SMOOTH));
            JLabel logoLabel = new JLabel(logoIcon);
            pillPanel.add(logoLabel);
        }
        
        // User name and role/barangay info
        com.barangay.models.UserSession session = com.barangay.models.UserSession.getInstance();
        String userName = session.isLoggedIn() ? session.getFullName() : "Staff Name";
        String userRole = "Barangay Sta. Lucia"; // As per design
        
        JPanel nameRolePanel = new JPanel();
        nameRolePanel.setLayout(new BoxLayout(nameRolePanel, BoxLayout.Y_AXIS));
        nameRolePanel.setBackground(new Color(0,0,0,0));
        nameRolePanel.setOpaque(false);
        
        JLabel nameLabel = new JLabel(userName);
        nameLabel.setFont(new Font("Arial", Font.BOLD, 16));
        nameLabel.setForeground(Color.BLACK);
        nameRolePanel.add(nameLabel);
        
        JLabel roleLabel = new JLabel(userRole);
        roleLabel.setFont(new Font("Arial", Font.PLAIN, 11));
        roleLabel.setForeground(new Color(100, 100, 100)); // Grey text
        nameRolePanel.add(roleLabel);
        
        pillPanel.add(nameRolePanel);
        profileContainer.add(pillPanel);
        
        add(profileContainer, BorderLayout.EAST);
    }
}

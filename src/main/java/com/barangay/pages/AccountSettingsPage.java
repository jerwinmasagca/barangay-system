package com.barangay.pages;

import com.barangay.BarangaySystemApp;
import com.barangay.utils.GradientPanel;
import com.barangay.utils.InactivityMonitor;
import com.barangay.utils.SupabaseAuth;
import com.barangay.utils.SupabaseClient;
import com.barangay.models.UserSession;
import com.barangay.models.UserRole;
import com.google.gson.JsonObject;
import com.formdev.flatlaf.FlatClientProperties;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;

/**
 * Account Settings Page
 * Features: Password management, Session timeout config, Face ID management
 */
public class AccountSettingsPage extends JPanel {
    private static final long serialVersionUID = 1L;

    private static final Color CUSTOM_TEAL = Color.decode("#2F8A9F");
    private static final Color LIGHT_BLUE_BG = new Color(232, 244, 248);
    
    private JPanel faceIdPanel;
    private JComboBox<String> timeoutCombo;
    private JLabel nameLabel, emailLabel, roleLabel;

    public AccountSettingsPage(BarangaySystemApp app) {
        setLayout(new BorderLayout());
        setBackground(Color.WHITE); // Page itself is white

        // MAIN WRAPPER
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.setBorder(new EmptyBorder(30, 40, 30, 40));

        // PAGE TITLE (Outside the blue background)
        JLabel pageTitle = new JLabel("ACCOUNT SETTINGS");
        pageTitle.setFont(new Font("Arial", Font.BOLD, 24));
        pageTitle.setBorder(new EmptyBorder(0, 0, 20, 0));
        wrapper.add(pageTitle, BorderLayout.NORTH);

        // BLUE CONTAINER FOR SETTINGS (Similar to other pages)
        JPanel blueContainer = new JPanel(new BorderLayout());
        blueContainer.setBackground(LIGHT_BLUE_BG);
        blueContainer.setBorder(new EmptyBorder(30, 30, 30, 30)); // Internal padding
        
        // CONTENT PANEL (Scrolled)
        JPanel settingsContent = new JPanel(new BorderLayout(25, 0));
        settingsContent.setOpaque(false);

        // --- LEFT COLUMN (Security & Session) ---
        JPanel leftColumn = new JPanel();
        leftColumn.setLayout(new BoxLayout(leftColumn, BoxLayout.Y_AXIS));
        leftColumn.setOpaque(false);

        // Section: Password Management
        leftColumn.add(createPasswordPanel());
        leftColumn.add(Box.createVerticalStrut(25));

        // Section: Session Settings
        leftColumn.add(createSessionPanel());
        
        // --- RIGHT COLUMN (Face ID & Profile Info) ---
        JPanel rightColumn = new JPanel();
        rightColumn.setLayout(new BoxLayout(rightColumn, BoxLayout.Y_AXIS));
        rightColumn.setOpaque(false);
        rightColumn.setPreferredSize(new Dimension(380, 0));

        // Section: Face ID
        faceIdPanel = createFaceIDPanel();
        rightColumn.add(faceIdPanel);
        rightColumn.add(Box.createVerticalStrut(25));

        // Section: Profile Overview
        rightColumn.add(createProfileOverviewPanel());

        settingsContent.add(leftColumn, BorderLayout.CENTER);
        settingsContent.add(rightColumn, BorderLayout.EAST);

        blueContainer.add(settingsContent, BorderLayout.CENTER);
        wrapper.add(blueContainer, BorderLayout.CENTER);

        JScrollPane scrollPane = new JScrollPane(wrapper);
        scrollPane.setBorder(null);
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);

        add(scrollPane, BorderLayout.CENTER);

        // Initial visibility check for Face ID
        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & java.awt.event.HierarchyEvent.SHOWING_CHANGED) != 0 && isShowing()) {
                refreshUI();
            }
        });
    }

    private void refreshUI() {
        UserRole role = UserSession.getInstance().getRole();
        boolean isStaffOrAdmin = (role == UserRole.ADMIN || role == UserRole.STAFF);
        faceIdPanel.setVisible(isStaffOrAdmin);
        
        // Update timeout combo selection
        int currentTimeout = InactivityMonitor.getInstance().getTimeoutMinutes();
        timeoutCombo.setSelectedItem(currentTimeout + " Minutes");

        // Update profile labels
        UserSession session = UserSession.getInstance();
        if (session.isLoggedIn()) {
            nameLabel.setText(session.getFullName());
            emailLabel.setText(session.getEmail());
            roleLabel.setText(session.getRole().toString().toUpperCase());
        }
    }

    private JPanel createPasswordPanel() {
        JPanel panel = createRoundedCard("Security - Change Password");
        JPanel content = new JPanel(new GridBagLayout());
        content.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.gridx = 0;
        gbc.weightx = 1.0;
        gbc.insets = new Insets(5, 0, 5, 0);

        JPasswordField currentField = new JPasswordField();
        currentField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Enter your current password");
        
        JPasswordField newField = new JPasswordField();
        newField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Minimum 8 characters");
        
        JPasswordField confirmField = new JPasswordField();
        confirmField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Re-enter to confirm");

        content.add(new JLabel("Current Password"), gbc);
        content.add(createPasswordField(currentField), gbc);
        
        content.add(Box.createVerticalStrut(10), gbc);
        content.add(new JLabel("New Password"), gbc);
        content.add(createPasswordField(newField), gbc);
        
        content.add(Box.createVerticalStrut(10), gbc);
        content.add(new JLabel("Confirm New Password"), gbc);
        content.add(createPasswordField(confirmField), gbc);

        // Requirements
        JPanel reqs = new JPanel();
        reqs.setLayout(new BoxLayout(reqs, BoxLayout.Y_AXIS));
        reqs.setOpaque(false);
        reqs.setBorder(new EmptyBorder(15, 0, 15, 0));
        String[] reqTexts = {"• At least 8 characters", "• One uppercase letter", "• One number & special character"};
        for (String r : reqTexts) {
            JLabel rl = new JLabel(r);
            rl.setFont(new Font("Arial", Font.PLAIN, 11));
            rl.setForeground(Color.GRAY);
            reqs.add(rl);
        }
        content.add(reqs, gbc);

        JButton updateBtn = new JButton("Update Password");
        stylePrimaryButton(updateBtn);
        updateBtn.addActionListener(e -> handlePasswordUpdate(currentField, newField, confirmField));
        
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        btnPanel.setOpaque(false);
        btnPanel.add(updateBtn);
        content.add(btnPanel, gbc);

        panel.add(content, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createSessionPanel() {
        JPanel panel = createRoundedCard("Session & Behavior");
        JPanel content = new JPanel(new GridBagLayout());
        content.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.gridx = 0;
        gbc.weightx = 1.0;
        gbc.insets = new Insets(10, 0, 10, 0);

        JLabel timeoutLabel = new JLabel("Auto Logout Delay (Inactivity Timeout)");
        timeoutLabel.setFont(new Font("Arial", Font.BOLD, 14));
        content.add(timeoutLabel, gbc);

        String[] options = {"1 Minute", "5 Minutes", "10 Minutes", "15 Minutes", "30 Minutes", "1 Hour"};
        timeoutCombo = new JComboBox<>(options);
        timeoutCombo.setFont(new Font("Arial", Font.PLAIN, 13));
        content.add(timeoutCombo, gbc);

        JLabel desc = new JLabel("<html>The system will automatically log you out and lock your session<br>if no activity (mouse or keyboard) is detected for the selected duration.</html>");
        desc.setFont(new Font("Arial", Font.PLAIN, 12));
        desc.setForeground(Color.GRAY);
        content.add(desc, gbc);

        JButton saveBtn = new JButton("Save Delay Settings");
        styleSecondaryButton(saveBtn);
        saveBtn.addActionListener(e -> {
            String selected = (String) timeoutCombo.getSelectedItem();
            int minutes = 5;
            if (selected.contains("1 Minute")) minutes = 1;
            else if (selected.contains("10")) minutes = 10;
            else if (selected.contains("15")) minutes = 15;
            else if (selected.contains("30")) minutes = 30;
            else if (selected.contains("1 Hour")) minutes = 60;
            
            InactivityMonitor.getInstance().setTimeout(minutes);
            
            // ⭐ Permanently save to Supabase
            final int finalMinutes = minutes;
            new Thread(() -> {
                try {
                    String userId = UserSession.getInstance().getUserId();
                    SupabaseClient client = SupabaseClient.getInstance();
                    JsonObject updateData = new JsonObject();
                    updateData.addProperty("session_timeout", finalMinutes);
                    
                    client.update("profiles", "id=eq." + userId, updateData);
                    UserSession.getInstance().setSessionTimeout(finalMinutes);
                    
                    SwingUtilities.invokeLater(() -> 
                        JOptionPane.showMessageDialog(this, "Session timeout successfully updated and saved.", "Settings Saved", JOptionPane.INFORMATION_MESSAGE)
                    );
                } catch (Exception ex) {
                    SwingUtilities.invokeLater(() -> 
                        JOptionPane.showMessageDialog(this, "Error saving settings: " + ex.getMessage(), "Backend Error", JOptionPane.ERROR_MESSAGE)
                    );
                }
            }).start();
        });

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        btnPanel.setOpaque(false);
        btnPanel.add(saveBtn);
        content.add(btnPanel, gbc);

        panel.add(content, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createFaceIDPanel() {
        JPanel panel = createRoundedCard("Face ID Recognition");
        
        JPanel container = new JPanel(new GridBagLayout());
        container.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(5, 5, 5, 5);

        // Icon column
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridheight = 2;
        gbc.weightx = 0;
        
        JLabel iconLabel = new JLabel();
        try {
            ImageIcon userIcon = new ImageIcon(getClass().getResource("/com/barangay/assets/Active Users.png"));
            Image scaled = userIcon.getImage().getScaledInstance(45, 45, Image.SCALE_SMOOTH);
            iconLabel.setIcon(new ImageIcon(scaled));
        } catch (Exception e) {
            iconLabel.setText("👤"); // Fallback
            iconLabel.setFont(new Font("Arial", Font.PLAIN, 40));
        }
        iconLabel.setBorder(new EmptyBorder(0, 0, 0, 15));
        container.add(iconLabel, gbc);

        // Title
        gbc.gridx = 1;
        gbc.gridy = 0;
        gbc.gridheight = 1;
        gbc.weightx = 1.0;
        JLabel title = new JLabel("Biometric Login");
        title.setFont(new Font("Arial", Font.BOLD, 16));
        container.add(title, gbc);

        // Description
        gbc.gridy = 1;
        JLabel desc = new JLabel("<html>Enable Face Recognition for faster and more secure access. This allows you to log in using your camera.</html>");
        desc.setFont(new Font("Arial", Font.PLAIN, 12));
        desc.setForeground(Color.GRAY);
        container.add(desc, gbc);

        // Button Panel
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 15));
        btnPanel.setOpaque(false);
        
        JButton removeBtn = new JButton("Remove Face ID");
        removeBtn.setFont(new Font("Arial", Font.BOLD, 12));
        removeBtn.setForeground(new Color(220, 53, 69)); // Bright Red
        removeBtn.setBorder(null);
        removeBtn.setContentAreaFilled(false);
        removeBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        removeBtn.addActionListener(e -> handleRemoveFaceID());

        JButton registerBtn = new JButton("Register Face");
        stylePrimaryButton(registerBtn);
        registerBtn.addActionListener(e -> showFaceRegistrationDialog());

        btnPanel.add(removeBtn);
        btnPanel.add(registerBtn);
        
        panel.add(container, BorderLayout.CENTER);
        panel.add(btnPanel, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel createProfileOverviewPanel() {
        JPanel panel = createRoundedCard("Account Info");
        JPanel content = new JPanel(new GridLayout(0, 1, 5, 5));
        content.setOpaque(false);

        UserSession session = UserSession.getInstance();
        
        String name = session.isLoggedIn() ? session.getFullName() : "N/A";
        String email = session.isLoggedIn() ? session.getEmail() : "N/A";
        String role = session.isLoggedIn() && session.getRole() != null ? session.getRole().toString().toUpperCase() : "N/A";

        nameLabel = new JLabel(name);
        emailLabel = new JLabel(email);
        roleLabel = new JLabel(role);

        content.add(createDetailRow("Name:", nameLabel));
        content.add(createDetailRow("Email:", emailLabel));
        content.add(createDetailRow("Role:", roleLabel));
        content.add(createDetailRow("Member Since:", new JLabel("2024-01-01")));

        panel.add(content, BorderLayout.CENTER);
        return panel;
    }

    // --- Helpers ---

    private JPanel createRoundedCard(String title) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Color.WHITE);
        panel.putClientProperty(FlatClientProperties.STYLE, "arc: 25;");
        panel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(225, 235, 240), 1, true),
            new EmptyBorder(20, 25, 20, 25)
        ));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 18));
        titleLabel.setForeground(CUSTOM_TEAL);
        titleLabel.setBorder(new EmptyBorder(0, 0, 20, 0));
        panel.add(titleLabel, BorderLayout.NORTH);

        return panel;
    }

    private JPanel createDetailRow(String label, String value) {
        return createDetailRow(label, new JLabel(value));
    }

    private JPanel createDetailRow(String label, JLabel valLabel) {
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Arial", Font.BOLD, 12));
        lbl.setForeground(Color.GRAY);
        
        valLabel.setFont(new Font("Arial", Font.PLAIN, 12));
        row.add(lbl, BorderLayout.WEST);
        row.add(valLabel, BorderLayout.EAST);
        return row;
    }

    private JPasswordField createPasswordField(JPasswordField field) {
        field.setPreferredSize(new Dimension(0, 40));
        field.putClientProperty(FlatClientProperties.STYLE, "arc: 12; background: #F8F9FA;");
        return field;
    }

    private void stylePrimaryButton(JButton btn) {
        btn.setFont(new Font("Arial", Font.BOLD, 13));
        btn.setBackground(CUSTOM_TEAL);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setPreferredSize(new Dimension(150, 40));
    }

    private void styleSecondaryButton(JButton btn) {
        btn.setFont(new Font("Arial", Font.BOLD, 13));
        btn.setBackground(new Color(240, 240, 240));
        btn.setForeground(Color.BLACK);
        btn.setFocusPainted(false);
        btn.setPreferredSize(new Dimension(170, 40));
    }

    private void handlePasswordUpdate(JPasswordField currentField, JPasswordField newField, JPasswordField confirmField) {
        String currentPass = new String(currentField.getPassword());
        String newPass = new String(newField.getPassword());
        String confirmPass = new String(confirmField.getPassword());

        if (currentPass.isEmpty() || newPass.isEmpty() || confirmPass.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please fill in all password fields.", "Wait", JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (!newPass.equals(confirmPass)) {
            JOptionPane.showMessageDialog(this, "New passwords do not match.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (newPass.length() < 8) {
            JOptionPane.showMessageDialog(this, "New password must be at least 8 characters long.", "Weak Password", JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Logic to verify current password by re-logging in attempt
        new Thread(() -> {
            try {
                SupabaseAuth auth = SupabaseAuth.getInstance();
                String email = UserSession.getInstance().getEmail();
                
                System.out.println("🔐 Verifying current password...");
                try {
                    // We don't want to overwrite the current session's tokens if possible, 
                    // but calling signIn will update them. That's fine since it's the same user.
                    auth.signIn(email, currentPass);
                } catch (IOException ex) {
                    SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this, "Current password is incorrect.", "Access Denied", JOptionPane.ERROR_MESSAGE));
                    return;
                }

                System.out.println("🚀 Updating to new password...");
                auth.changePassword(newPass);

                SwingUtilities.invokeLater(() -> {
                    JOptionPane.showMessageDialog(this, "Password successfully updated!", "Success", JOptionPane.INFORMATION_MESSAGE);
                    currentField.setText("");
                    newField.setText("");
                    confirmField.setText("");
                });

            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage(), "Backend Error", JOptionPane.ERROR_MESSAGE));
            }
        }).start();
    }

    private void showFaceRegistrationDialog() {
        Frame parentFrame = (Frame) SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(parentFrame, "Register Face ID", true);
        dialog.setLayout(new BorderLayout());
        dialog.setSize(500, 600);
        dialog.setLocationRelativeTo(this);

        final com.github.sarxos.webcam.Webcam webcam = com.github.sarxos.webcam.Webcam.getDefault();
        if (webcam == null) {
            JOptionPane.showMessageDialog(this, "No webcam detected.");
            return;
        }

        webcam.setViewSize(com.github.sarxos.webcam.WebcamResolution.VGA.getSize());
        final com.github.sarxos.webcam.WebcamPanel panel = new com.github.sarxos.webcam.WebcamPanel(webcam);
        panel.setFillArea(true);
        dialog.add(panel, BorderLayout.CENTER);

        JLabel info = new JLabel("Please look directly at the camera", SwingConstants.CENTER);
        info.setFont(new Font("Segoe UI", Font.BOLD, 14));
        info.setBorder(new EmptyBorder(15, 10, 15, 10));
        dialog.add(info, BorderLayout.NORTH);

        JButton captureBtn = new JButton("Capture Face");
        stylePrimaryButton(captureBtn);
        captureBtn.addActionListener(e -> {
            captureBtn.setEnabled(false);
            info.setText("Analyzing Face...");
            
            new SwingWorker<String, Void>() {
                @Override
                protected String doInBackground() throws Exception {
                    BufferedImage image = webcam.getImage();
                    com.barangay.services.FaceRecognitionService faceService = com.barangay.services.FaceRecognitionService.getInstance();
                    float[] embedding = faceService.extractEmbedding(image);
                    
                    if (embedding != null) {
                        String embeddingStr = faceService.embeddingToString(embedding);
                        String userId = com.barangay.models.UserSession.getInstance().getUserId();
                        
                        SupabaseClient client = SupabaseClient.getInstance();
                        JsonObject updateData = new JsonObject();
                        updateData.addProperty("face_embedding", embeddingStr);
                        
                        client.update("profiles", "id=eq." + userId, updateData);
                        return "SUCCESS";
                    }
                    return "NO_FACE";
                }

                @Override
                protected void done() {
                    try {
                        String result = get();
                        if ("SUCCESS".equals(result)) {
                            JOptionPane.showMessageDialog(dialog, "Face ID registered successfully!");
                            webcam.close();
                            dialog.dispose();
                        } else {
                            info.setText("No face detected. Please try again.");
                            captureBtn.setEnabled(true);
                        }
                    } catch (Exception ex) {
                        JOptionPane.showMessageDialog(dialog, "Error: " + ex.getMessage());
                        captureBtn.setEnabled(true);
                    }
                }
            }.execute();
        });

        JPanel btnWrapper = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 20));
        btnWrapper.setBackground(Color.WHITE);
        btnWrapper.add(captureBtn);
        dialog.add(btnWrapper, BorderLayout.SOUTH);

        dialog.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                webcam.close();
            }
        });

        dialog.setVisible(true);
    }

    private void handleRemoveFaceID() {
        int confirm = JOptionPane.showConfirmDialog(this, 
            "Are you sure you want to remove your Face ID? You will need to use your password to log in next time.",
            "Confirm Removal", JOptionPane.YES_NO_OPTION);
            
        if (confirm == JOptionPane.YES_OPTION) {
            new Thread(() -> {
                try {
                    String userId = UserSession.getInstance().getUserId();
                    SupabaseClient client = SupabaseClient.getInstance();
                    JsonObject updateData = new JsonObject();
                    updateData.addProperty("face_embedding", ""); 
                    client.update("profiles", "id=eq." + userId, updateData);
                    
                    SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this, "Face ID removed successfully.", "Success", JOptionPane.INFORMATION_MESSAGE));
                } catch (Exception ex) {
                    SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this, "Error removing face ID: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE));
                }
            }).start();
        }
    }
}

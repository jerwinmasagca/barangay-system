package com.barangay.pages;

import com.barangay.BarangaySystemApp;
import com.barangay.services.BarangayInfoService;
import com.barangay.utils.UIHelper;
import com.formdev.flatlaf.FlatClientProperties;
import com.google.gson.JsonObject;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Admin Settings Page
 * Allows editing Barangay Office Information and Officials
 */
public class AdminSettingsPage extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final Color CUSTOM_TEAL = Color.decode("#2F8A9F");
    private static final Color LIGHT_BLUE_BG = new Color(232, 244, 248);

    private JTextField addressField, hoursField, contactField, emailField, punongField, skField;
    private JPanel councilorsListPanel;
    private List<JTextField> councilorFields = new ArrayList<>();
    private BarangayInfoService infoService;

    public AdminSettingsPage(BarangaySystemApp app) {
        this.infoService = BarangayInfoService.getInstance();
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.setBorder(new EmptyBorder(30, 40, 30, 40));

        JLabel pageTitle = new JLabel("BARANGAY SETTINGS");
        pageTitle.setFont(new Font("Arial", Font.BOLD, 24));
        pageTitle.setBorder(new EmptyBorder(0, 0, 20, 0));
        wrapper.add(pageTitle, BorderLayout.NORTH);

        JPanel blueContainer = new JPanel(new BorderLayout());
        blueContainer.setBackground(LIGHT_BLUE_BG);
        blueContainer.setBorder(new EmptyBorder(30, 30, 30, 30));

        JPanel contentPanel = new JPanel();
        contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));
        contentPanel.setOpaque(false);

        // --- Office Information Section ---
        contentPanel.add(createOfficeInfoPanel());
        contentPanel.add(Box.createVerticalStrut(25));

        // --- Officials Section ---
        contentPanel.add(createOfficialsPanel());

        // --- Save Button ---
        JButton saveBtn = new JButton("SAVE ALL SETTINGS");
        stylePrimaryButton(saveBtn);
        saveBtn.addActionListener(e -> handleSave());
        
        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottomPanel.setOpaque(false);
        bottomPanel.setBorder(new EmptyBorder(20, 0, 0, 0));
        bottomPanel.add(saveBtn);

        blueContainer.add(contentPanel, BorderLayout.CENTER);
        blueContainer.add(bottomPanel, BorderLayout.SOUTH);
        
        wrapper.add(blueContainer, BorderLayout.CENTER);

        JScrollPane scrollPane = new JScrollPane(wrapper);
        scrollPane.setBorder(null);
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);

        add(scrollPane, BorderLayout.CENTER);

        // Load data when page is shown
        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & java.awt.event.HierarchyEvent.SHOWING_CHANGED) != 0 && isShowing()) {
                loadData();
            }
        });
    }

    private JPanel createOfficeInfoPanel() {
        JPanel panel = createRoundedCard("Office Information");
        JPanel content = new JPanel(new GridBagLayout());
        content.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.gridx = 0;
        gbc.weightx = 1.0;
        gbc.insets = new Insets(5, 0, 5, 0);

        addressField = createStyledTextField("Enter office address...");
        hoursField = createStyledTextField("e.g., Mon-Fri: 8:00 AM - 5:00 PM");
        contactField = createStyledTextField("e.g., 0912-345-6789 | 8-123-4567");
        emailField = createStyledTextField("e.g., barangay.office@gmail.com");

        content.add(new JLabel("Office Address"), gbc);
        content.add(addressField, gbc);
        content.add(Box.createVerticalStrut(10), gbc);

        content.add(new JLabel("Office Hours"), gbc);
        content.add(hoursField, gbc);
        content.add(Box.createVerticalStrut(10), gbc);

        content.add(new JLabel("Contact Numbers"), gbc);
        content.add(contactField, gbc);
        content.add(Box.createVerticalStrut(10), gbc);

        content.add(new JLabel("Email"), gbc);
        content.add(emailField, gbc);

        panel.add(content, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createOfficialsPanel() {
        JPanel panel = createRoundedCard("Barangay Officials");
        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setOpaque(false);

        // Punong Barangay
        content.add(new JLabel("Punong Barangay"));
        punongField = createStyledTextField("Full Name of Punong Barangay");
        content.add(punongField);
        content.add(Box.createVerticalStrut(20));

        // Councilor Section Header
        JPanel councilorHeader = new JPanel(new BorderLayout());
        councilorHeader.setOpaque(false);
        councilorHeader.add(new JLabel("Barangay Councilors"), BorderLayout.WEST);
        
        JButton addBtn = new JButton("+ ADD COUNCILOR");
        addBtn.setFont(new Font("Arial", Font.BOLD, 12));
        addBtn.setBackground(CUSTOM_TEAL); // Brand teal #2F8A9F
        addBtn.setForeground(Color.WHITE);
        addBtn.setFocusPainted(false);
        addBtn.setPreferredSize(new Dimension(160, 35));
        addBtn.addActionListener(e -> addCouncilorRow(""));
        councilorHeader.add(addBtn, BorderLayout.EAST);
        
        content.add(councilorHeader);
        content.add(Box.createVerticalStrut(10));

        // List for dynamic rows
        councilorsListPanel = new JPanel();
        councilorsListPanel.setLayout(new BoxLayout(councilorsListPanel, BoxLayout.Y_AXIS));
        councilorsListPanel.setOpaque(false);
        content.add(councilorsListPanel);
        content.add(Box.createVerticalStrut(20));

        // SK Chairperson
        content.add(new JLabel("SK Chairperson"));
        skField = createStyledTextField("Full Name of SK Chairperson");
        content.add(skField);

        panel.add(content, BorderLayout.CENTER);
        return panel;
    }

    private void addCouncilorRow(String value) {
        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setOpaque(false);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 45));
        row.setBorder(new EmptyBorder(0, 0, 8, 0));

        JTextField field = createStyledTextField("Enter Councilor Name...");
        field.setText(value);
        councilorFields.add(field);

        JButton deleteBtn = new JButton();
        deleteBtn.setPreferredSize(new Dimension(32, 32));
        deleteBtn.setFocusPainted(false);
        deleteBtn.setBorderPainted(false);
        deleteBtn.setContentAreaFilled(false);
        deleteBtn.setOpaque(false);
        deleteBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        
        deleteBtn.setIcon(UIHelper.loadImageIcon(getClass(), "/com/barangay/assets/deleteIcon.png", 32, 32));
        if (deleteBtn.getIcon() == null || ((ImageIcon)deleteBtn.getIcon()).getIconWidth() <= 1) {
            deleteBtn.setText("✕");
            deleteBtn.setForeground(new Color(220, 53, 69));
            deleteBtn.setFont(new Font("Arial", Font.BOLD, 14));
        }

        deleteBtn.addActionListener(e -> {
            councilorsListPanel.remove(row);
            councilorFields.remove(field);
            councilorsListPanel.revalidate();
            councilorsListPanel.repaint();
        });

        row.add(field, BorderLayout.CENTER);
        row.add(deleteBtn, BorderLayout.EAST);

        councilorsListPanel.add(row);
        councilorsListPanel.revalidate();
        councilorsListPanel.repaint();
    }

    private JTextField createStyledTextField(String placeholder) {
        JTextField field = new JTextField();
        field.setPreferredSize(new Dimension(0, 40));
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        field.putClientProperty(FlatClientProperties.STYLE, "arc: 12; background: #F8F9FA;");
        field.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, placeholder);
        field.setFont(new Font("Arial", Font.PLAIN, 13));
        return field;
    }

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

    private void stylePrimaryButton(JButton btn) {
        btn.setFont(new Font("Arial", Font.BOLD, 13));
        btn.setBackground(CUSTOM_TEAL);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setPreferredSize(new Dimension(200, 45));
    }

    private void loadData() {
        new Thread(() -> {
            try {
                JsonObject info = infoService.getInfo();
                if (info != null) {
                    SwingUtilities.invokeLater(() -> {
                        addressField.setText(getStr(info, "office_address"));
                        hoursField.setText(getStr(info, "office_hours"));
                        contactField.setText(getStr(info, "contact_numbers"));
                        emailField.setText(getStr(info, "email"));
                        punongField.setText(getStr(info, "punong_barangay"));
                        skField.setText(getStr(info, "sk_chairperson"));

                        // Clear and populate councilors
                        councilorsListPanel.removeAll();
                        councilorFields.clear();
                        String councilorsStr = getStr(info, "councilors");
                        if (!councilorsStr.isEmpty()) {
                            String[] array = councilorsStr.split("\n");
                            for (String name : array) {
                                if (!name.trim().isEmpty()) {
                                    addCouncilorRow(name.trim());
                                }
                            }
                        }
                    });
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }).start();
    }

    private String getStr(JsonObject obj, String key) {
        return (obj.has(key) && !obj.get(key).isJsonNull()) ? obj.get(key).getAsString() : "";
    }

    private void handleSave() {
        String address = addressField.getText();
        String hours = hoursField.getText();
        String contacts = contactField.getText();
        String email = emailField.getText();
        String punong = punongField.getText();
        String sk = skField.getText();

        // Join councilor names with newlines
        StringBuilder sb = new StringBuilder();
        for (JTextField field : councilorFields) {
            String val = field.getText().trim();
            if (!val.isEmpty()) {
                if (sb.length() > 0) sb.append("\n");
                sb.append(val);
            }
        }
        String councilors = sb.toString();

        new Thread(() -> {
            try {
                boolean success = infoService.updateInfo(address, hours, contacts, email, punong, councilors, sk);
                SwingUtilities.invokeLater(() -> {
                    if (success) {
                        JOptionPane.showMessageDialog(this, "Settings saved successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
                    } else {
                        JOptionPane.showMessageDialog(this, "Failed to save settings.", "Error", JOptionPane.ERROR_MESSAGE);
                    }
                });
            } catch (IOException e) {
                SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this, "Error: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE));
            }
        }).start();
    }
}

package com.barangay.pages;

import com.barangay.services.StaffService;
import com.barangay.utils.GradientPanel;
import com.barangay.utils.UIHelper;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.util.Vector;

/**
 * Add Staff Page (Admin Only)
 * Matches Inventory Page styling with tabbed interface
 */
public class AddStaffPage extends GradientPanel {
    private static final long serialVersionUID = 1L;
    
    private static final Color CUSTOM_TEAL = Color.decode("#2F8A9F");
    private static final Color LIGHT_BLUE_BG = new Color(230, 240, 245);
    
    // Form fields
    private JTextField firstNameField;
    private JTextField middleNameField;
    private JTextField lastNameField;
    private JTextField ageField;
    private JComboBox<String> sexCombo;
    private JTextField usernameField;
    private JTextField emailField;
    private JCheckBox noMiddleNameCheck;
    
    // Table components
    private JTable staffTable;
    private DefaultTableModel tableModel;
    private StaffService staffService;
    private JTabbedPane tabbedPane;
    private JButton mainActionButton;
    private boolean isEditMode = false;
    private String editingProfileId = null;
    
    // Account List Filters
    private SearchField listSearchField;
    private JComboBox<String> listStatusCombo;
    private JComboBox<String> listRoleCombo;
    
    public AddStaffPage() {
        this.staffService = StaffService.getInstance();
        setLayout(new BorderLayout());
        
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.setBorder(new EmptyBorder(20, 20, 20, 20));

        // ⭐ Page Title (like "INVENTORY DASHBOARD")
        JLabel pageTitle = new JLabel("ADD STAFF ACCOUNT");
        pageTitle.setFont(new Font("Arial", Font.BOLD, 24));
        pageTitle.setBorder(new EmptyBorder(0, 0, 20, 0));
        wrapper.add(pageTitle, BorderLayout.NORTH);

        // ⭐ Create rounded container for tabbed interface (light blue background)
        RoundedPanel tabbedContainer = new RoundedPanel(20);
        tabbedContainer.setLayout(new BorderLayout());
        tabbedContainer.setBackground(LIGHT_BLUE_BG);
        tabbedContainer.setBorder(new EmptyBorder(20, 20, 20, 20));

        // ⭐ Create Tabbed Pane with custom styling
        tabbedPane = new JTabbedPane();
        tabbedPane.setFont(new Font("Arial", Font.BOLD, 14));
        tabbedPane.setBackground(LIGHT_BLUE_BG);
        tabbedPane.setForeground(CUSTOM_TEAL);
        tabbedPane.setBorder(null);
        tabbedPane.setOpaque(true);
        
        // ⭐ Customize tab appearance (teal underline for active tab)
        tabbedPane.setUI(new javax.swing.plaf.basic.BasicTabbedPaneUI() {
            @Override
            protected void paintTabBackground(Graphics g, int tabPlacement, int tabIndex,
                    int x, int y, int w, int h, boolean isSelected) {
                // No background box
            }
            
            @Override
            protected void paintTabBorder(Graphics g, int tabPlacement, int tabIndex,
                    int x, int y, int w, int h, boolean isSelected) {
                Graphics2D g2d = (Graphics2D) g;
                g2d.setColor(CUSTOM_TEAL);
                if (isSelected) {
                    g2d.setStroke(new BasicStroke(3));
                    g2d.drawLine(x, y + h - 2, x + w, y + h - 2);
                }
            }
            
            @Override
            protected void paintText(Graphics g, int tabPlacement, Font font, FontMetrics metrics,
                    int tabIndex, String title, Rectangle textRect, boolean isSelected) {
                g.setFont(font);
                g.setColor(Color.BLACK);
                g.drawString(title, textRect.x, textRect.y + metrics.getAscent());
            }
            
            @Override
            protected void paintContentBorder(Graphics g, int tabPlacement, int selectedIndex) {
                // Don't paint content border
            }
        });

        // Add tabs
        tabbedPane.addTab("Create Account", createCreateAccountPanel());
        tabbedPane.addTab("Account", createAccountListPanel());

        tabbedContainer.add(tabbedPane, BorderLayout.CENTER);
        wrapper.add(tabbedContainer, BorderLayout.CENTER);

        JScrollPane scrollPane = new JScrollPane(wrapper);
        scrollPane.setBorder(null);
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);

        add(scrollPane, BorderLayout.CENTER);
        
        // Load initial data
        loadStaffAccounts();
    }
    
    // ======================================================
    // ROUNDED PANEL HELPER (from InventoryPage)
    // ======================================================
    static class RoundedPanel extends JPanel {
        private static final long serialVersionUID = 1L;
        private final int radius;

        public RoundedPanel(int radius) {
            this.radius = radius;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            g2.setColor(getBackground());
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);

            g2.dispose();
            super.paintComponent(g);
        }
    }
    
    static class RoundedBorder extends javax.swing.border.AbstractBorder {
        private static final long serialVersionUID = 1L;
        private final int radius;
        private final Color color;

        public RoundedBorder(int radius, Color color) {
            this.radius = radius;
            this.color = color;
        }

        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.drawRoundRect(x, y, width - 1, height - 1, radius, radius);
            g2.dispose();
        }

        @Override
        public Insets getBorderInsets(Component c) {
            return new Insets(radius/2, radius/2, radius/2, radius/2);
        }
    }
    
    // ======================================================
    // CREATE ACCOUNT TAB
    // ======================================================
    private JPanel createCreateAccountPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 20));
        panel.setBackground(LIGHT_BLUE_BG);
        panel.setBorder(new EmptyBorder(20, 20, 20, 20));
        
        // White content panel
        JPanel contentPanel = new JPanel(new BorderLayout());
        contentPanel.setBackground(Color.WHITE);
        contentPanel.setBorder(BorderFactory.createCompoundBorder(
            new RoundedBorder(10, new Color(220, 220, 220)),
            new EmptyBorder(30, 40, 30, 40)
        ));
        
        // Title
        JLabel titleLabel = new JLabel("Create New Staff Account");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 18));
        titleLabel.setBorder(new EmptyBorder(0, 0, 30, 0));
        contentPanel.add(titleLabel, BorderLayout.NORTH);
        
        // Form Panel
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBackground(Color.WHITE);
        
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(10, 0, 10, 20);
        
        // Left Column
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 0.5;
        
        // First Name
        formPanel.add(createFieldLabel("First Name"), gbc);
        gbc.gridy++;
        firstNameField = createTextField();
        formPanel.add(firstNameField, gbc);
        
        // Middle Name
        gbc.gridy++;
        formPanel.add(createFieldLabel("Middle Name"), gbc);
        gbc.gridy++;
        JPanel middleNamePanel = new JPanel(new BorderLayout());
        middleNamePanel.setBackground(Color.WHITE);
        middleNameField = createTextField();
        middleNamePanel.add(middleNameField, BorderLayout.CENTER);
        
        noMiddleNameCheck = new JCheckBox("No Middle Name");
        noMiddleNameCheck.setFont(new Font("Arial", Font.PLAIN, 11));
        noMiddleNameCheck.setBackground(Color.WHITE);
        noMiddleNameCheck.setHorizontalAlignment(SwingConstants.RIGHT);
        noMiddleNameCheck.addActionListener(e -> {
            middleNameField.setEnabled(!noMiddleNameCheck.isSelected());
            if (noMiddleNameCheck.isSelected()) {
                middleNameField.setText("");
            }
        });
        middleNamePanel.add(noMiddleNameCheck, BorderLayout.SOUTH);
        formPanel.add(middleNamePanel, gbc);
        
        // Last Name
        gbc.gridy++;
        formPanel.add(createFieldLabel("Last Name"), gbc);
        gbc.gridy++;
        lastNameField = createTextField();
        formPanel.add(lastNameField, gbc);
        
        // Age and Sex in same row
        gbc.gridy++;
        JPanel agePanel = new JPanel(new GridLayout(1, 2, 20, 0));
        agePanel.setBackground(Color.WHITE);
        
        JPanel ageContainer = new JPanel(new BorderLayout());
        ageContainer.setBackground(Color.WHITE);
        ageContainer.add(createFieldLabel("Age"), BorderLayout.NORTH);
        ageField = createTextField();
        ageField.setPreferredSize(new Dimension(100, 35));
        ageContainer.add(ageField, BorderLayout.CENTER);
        
        JPanel sexContainer = new JPanel(new BorderLayout());
        sexContainer.setBackground(Color.WHITE);
        sexContainer.add(createFieldLabel("Sex"), BorderLayout.NORTH);
        String[] sexOptions = {"Select", "Male", "Female"};
        sexCombo = new JComboBox<>(sexOptions);
        sexCombo.setPreferredSize(new Dimension(150, 35));
        sexCombo.setFont(new Font("Arial", Font.PLAIN, 13));
        sexContainer.add(sexCombo, BorderLayout.CENTER);
        
        agePanel.add(ageContainer);
        agePanel.add(sexContainer);
        formPanel.add(agePanel, gbc);
        
        // Right Column
        gbc.gridx = 1;
        gbc.gridy = 0;
        gbc.weightx = 0.5;
        
        // Username
        formPanel.add(createFieldLabel("Username"), gbc);
        gbc.gridy++;
        usernameField = createTextField();
        formPanel.add(usernameField, gbc);
        
        // Email
        gbc.gridy++;
        formPanel.add(createFieldLabel("Email"), gbc);
        gbc.gridy++;
        emailField = createTextField();
        formPanel.add(emailField, gbc);
        
        // Password info
        gbc.gridy++;
        JLabel passwordInfo = new JLabel("<html><i>A temporary password will be automatically generated. Credentials will be<br>sent upon creation.</i></html>");
        passwordInfo.setFont(new Font("Arial", Font.PLAIN, 11));
        passwordInfo.setForeground(Color.GRAY);
        formPanel.add(passwordInfo, gbc);
        
        // Create Button
        gbc.gridy++;
        gbc.insets = new Insets(20, 0, 0, 20);
        mainActionButton = new JButton("Create Staff Account");
        mainActionButton.setPreferredSize(new Dimension(250, 45));
        mainActionButton.setBackground(CUSTOM_TEAL);
        mainActionButton.setForeground(Color.WHITE);
        mainActionButton.setFont(new Font("Arial", Font.BOLD, 14));
        mainActionButton.setFocusPainted(false);
        mainActionButton.setBorderPainted(false);
        mainActionButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        mainActionButton.addActionListener(e -> {
            if (isEditMode) {
                updateStaffAccount();
            } else {
                createStaffAccount();
            }
        });
        formPanel.add(mainActionButton, gbc);
        
        contentPanel.add(formPanel, BorderLayout.CENTER);
        panel.add(contentPanel, BorderLayout.CENTER);
        
        return panel;
    }
    
    // ======================================================
    // ACCOUNT LIST TAB
    // ======================================================
    private JPanel createAccountListPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 15));
        panel.setBackground(LIGHT_BLUE_BG);
        panel.setBorder(new EmptyBorder(20, 20, 20, 20));
        
        // Filter Panel (white background)
        JPanel filterPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        filterPanel.setBackground(Color.WHITE);
        filterPanel.setBorder(BorderFactory.createCompoundBorder(
            new RoundedBorder(10, new Color(220, 220, 220)),
            new EmptyBorder(15, 15, 15, 15)
        ));
        
        // Status Filter
        String[] statusOptions = {"All", "Active", "Inactive", "Suspended"};
        listStatusCombo = new JComboBox<>(statusOptions);
        listStatusCombo.setPreferredSize(new Dimension(120, 35));
        listStatusCombo.setFont(new Font("Arial", Font.PLAIN, 13));
        listStatusCombo.addActionListener(e -> triggerFilter());

        // Role Filter
        String[] roleOptions = {"All", "Admin", "Staff"};
        listRoleCombo = new JComboBox<>(roleOptions);
        listRoleCombo.setPreferredSize(new Dimension(120, 35));
        listRoleCombo.setFont(new Font("Arial", Font.PLAIN, 13));
        listRoleCombo.addActionListener(e -> triggerFilter());

        // Search
        listSearchField = new SearchField("Search Staff Account...");
        listSearchField.addActionListener(e -> triggerFilter());
        
        filterPanel.add(listSearchField);
        filterPanel.add(Box.createHorizontalStrut(10));
        
        JLabel statusLabel = new JLabel("Status:");
        statusLabel.setFont(new Font("Arial", Font.PLAIN, 13));
        filterPanel.add(statusLabel);
        filterPanel.add(listStatusCombo);
        
        filterPanel.add(Box.createHorizontalStrut(10));
        JLabel roleLabel = new JLabel("Role:");
        roleLabel.setFont(new Font("Arial", Font.PLAIN, 13));
        filterPanel.add(roleLabel);
        filterPanel.add(listRoleCombo);
        
        // Apply Button
        JButton applyButton = new JButton("Apply");
        applyButton.setPreferredSize(new Dimension(80, 35));
        applyButton.setBackground(CUSTOM_TEAL);
        applyButton.setForeground(Color.WHITE);
        applyButton.setFont(new Font("Arial", Font.BOLD, 12));
        applyButton.setFocusPainted(false);
        applyButton.setBorderPainted(false);
        filterPanel.add(applyButton);
        
        // Reset Button
        JButton resetButton = new JButton("Reset");
        resetButton.setPreferredSize(new Dimension(80, 35));
        resetButton.setBackground(new Color(200, 200, 200));
        resetButton.setForeground(Color.BLACK);
        resetButton.setFont(new Font("Arial", Font.BOLD, 12));
        resetButton.setFocusPainted(false);
        resetButton.setBorderPainted(false);
        filterPanel.add(resetButton);
        
        panel.add(filterPanel, BorderLayout.NORTH);
        
        // Table Panel (white background)
        JPanel tablePanel = new JPanel(new BorderLayout());
        tablePanel.setBackground(Color.WHITE);
        tablePanel.setBorder(new RoundedBorder(10, new Color(220, 220, 220)));
        
        String[] columns = {"ID", "Full Name", "Type", "Status", "Date Created", "Action"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 5; // Only Action column is editable
            }
        };
        
        staffTable = new JTable(tableModel);
        
        // Hide ID column
        staffTable.getColumnModel().getColumn(0).setMinWidth(0);
        staffTable.getColumnModel().getColumn(0).setMaxWidth(0);
        staffTable.getColumnModel().getColumn(0).setWidth(0);
        staffTable.setRowHeight(45);
        staffTable.setFont(new Font("Arial", Font.PLAIN, 13));
        staffTable.setShowGrid(false);
        staffTable.setIntercellSpacing(new Dimension(0, 0));
        
        // Header styling
        JTableHeader header = staffTable.getTableHeader();
        header.setBackground(CUSTOM_TEAL);
        header.setForeground(Color.WHITE);
        header.setFont(new Font("Arial", Font.BOLD, 13));
        header.setPreferredSize(new Dimension(header.getWidth(), 45));
        
        // Center align all cells
        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(SwingConstants.CENTER);
        for (int i = 0; i < staffTable.getColumnCount() - 1; i++) {
            staffTable.getColumnModel().getColumn(i).setCellRenderer(centerRenderer);
        }
        
        // Action column with buttons
        staffTable.getColumnModel().getColumn(5).setCellRenderer(new ActionButtonRenderer());
        staffTable.getColumnModel().getColumn(5).setCellEditor(new ActionButtonEditor(new JCheckBox()));
        
        // Alternating row colors
        staffTable.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                                                         boolean isSelected, boolean hasFocus,
                                                         int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                
                if (column != 5) {
                    setHorizontalAlignment(SwingConstants.CENTER);
                    if (!isSelected) {
                        c.setBackground(row % 2 == 0 ? Color.WHITE : new Color(240, 248, 250));
                    }
                }
                
                return c;
            }
        });
        
        JScrollPane scrollPane = new JScrollPane(staffTable);
        scrollPane.setBorder(null);
        tablePanel.add(scrollPane, BorderLayout.CENTER);
        
        panel.add(tablePanel, BorderLayout.CENTER);

        // Add Apply Button listener
        applyButton.addActionListener(e -> triggerFilter());

        // Add Reset Button listener
        resetButton.addActionListener(e -> {
            listSearchField.resetPlaceholder();
            listStatusCombo.setSelectedIndex(0);
            listRoleCombo.setSelectedIndex(0);
            loadStaffAccounts();
        });
        
        return panel;
    }

    private void triggerFilter() {
        if (listStatusCombo == null || listRoleCombo == null || listSearchField == null) return;
        
        String status = (String) listStatusCombo.getSelectedItem();
        String role = (String) listRoleCombo.getSelectedItem();
        String search = listSearchField.getText().trim();
        if (search.equals("Search Staff Account...")) search = "";
        
        filterStaff(status, role, search);
    }

    private void loadStaffAccounts() {
        new SwingWorker<JsonArray, Void>() {
            @Override
            protected JsonArray doInBackground() throws Exception {
                return staffService.getAllStaff();
            }

            @Override
            protected void done() {
                try {
                    JsonArray staff = get();
                    updateTableData(staff);
                } catch (Exception e) {
                    System.err.println("Error loading staff accounts: " + e.getMessage());
                }
            }
        }.execute();
    }

    private void filterStaff(String status, String role, String search) {
        new SwingWorker<JsonArray, Void>() {
            @Override
            protected JsonArray doInBackground() throws Exception {
                StringBuilder filter = new StringBuilder();
                if (!status.equals("All")) {
                    filter.append("account_status=eq.").append(status);
                }
                if (!role.equals("All")) {
                    if (filter.length() > 0) filter.append("&");
                    filter.append("type=eq.").append(role.toLowerCase());
                }
                return staffService.getStaffByFilter(filter.length() > 0 ? filter.toString() : null);
            }

            @Override
            protected void done() {
                try {
                    JsonArray staff = get();
                    if (!search.isEmpty()) {
                        JsonArray filtered = new JsonArray();
                        for (int i = 0; i < staff.size(); i++) {
                            JsonObject s = staff.get(i).getAsJsonObject();
                            String nameToSearch = s.has("full_name") ? s.get("full_name").getAsString() : "";
                            if (nameToSearch.toLowerCase().contains(search.toLowerCase())) {
                                filtered.add(s);
                            }
                        }
                        staff = filtered;
                    }
                    updateTableData(staff);
                } catch (Exception e) {
                    System.err.println("Error filtering staff: " + e.getMessage());
                }
            }
        }.execute();
    }

    private void updateTableData(JsonArray staff) {
        tableModel.setRowCount(0);
        for (int i = 0; i < staff.size(); i++) {
            JsonObject s = staff.get(i).getAsJsonObject();
            Vector<Object> row = new Vector<>();
            row.add(s.has("id") ? s.get("id").getAsString() : "");
            row.add(s.has("full_name") ? s.get("full_name").getAsString() : "");
            row.add(s.has("type") ? s.get("type").getAsString() : "");
            row.add(s.has("account_status") ? s.get("account_status").getAsString() : "Pending");
            row.add(s.has("created_at") ? s.get("created_at").getAsString().split("T")[0] : "");
            row.add(""); // Action column
            tableModel.addRow(row);
        }
    }
    
    private JLabel createFieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Arial", Font.BOLD, 13));
        label.setBorder(new EmptyBorder(0, 0, 5, 0));
        return label;
    }
    
    private JTextField createTextField() {
        JTextField field = new JTextField();
        field.setPreferredSize(new Dimension(250, 35));
        field.setFont(new Font("Arial", Font.PLAIN, 13));
        field.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(200, 200, 200)),
            new EmptyBorder(5, 10, 5, 10)
        ));
        return field;
    }
    
    private void createStaffAccount() {
        String firstName = firstNameField.getText().trim();
        String middleName = noMiddleNameCheck.isSelected() ? "" : middleNameField.getText().trim();
        String lastName = lastNameField.getText().trim();
        String ageStr = ageField.getText().trim();
        String sex = (String) sexCombo.getSelectedItem();
        String username = usernameField.getText().trim();
        String email = emailField.getText().trim();

        if (firstName.isEmpty() || lastName.isEmpty() || username.isEmpty() || email.isEmpty() || ageStr.isEmpty() || sex.equals("Select")) {
            JOptionPane.showMessageDialog(this, "Please fill in all required fields.", "Validation Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        int age;
        try {
            age = Integer.parseInt(ageStr);
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(SwingUtilities.getWindowAncestor(this), "Please enter a valid age.", "Validation Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Disable button during creation
        JButton btn = (JButton) findComponentByName(this, "Create Staff Account");
        if (btn != null) btn.setEnabled(false);

        new SwingWorker<JsonObject, Void>() {
            @Override
            protected JsonObject doInBackground() throws Exception {
                return staffService.createStaffAccount(firstName, middleName, lastName, age, sex, username, email);
            }

            @Override
            protected void done() {
                if (btn != null) btn.setEnabled(true);
                try {
                    JsonObject result = get();
                    String tempPass = result.has("temp_password") ? result.get("temp_password").getAsString() : "Check Console";
                    
                    JOptionPane.showMessageDialog(SwingUtilities.getWindowAncestor(AddStaffPage.this),
                        "Staff account created successfully!\n\n" +
                        "Email: " + email + "\n" +
                        "Temporary Password: " + tempPass + "\n\n" +
                        "Please provide these credentials to the staff member.",
                        "Success", JOptionPane.INFORMATION_MESSAGE);
                    
                    // Clear form
                    clearForm();
                    // Reload table
                    loadStaffAccounts();
                    
                } catch (Exception e) {
                    JOptionPane.showMessageDialog(SwingUtilities.getWindowAncestor(AddStaffPage.this),
                        "Failed to create account: " + e.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private Component findComponentByName(Container container, String text) {
        for (Component c : container.getComponents()) {
            if (c instanceof JButton && ((JButton) c).getText().equals(text)) {
                return c;
            } else if (c instanceof Container) {
                Component found = findComponentByName((Container) c, text);
                if (found != null) return found;
            }
        }
        return null;
    }

    private void clearForm() {
        firstNameField.setText("");
        middleNameField.setText("");
        lastNameField.setText("");
        ageField.setText("");
        sexCombo.setSelectedIndex(0);
        usernameField.setText("");
        emailField.setText("");
        noMiddleNameCheck.setSelected(false);
        middleNameField.setEnabled(true);
        isEditMode = false;
        editingProfileId = null;
        mainActionButton.setText("Create Staff Account");
        usernameField.setEnabled(true);
        emailField.setEnabled(true);
    }
    
    private void showStaffInfo(String profileId) {
        new SwingWorker<JsonObject, Void>() {
            @Override
            protected JsonObject doInBackground() throws Exception {
                return staffService.getStaffById(profileId);
            }

            @Override
            protected void done() {
                try {
                    JsonObject s = get();
                    if (s == null) return;
                    
                    StringBuilder info = new StringBuilder();
                    info.append("Full Name: ").append(s.has("full_name") ? s.get("full_name").getAsString() : "N/A").append("\n");
                    info.append("Role: ").append(s.has("type") ? s.get("type").getAsString() : "staff").append("\n");
                    info.append("Status: ").append(s.has("account_status") ? s.get("account_status").getAsString() : "Pending").append("\n");
                    info.append("Email: ").append(s.has("email") ? s.get("email").getAsString() : "N/A").append("\n");
                    info.append("Username: ").append(s.has("username") ? s.get("username").getAsString() : "N/A").append("\n");
                    info.append("Created At: ").append(s.has("created_at") ? s.get("created_at").getAsString().split("T")[0] : "N/A");
                    
                    JOptionPane.showMessageDialog(AddStaffPage.this, info.toString(), "Staff Information", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception e) {
                    JOptionPane.showMessageDialog(AddStaffPage.this, "Error loading info: " + e.getMessage());
                }
            }
        }.execute();
    }
    
    private void editStaff(String profileId) {
        new SwingWorker<JsonObject, Void>() {
            @Override
            protected JsonObject doInBackground() throws Exception {
                return staffService.getStaffById(profileId);
            }

            @Override
            protected void done() {
                try {
                    JsonObject s = get();
                    if (s == null) return;
                    
                    isEditMode = true;
                    editingProfileId = profileId;
                    
                    String fullName = s.has("full_name") ? s.get("full_name").getAsString() : "";
                    String[] nameParts = fullName.split(" ");
                    
                    if (nameParts.length >= 2) {
                        firstNameField.setText(nameParts[0]);
                        lastNameField.setText(nameParts[nameParts.length - 1]);
                        if (nameParts.length > 2) {
                            middleNameField.setText(nameParts[1]);
                        }
                    } else {
                        firstNameField.setText(fullName);
                    }
                    
                    usernameField.setText(s.has("username") ? s.get("username").getAsString() : "");
                    emailField.setText(s.has("email") ? s.get("email").getAsString() : "");
                    
                    // Disable unique fields during edit
                    usernameField.setEnabled(false);
                    emailField.setEnabled(false);
                    
                    mainActionButton.setText("Update Staff Account");
                    tabbedPane.setSelectedIndex(0);
                    
                } catch (Exception e) {
                    JOptionPane.showMessageDialog(AddStaffPage.this, "Error loading staff for edit: " + e.getMessage());
                }
            }
        }.execute();
    }
    
    private void updateStaffAccount() {
        String firstName = firstNameField.getText().trim();
        String middleName = noMiddleNameCheck.isSelected() ? "" : middleNameField.getText().trim();
        String lastName = lastNameField.getText().trim();
        
        if (firstName.isEmpty() || lastName.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please fill in all required fields.", "Validation Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        String fullName = firstName + (middleName.isEmpty() ? "" : " " + middleName) + " " + lastName;

        new SwingWorker<Boolean, Void>() {
            @Override
            protected Boolean doInBackground() throws Exception {
                return staffService.updateStaffAccount(editingProfileId, fullName, "Approved");
            }

            @Override
            protected void done() {
                try {
                    if (get()) {
                        JOptionPane.showMessageDialog(AddStaffPage.this, "Staff account updated successfully!");
                        clearForm();
                        loadStaffAccounts();
                    } else {
                        JOptionPane.showMessageDialog(AddStaffPage.this, "Failed to update staff account.");
                    }
                } catch (Exception e) {
                    JOptionPane.showMessageDialog(AddStaffPage.this, "Error: " + e.getMessage());
                }
            }
        }.execute();
    }
    
    // Action Button Renderer
    class ActionButtonRenderer extends JPanel implements TableCellRenderer {
        private static final long serialVersionUID = 1L;
        private JButton editButton;
        private JButton infoButton;
        private JButton deleteButton;
        
        public ActionButtonRenderer() {
            setLayout(new FlowLayout(FlowLayout.CENTER, 5, 5));
            setOpaque(true);
            
            editButton = createActionButton("editIcon.png", null, null, 40);
            infoButton = createActionButton(null, "i", CUSTOM_TEAL, 32);
            deleteButton = createActionButton("deleteIcon.png", null, null, 32);
            
            add(editButton);
            add(infoButton);
            add(deleteButton);
        }
        
        private JButton createActionButton(String iconPath, String text, Color bgColor, int iconSize) {
            JButton btn = new JButton() {
                @Override
                protected void paintComponent(Graphics g) {
                    if (bgColor != null) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        
                        if (getModel().isPressed()) {
                            g2.setColor(bgColor.darker());
                        } else if (getModel().isRollover()) {
                            g2.setColor(bgColor.brighter());
                        } else {
                            g2.setColor(bgColor);
                        }
                        
                        g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                        g2.dispose();
                    }
                    super.paintComponent(g);
                }
            };
            
            if (iconPath != null) {
                btn.setIcon(UIHelper.loadImageIcon(getClass(), "/com/barangay/assets/" + iconPath, iconSize, iconSize));
                if (btn.getIcon() == null || ((ImageIcon)btn.getIcon()).getIconWidth() <= 1) {
                    btn.setText(text != null ? text : "");
                }
            } else {
                btn.setText(text);
                btn.setFont(new Font("Arial", Font.BOLD, 16));
            }
            
            btn.setPreferredSize(new Dimension(iconSize, iconSize));
            btn.setMaximumSize(new Dimension(iconSize, iconSize));
            btn.setForeground(Color.WHITE);
            btn.setFocusPainted(false);
            btn.setBorderPainted(false);
            btn.setContentAreaFilled(false);
            btn.setOpaque(false);
            btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
            
            return btn;
        }
        
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                     boolean isSelected, boolean hasFocus,
                                                     int row, int column) {
            setBackground(row % 2 == 0 ? Color.WHITE : new Color(240, 248, 250));
            return this;
        }
    }
    
    // Action Button Editor
    class ActionButtonEditor extends DefaultCellEditor {
        private static final long serialVersionUID = 1L;
        private JPanel panel;
        
        public ActionButtonEditor(JCheckBox checkBox) {
            super(checkBox);
            
            panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 5));
            panel.setOpaque(true);
            
            JButton editButton = createActionButton("editIcon.png", null, null, 42);
            JButton infoButton = createActionButton(null, "i", CUSTOM_TEAL, 35);
            JButton deleteButton = createActionButton("deleteIcon.png", null, null, 35);
            
            editButton.addActionListener(e -> {
                int row = staffTable.getEditingRow();
                if (row == -1) row = staffTable.getSelectedRow();
                if (row != -1) {
                    String profileId = (String) tableModel.getValueAt(row, 0);
                    editStaff(profileId);
                }
                fireEditingStopped();
            });
            
            infoButton.addActionListener(e -> {
                int row = staffTable.getEditingRow();
                if (row == -1) row = staffTable.getSelectedRow();
                if (row != -1) {
                    String profileId = (String) tableModel.getValueAt(row, 0);
                    showStaffInfo(profileId);
                }
                fireEditingStopped();
            });
            
            deleteButton.addActionListener(e -> {
                int row = staffTable.getSelectedRow();
                if (row == -1) return;
                
                String userId = (String) tableModel.getValueAt(row, 0);
                String username = (String) tableModel.getValueAt(row, 1);

                int confirm = JOptionPane.showConfirmDialog(panel,
                    "Are you sure you want to delete staff account: " + username + "?",
                    "Confirm Delete",
                    JOptionPane.YES_NO_OPTION);
                
                if (confirm == JOptionPane.YES_OPTION) {
                    new SwingWorker<Boolean, Void>() {
                        @Override
                        protected Boolean doInBackground() throws Exception {
                            return staffService.deleteStaff(userId);
                        }

                        @Override
                        protected void done() {
                            try {
                                if (get()) {
                                    JOptionPane.showMessageDialog(panel, "Account deleted successfully.");
                                    loadStaffAccounts();
                                } else {
                                    JOptionPane.showMessageDialog(panel, "Failed to delete account.");
                                }
                            } catch (Exception ex) {
                                JOptionPane.showMessageDialog(panel, "Error: " + ex.getMessage());
                            }
                        }
                    }.execute();
                }
                fireEditingStopped();
            });
            
            panel.add(editButton);
            panel.add(infoButton);
            panel.add(deleteButton);
        }
        
        private JButton createActionButton(String iconPath, String text, Color bgColor, int iconSize) {
            JButton btn = new JButton() {
                @Override
                protected void paintComponent(Graphics g) {
                    if (bgColor != null) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        
                        if (getModel().isPressed()) {
                            g2.setColor(bgColor.darker());
                        } else if (getModel().isRollover()) {
                            g2.setColor(bgColor.brighter());
                        } else {
                            g2.setColor(bgColor);
                        }
                        
                        g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                        g2.dispose();
                    }
                    super.paintComponent(g);
                }
            };
            
            if (iconPath != null) {
                btn.setIcon(UIHelper.loadImageIcon(getClass(), "/com/barangay/assets/" + iconPath, iconSize, iconSize));
                if (btn.getIcon() == null || ((ImageIcon)btn.getIcon()).getIconWidth() <= 1) {
                    btn.setText(text != null ? text : "");
                }
            } else {
                btn.setText(text);
                btn.setFont(new Font("Arial", Font.BOLD, 16));
            }
            
            btn.setPreferredSize(new Dimension(iconSize, iconSize));
            btn.setMaximumSize(new Dimension(iconSize, iconSize));
            btn.setForeground(Color.WHITE);
            btn.setFocusPainted(false);
            btn.setBorderPainted(false);
            btn.setContentAreaFilled(false);
            btn.setOpaque(false);
            btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
            
            return btn;
        }
        
        @Override
        public Component getTableCellEditorComponent(JTable table, Object value,
                                                    boolean isSelected, int row, int column) {
            return panel;
        }
        
        @Override
        public Object getCellEditorValue() {
            return "";
        }
    }
    
    /**
     * Custom Search Field component with an icon (from HistoryPage design)
     */
    static class SearchField extends JTextField {
        private final String placeholder;

        public SearchField(String placeholder) {
            this.placeholder = placeholder;
            setPreferredSize(new Dimension(300, 35));
            setFont(new Font("Arial", Font.PLAIN, 13));
            setForeground(Color.GRAY);
            setText(placeholder);
            setOpaque(false);
            setBorder(new EmptyBorder(5, 40, 5, 10));

            addFocusListener(new FocusAdapter() {
                @Override
                public void focusGained(FocusEvent e) {
                    if (getText().equals(placeholder)) {
                        setText("");
                        setForeground(Color.BLACK);
                    }
                }

                @Override
                public void focusLost(FocusEvent e) {
                    if (getText().isEmpty()) {
                        setText(placeholder);
                        setForeground(Color.GRAY);
                    }
                }
            });
        }
        
        public void resetPlaceholder() {
            setText(placeholder);
            setForeground(Color.GRAY);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            
            // Background
            g2.setColor(Color.WHITE);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 15, 15);
            
            // Border
            g2.setColor(new Color(200, 220, 230));
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 15, 15);

            // Magnifying Glass Icon
            g2.setColor(new Color(150, 150, 150));
            g2.setStroke(new BasicStroke(2));
            g2.drawOval(15, 10, 11, 11);
            g2.drawLine(24, 19, 28, 23);

            g2.dispose();
            super.paintComponent(g);
        }
    }
}

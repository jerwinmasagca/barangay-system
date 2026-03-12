package com.barangay.pages;

import com.barangay.utils.GradientPanel;
import com.barangay.services.ReliefService;
import com.barangay.utils.QRCodeReader;
import com.github.sarxos.webcam.Webcam;
import com.github.sarxos.webcam.WebcamPanel;
import com.github.sarxos.webcam.WebcamResolution;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonElement;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.io.IOException;
import java.awt.image.BufferedImage;
public class ReleasingPage extends GradientPanel {
    private static final long serialVersionUID = 1L;

    // Backend service
    private ReliefService reliefService;
    private String currentResidentId;
    private String currentFullName;
    private JsonArray currentApprovedApps;
    private BufferedImage capturedProofImage;
    
    // Fields for dynamic UI updates
    private JLabel step2Label;
    private JPanel detailsContainer;
    private JPanel formPanel;
    private javax.swing.table.DefaultTableModel releaseLogTableModel;
    private JsonArray lastTransactions;
    
    private static final Color CUSTOM_TEAL = Color.decode("#2F8A9F");
    private static final Color LIGHT_BLUE_BG = new Color(232, 244, 248);

    // =======================
    // ROUNDED PANEL HELPER
    // =======================
    public static class RoundedPanel extends JPanel {
        private static final long serialVersionUID = 1L;
        private final int radius;
        private final Color bgColor;
        private Color borderColor;

        public RoundedPanel(int radius, Color bgColor) {
            this.radius = radius;
            this.bgColor = bgColor;
            setOpaque(false);
        }

        public RoundedPanel(int radius, Color bgColor, Color borderColor) {
            this.radius = radius;
            this.bgColor = bgColor;
            this.borderColor = borderColor;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            
            // Background
            g2.setColor(bgColor);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);
            
            // Border
            if (borderColor != null) {
                g2.setColor(borderColor);
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            }
            
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private void relayBackendInitialize() {
        reliefService = ReliefService.getInstance();
        
        // Initial load of transactions
        SwingUtilities.invokeLater(this::loadRecentTransactions);
    }

    private void loadRecentTransactions() {
        if (reliefService == null) return;
        
        new Thread(() -> {
            try {
                JsonArray transactions = reliefService.getRecentTransactions();
                SwingUtilities.invokeLater(() -> {
                    lastTransactions = transactions;
                    releaseLogTableModel.setRowCount(0);
                    for (JsonElement element : transactions) {
                        JsonObject trans = element.getAsJsonObject();
                        String name = "Unknown";
                        if (trans.has("profiles") && !trans.get("profiles").isJsonNull()) {
                            name = trans.get("profiles").getAsJsonObject().get("full_name").getAsString();
                        }
                        
                        String dateClaimed = trans.get("date_claimed").getAsString();
                        String date = dateClaimed.length() >= 10 ? dateClaimed.substring(0, 10) : dateClaimed;
                        String time = dateClaimed.length() >= 19 ? dateClaimed.substring(11, 19) : "N/A";
                        
                        releaseLogTableModel.addRow(new Object[]{name, date, time});
                    }
                });
            } catch (Exception e) {
                System.err.println("Error loading transactions: " + e.getMessage());
            }
        }).start();
    }

    public ReleasingPage() {
        relayBackendInitialize();
        setLayout(new BorderLayout());

        // MAIN WRAPPER
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.setBorder(new EmptyBorder(20, 40, 20, 40));

        // PAGE TITLE
        JLabel pageTitle = new JLabel("RELIEF GOODS RELEASING");
        pageTitle.setFont(new Font("Arial", Font.BOLD, 24));
        pageTitle.setBorder(new EmptyBorder(0, 0, 20, 0));
        wrapper.add(pageTitle, BorderLayout.NORTH);

        // CREATE CONTAINER FOR TABBED INTERFACE
        JPanel tabbedContainer = new JPanel();
        tabbedContainer.setBackground(LIGHT_BLUE_BG);
        tabbedContainer.setLayout(new BorderLayout());
        tabbedContainer.setBorder(new EmptyBorder(10, 20, 20, 20));

        // CREATE TABBED PANE
        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.setFont(new Font("Arial", Font.BOLD, 14));
        tabbedPane.setBorder(null);
        tabbedPane.setOpaque(false);
        tabbedPane.setBackground(LIGHT_BLUE_BG);
        
        // Customize tab appearance (matching Inventory Dashboard style)
        tabbedPane.setUI(new javax.swing.plaf.basic.BasicTabbedPaneUI() {
            @Override
            protected void paintTabBackground(Graphics g, int tabPlacement, int tabIndex,
                    int x, int y, int w, int h, boolean isSelected) {
                // Keep it transparent
            }
            
            @Override
            protected void paintTabBorder(Graphics g, int tabPlacement, int tabIndex,
                    int x, int y, int w, int h, boolean isSelected) {
                if (isSelected) {
                    Graphics2D g2d = (Graphics2D) g;
                    g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2d.setColor(CUSTOM_TEAL);
                    g2d.setStroke(new BasicStroke(3));
                    g2d.drawLine(x + 10, y + h - 2, x + w - 10, y + h - 2);
                }
            }
            
            @Override
            protected void paintText(Graphics g, int tabPlacement, Font font, FontMetrics metrics,
                    int tabIndex, String title, Rectangle textRect, boolean isSelected) {
                g.setFont(font);
                g.setColor(Color.BLACK); // Keep text black for all tabs
                g.drawString(title, textRect.x, textRect.y + metrics.getAscent());
            }
            
            @Override
            protected void paintContentBorder(Graphics g, int tabPlacement, int selectedIndex) {
                // No border
            }
        });

        // TAB 1: QR SCAN (Centered)
        JPanel qrTab = new JPanel(new GridBagLayout());
        qrTab.setOpaque(false);
        JPanel qrContent = createQRPanel();
        qrContent.setPreferredSize(new Dimension(500, 600));
        qrTab.add(qrContent, new GridBagConstraints());

        // TAB 2: RELEASE LOG
        JPanel logTab = new JPanel(new BorderLayout());
        logTab.setOpaque(false);
        logTab.setBorder(new EmptyBorder(20, 0, 0, 0));
        logTab.add(createReleaseLogPanel(), BorderLayout.CENTER);

        tabbedPane.addTab("QR Scan", qrTab);
        tabbedPane.addTab("Release Log", logTab);

        tabbedContainer.add(tabbedPane, BorderLayout.CENTER);
        wrapper.add(tabbedContainer, BorderLayout.CENTER);
        
        JScrollPane scrollPane = new JScrollPane(wrapper);
        scrollPane.setBorder(null);
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);

        add(scrollPane, BorderLayout.CENTER);
    }

    // LEFT SIDE: QR panel
    private JPanel createQRPanel() {
        // Outer card - Slightly darker shade for stronger visual hierarchy
        RoundedPanel panel = new RoundedPanel(15, new Color(210, 225, 230));
        panel.setLayout(new BorderLayout());
        panel.setBorder(new EmptyBorder(30, 30, 30, 30));

        JLabel title = new JLabel("QR Code Confirmation");
        title.setFont(new Font("Arial", Font.BOLD, 18));
        title.setBorder(new EmptyBorder(0, 0, 20, 0));
        panel.add(title, BorderLayout.NORTH);

        formPanel = new JPanel();
        formPanel.setLayout(new BoxLayout(formPanel, BoxLayout.Y_AXIS));
        formPanel.setOpaque(false); // Let the outer panel color show
        formPanel.setAlignmentX(Component.CENTER_ALIGNMENT);

        // --- Step 1 ---
        JLabel step1Label = new JLabel("Step 1: Scan Qr code");
        step1Label.setFont(new Font("Arial", Font.BOLD, 14));
        step1Label.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Step 1: Scan QR Button Styling
        JButton scanButton = new JButton("Scan QR");
        scanButton.setBackground(CUSTOM_TEAL);
        scanButton.setForeground(Color.WHITE);
        scanButton.setFont(new Font("Arial", Font.BOLD, 14));
        scanButton.setFocusPainted(false);
        scanButton.setBorder(new EmptyBorder(10, 20, 10, 20));
        scanButton.setMaximumSize(new Dimension(250, 45)); 
        scanButton.setAlignmentX(Component.CENTER_ALIGNMENT); 
        scanButton.addActionListener(e -> showQRModal());

        formPanel.add(Box.createVerticalGlue()); // Push content to center
        formPanel.add(step1Label);
        formPanel.add(Box.createVerticalStrut(20));
        formPanel.add(scanButton);
        formPanel.add(Box.createVerticalStrut(30)); 

        // Separator line (like in the image)
        JSeparator sep = new JSeparator();
        sep.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        sep.setForeground(new Color(230, 230, 230));
        formPanel.add(sep);
        formPanel.add(Box.createVerticalStrut(30));

        // --- Step 2 ---
        step2Label = new JLabel("Step 2: Allocation Details for");
        step2Label.setFont(new Font("Arial", Font.BOLD, 14));
        step2Label.setAlignmentX(Component.CENTER_ALIGNMENT);
        formPanel.add(step2Label);
        formPanel.add(Box.createVerticalStrut(10));

        // ⭐ Create container for details (will be replaced with table after scan)
        detailsContainer = new JPanel();
        detailsContainer.setLayout(new BorderLayout());
        detailsContainer.setOpaque(false);
        detailsContainer.setMaximumSize(new Dimension(Integer.MAX_VALUE, 400)); // ⭐ Increased from 200 to 400
        detailsContainer.setAlignmentX(Component.CENTER_ALIGNMENT);
        
        // Initial status panel
        createInitialStatusPanel();
        
        formPanel.add(detailsContainer);
        formPanel.add(Box.createVerticalGlue()); // Glue at bottom for centering
        // --- End of Step 2 ---

        panel.add(formPanel, BorderLayout.CENTER);
        return panel;
    }
    
    // ⭐ Create initial status panel (before scan)
    private void createInitialStatusPanel() {
        JPanel statusPanel = new JPanel();
        statusPanel.setLayout(new BoxLayout(statusPanel, BoxLayout.Y_AXIS));
        statusPanel.setOpaque(false);
        statusPanel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel statusTitle = new JLabel("Status: Scan Required");
        statusTitle.setFont(new Font("Arial", Font.BOLD, 12));
        statusTitle.setForeground(CUSTOM_TEAL);
        statusTitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        
        JLabel statusDesc = new JLabel("Please scan the resident's QR code to proceed with the release.");
        statusDesc.setFont(new Font("Arial", Font.PLAIN, 12));
        statusDesc.setForeground(CUSTOM_TEAL);
        statusDesc.setAlignmentX(Component.CENTER_ALIGNMENT);
        
        statusPanel.add(statusTitle);
        statusPanel.add(Box.createVerticalStrut(5));
        statusPanel.add(statusDesc);
        
        detailsContainer.removeAll();
        detailsContainer.add(statusPanel, BorderLayout.CENTER);
        detailsContainer.revalidate();
        detailsContainer.repaint();
    }

    // RIGHT SIDE: Release log with table
    private JPanel createReleaseLogPanel() {
        // Applying RoundedPanel here for consistency (15px radius, White background)
        RoundedPanel panel = new RoundedPanel(15, Color.WHITE);
        panel.setLayout(new BorderLayout());
        panel.setBorder(new EmptyBorder(20, 20, 20, 20)); // margin

        JLabel title = new JLabel("Recent Releases Log");
        title.setFont(new Font("Arial", Font.BOLD, 18));
        title.setBorder(new EmptyBorder(0, 0, 20, 0));
        panel.add(title, BorderLayout.NORTH);

        String[] columns = {"Receiver Name", "Date", "Time"};
        Object[][] data = {
                {"John Doe", "2024-01-15", "10:30 AM"},
                {"Jane Smith", "2024-01-16", "2:15 PM"}
        };

        // ⭐ Use DefaultTableModel for dynamic updates
        releaseLogTableModel = new javax.swing.table.DefaultTableModel(data, columns) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false; // Make table non-editable
            }
        };
        
        JTable table = new JTable(releaseLogTableModel);
        table.setRowHeight(40); // Increased row height
        table.setFont(new Font("Arial", Font.BOLD, 12)); // Bold text
        
        // ⭐ Apply blue header with rounded corners
        table.getTableHeader().setDefaultRenderer(new javax.swing.table.DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                JLabel label = (JLabel) super.getTableCellRendererComponent(
                        table, value, isSelected, hasFocus, row, column);
                label.setBackground(Color.decode("#2F8A9F")); // Blue header
                label.setForeground(Color.WHITE);
                label.setFont(new Font("Arial", Font.BOLD, 12));
                label.setHorizontalAlignment(SwingConstants.CENTER);
                label.setBorder(BorderFactory.createEmptyBorder(10, 5, 10, 5));
                return label;
            }
        });

        // REMOVE TABLE GRID/BORDERS
        table.setShowHorizontalLines(false);
        table.setShowVerticalLines(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setShowGrid(false);
        
        // ⭐ Add mouse listener for row clicks
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                int row = table.rowAtPoint(e.getPoint());
                if (row >= 0 && lastTransactions != null && row < lastTransactions.size()) {
                    JsonObject trans = lastTransactions.get(row).getAsJsonObject();
                    showRecipientDetailsModal(trans);
                }
            }
        });
        
        // Change cursor to hand when hovering over rows
        table.addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
            @Override
            public void mouseMoved(java.awt.event.MouseEvent e) {
                int row = table.rowAtPoint(e.getPoint());
                if (row >= 0) {
                    table.setCursor(new Cursor(Cursor.HAND_CURSOR));
                } else {
                    table.setCursor(new Cursor(Cursor.DEFAULT_CURSOR));
                }
            }
        });

        // ⭐ Rounded scroll pane with padding
        JScrollPane scroll = new JScrollPane(table) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 15, 15);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        
        scroll.setBorder(new EmptyBorder(15, 15, 15, 15)); // Internal padding
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        panel.add(scroll, BorderLayout.CENTER);

        return panel;
    }

    private void showQRModal() {
        Frame parentFrame = (Frame) SwingUtilities.getWindowAncestor(this);
        JDialog modal = new JDialog(parentFrame, "Resident QR Code Scanner", true);
        modal.setSize(500, 650);
        modal.setLocationRelativeTo(parentFrame);
        modal.setLayout(new BorderLayout());

        JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.Y_AXIS));
        mainPanel.setBorder(new EmptyBorder(20, 20, 20, 20));
        mainPanel.setBackground(Color.WHITE);

        // Title
        JLabel titleLabel = new JLabel("Resident QR Code Scanner");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 20));
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        mainPanel.add(titleLabel);
        mainPanel.add(Box.createVerticalStrut(20));

        // Instructions Panel (Blue background)
        RoundedPanel instructionsPanel = new RoundedPanel(15, LIGHT_BLUE_BG, CUSTOM_TEAL);
        instructionsPanel.setLayout(new BoxLayout(instructionsPanel, BoxLayout.Y_AXIS));
        instructionsPanel.setBorder(new EmptyBorder(15, 15, 15, 15));
        instructionsPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        instructionsPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 150));

        JLabel instructionsTitle = new JLabel("Instructions for Staff:");
        instructionsTitle.setFont(new Font("Arial", Font.BOLD, 14));
        instructionsTitle.setForeground(CUSTOM_TEAL);
        instructionsTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        instructionsPanel.add(instructionsTitle);
        instructionsPanel.add(Box.createVerticalStrut(10));

        JLabel instruction1 = new JLabel("• Hold the resident's QR code steady in front of the camera.");
        instruction1.setFont(new Font("Arial", Font.PLAIN, 12));
        instruction1.setForeground(CUSTOM_TEAL);
        instruction1.setAlignmentX(Component.LEFT_ALIGNMENT);
        instructionsPanel.add(instruction1);
        instructionsPanel.add(Box.createVerticalStrut(5));

        JLabel instruction2 = new JLabel("• Ensure the QR code is clearly visible and well-lit.");
        instruction2.setFont(new Font("Arial", Font.PLAIN, 12));
        instruction2.setForeground(CUSTOM_TEAL);
        instruction2.setAlignmentX(Component.LEFT_ALIGNMENT);
        instructionsPanel.add(instruction2);
        instructionsPanel.add(Box.createVerticalStrut(5));

        JLabel instruction3 = new JLabel("• If scanning fails, manually enter the User ID below.");
        instruction3.setFont(new Font("Arial", Font.PLAIN, 12));
        instruction3.setForeground(CUSTOM_TEAL);
        instruction3.setAlignmentX(Component.LEFT_ALIGNMENT);
        instructionsPanel.add(instruction3);

        mainPanel.add(instructionsPanel);
        mainPanel.add(Box.createVerticalStrut(25));

        // User ID Section
        JLabel userIdLabel = new JLabel("User ID");
        userIdLabel.setFont(new Font("Arial", Font.BOLD, 14));
        userIdLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        mainPanel.add(userIdLabel);
        mainPanel.add(Box.createVerticalStrut(10));

        // Capsule-shaped textbox
        JTextField userIdField = new JTextField() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                
                // Fill rounded rectangle (capsule shape)
                g2.setColor(getBackground());
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 30, 30);
                
                // Draw border
                g2.setColor(new Color(200, 200, 200));
                g2.setStroke(new BasicStroke(1));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 30, 30);
                
                g2.dispose();
                super.paintComponent(g);
            }
        };
        
        userIdField.setPreferredSize(new Dimension(0, 55));
        userIdField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 55));
        userIdField.setAlignmentX(Component.LEFT_ALIGNMENT);
        userIdField.setOpaque(false);
        userIdField.setBorder(new EmptyBorder(15, 25, 15, 25));
        userIdField.setFont(new Font("Arial", Font.PLAIN, 14));
        
        mainPanel.add(userIdField);
        mainPanel.add(Box.createVerticalStrut(25));

        // Camera/File Choice Section
        JLabel choiceLabel = new JLabel("Choose scanning method:");
        choiceLabel.setFont(new Font("Arial", Font.BOLD, 14));
        choiceLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        mainPanel.add(choiceLabel);
        mainPanel.add(Box.createVerticalStrut(15));

        // Button Panel for Camera and File
        JPanel buttonPanel = new JPanel(new GridLayout(1, 2, 15, 0));
        buttonPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 45));
        buttonPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        buttonPanel.setOpaque(false);

        JButton cameraButton = new JButton("Use Camera");
        cameraButton.setFont(new Font("Arial", Font.BOLD, 13));
        cameraButton.setBackground(CUSTOM_TEAL);
        cameraButton.setForeground(Color.WHITE);
        cameraButton.setFocusPainted(false);
        cameraButton.addActionListener(e -> {
            showWebcamScanner(modal, userIdField);
        });

        JButton fileButton = new JButton("Choose Photo");
        fileButton.setFont(new Font("Arial", Font.BOLD, 13));
        fileButton.setBackground(Color.decode("#6C757D"));
        fileButton.setForeground(Color.WHITE);
        fileButton.setFocusPainted(false);
        fileButton.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Image Files", "jpg", "png", "jpeg"));
            if (chooser.showOpenDialog(modal) == JFileChooser.APPROVE_OPTION) {
                try {
                    String decoded = QRCodeReader.readQRCode(chooser.getSelectedFile());
                    userIdField.setText(decoded);
                    JOptionPane.showMessageDialog(modal, "QR Code Decoded Successfully!");
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(modal, "Error reading QR code: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        });

        buttonPanel.add(cameraButton);
        buttonPanel.add(fileButton);
        mainPanel.add(buttonPanel);
        mainPanel.add(Box.createVerticalStrut(30));

        // Proceed Button
        JButton proceedButton = new JButton("Proceed");
        proceedButton.setFont(new Font("Arial", Font.BOLD, 14));
        proceedButton.setBackground(CUSTOM_TEAL);
        proceedButton.setForeground(Color.WHITE);
        proceedButton.setFocusPainted(false);
        proceedButton.setPreferredSize(new Dimension(0, 45));
        proceedButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 45));
        proceedButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        proceedButton.addActionListener(e -> {
            String query = userIdField.getText().trim();
            if (query.isEmpty()) {
                JOptionPane.showMessageDialog(modal, "Please enter a User ID or scan a QR code.");
            } else {
                // Search resident in background
                new Thread(() -> {
                    try {
                        JsonObject resident = reliefService.getResidentInfo(query);
                        if (resident != null) {
                            String userId = resident.get("id").getAsString();
                            String fullName = resident.get("full_name").getAsString();
                            JsonArray apps = reliefService.getApprovedApplicationsByResident(userId);
                            
                            SwingUtilities.invokeLater(() -> {
                                currentResidentId = userId;
                                currentFullName = fullName;
                                currentApprovedApps = apps;
                                showAllocationTable(fullName);
                                modal.dispose();
                            });
                        } else {
                            SwingUtilities.invokeLater(() -> {
                                JOptionPane.showMessageDialog(modal, "Resident not found.", "Search Result", JOptionPane.WARNING_MESSAGE);
                            });
                        }
                    } catch (IOException ex) {
                        ex.printStackTrace();
                        SwingUtilities.invokeLater(() -> {
                            JOptionPane.showMessageDialog(modal, "Error fetching resident info: " + ex.getMessage());
                        });
                    }
                }).start();
            }
        });

        mainPanel.add(proceedButton);

        modal.add(mainPanel, BorderLayout.CENTER);
        modal.setVisible(true);
    }
    
    // ⭐ Show allocation table after QR scan
    private void showAllocationTable(String residentName) {
        // Update Step 2 label with resident name
        step2Label.setText("<html>Step 2: Allocation Details <font color='#F5901A'>for " + residentName + "</font></html>");
        
        // Create allocation table with real data
        String[] columns = {"Item", "Quantity"};
        javax.swing.table.DefaultTableModel model = new javax.swing.table.DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int col) { return false; }
        };
        
        if (currentApprovedApps != null && currentApprovedApps.size() > 0) {
            for (JsonElement element : currentApprovedApps) {
                JsonObject app = element.getAsJsonObject();
                if (app.has("relief_drives") && !app.get("relief_drives").isJsonNull()) {
                    JsonObject drive = app.get("relief_drives").getAsJsonObject();
                    String driveName = drive.get("name").getAsString();
                    model.addRow(new Object[]{driveName, "1 Set"}); 
                }
            }
        } else {
            model.addRow(new Object[]{"No approved applications", ""});
        }
        
        JTable allocationTable = new JTable(model);
        allocationTable.setRowHeight(35);
        allocationTable.setFont(new Font("Arial", Font.BOLD, 12));
        
        // Blue header
        allocationTable.getTableHeader().setDefaultRenderer(new javax.swing.table.DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                JLabel label = (JLabel) super.getTableCellRendererComponent(
                        table, value, isSelected, hasFocus, row, column);
                label.setBackground(Color.decode("#2F8A9F"));
                label.setForeground(Color.WHITE);
                label.setFont(new Font("Arial", Font.BOLD, 12));
                label.setHorizontalAlignment(SwingConstants.CENTER);
                label.setBorder(BorderFactory.createEmptyBorder(8, 5, 8, 5));
                return label;
            }
        });
        
        // Remove grid lines
        allocationTable.setShowHorizontalLines(false);
        allocationTable.setShowVerticalLines(false);
        allocationTable.setIntercellSpacing(new Dimension(0, 0));
        allocationTable.setShowGrid(false);
        
        // Scroll pane
        JScrollPane tableScroll = new JScrollPane(allocationTable);
        tableScroll.setBorder(new EmptyBorder(10, 10, 10, 10));
        tableScroll.setOpaque(false);
        tableScroll.getViewport().setOpaque(false);
        
        // ⭐ Create panel to hold table and buttons
        JPanel tableAndButtonsPanel = new JPanel();
        tableAndButtonsPanel.setLayout(new BoxLayout(tableAndButtonsPanel, BoxLayout.Y_AXIS));
        tableAndButtonsPanel.setOpaque(false);
        tableAndButtonsPanel.setAlignmentX(Component.CENTER_ALIGNMENT);
        
        // Add table
        tableScroll.setAlignmentX(Component.CENTER_ALIGNMENT);
        tableAndButtonsPanel.add(tableScroll);
        tableAndButtonsPanel.add(Box.createVerticalStrut(15));
        
        		// ⭐ Take Photo Button (Yellow)
		JButton takePhotoButton = new JButton("Take Photo");
		takePhotoButton.setFont(new Font("Arial", Font.BOLD, 15));
		takePhotoButton.setBackground(Color.decode("#EEB20B"));
		takePhotoButton.setForeground(Color.WHITE);
		takePhotoButton.setFocusPainted(false);
		takePhotoButton.setPreferredSize(new Dimension(Integer.MAX_VALUE, 60));
		takePhotoButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
		takePhotoButton.setAlignmentX(Component.CENTER_ALIGNMENT);
		takePhotoButton.addActionListener(e -> {
			captureHandoverPhoto();
		});
		tableAndButtonsPanel.add(takePhotoButton);
        tableAndButtonsPanel.add(Box.createVerticalStrut(10));
        
        		// ⭐ Confirm Release Button (Green)
		JButton confirmButton = new JButton("Confirm Release & Hand Over");
		confirmButton.setFont(new Font("Arial", Font.BOLD, 15));
		confirmButton.setBackground(Color.decode("#28A745"));
		confirmButton.setForeground(Color.WHITE);
		confirmButton.setFocusPainted(false);
		confirmButton.setPreferredSize(new Dimension(Integer.MAX_VALUE, 60));
		confirmButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
		confirmButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        boolean hasApps = currentApprovedApps != null && currentApprovedApps.size() > 0;
        takePhotoButton.setEnabled(hasApps);
        confirmButton.setEnabled(hasApps);
        
        confirmButton.addActionListener(e -> {
            if (!hasApps) {
                JOptionPane.showMessageDialog(this, "No approved applications to release.");
                return;
            }
            
            // Show custom confirmation modal
            int confirm = showConfirmHandoverModal(residentName);
            
            if (confirm == JOptionPane.YES_OPTION) {
                new Thread(() -> {
                    try {
                        // 1. Build items string
                        StringBuilder itemsStr = new StringBuilder();
                        for (JsonElement el : currentApprovedApps) {
                            JsonObject app = el.getAsJsonObject();
                            if (app.has("relief_drives") && !app.get("relief_drives").isJsonNull()) {
                                itemsStr.append(app.get("relief_drives").getAsJsonObject().get("name").getAsString()).append(", ");
                            }
                        }
                        if (itemsStr.length() > 2) itemsStr.setLength(itemsStr.length() - 2);
                        
                        // 2. Upload proof photo if captured
                        String proofPhotoUrl = null;
                        if (capturedProofImage != null) {
                            try {
                                java.io.File tempFile = java.io.File.createTempFile("handover_" + currentResidentId + "_", ".png");
                                javax.imageio.ImageIO.write(capturedProofImage, "png", tempFile);
                                proofPhotoUrl = com.barangay.utils.SupabaseClient.getInstance().uploadFile("images", "handovers/" + tempFile.getName(), tempFile);
                                tempFile.delete();
                            } catch (Exception uploadEx) {
                                System.err.println("❌ Photo upload failed: " + uploadEx.getMessage());
                            }
                        }

                        // 3. Record Transaction
                        String facilitatorId = com.barangay.models.UserSession.getInstance().getUserId();
                        reliefService.recordTransaction(currentResidentId, itemsStr.toString(), facilitatorId, proofPhotoUrl); 
                        
                        // Log activity
                        com.barangay.services.HistoryService.getInstance().logActivity("Released relief goods to resident: " + residentName + " (" + itemsStr.toString() + ")");
                        
                        // 3. Mark apps as Claimed and Deduct from Inventory
                        for (JsonElement el : currentApprovedApps) {
                            JsonObject app = el.getAsJsonObject();
                            long appId = app.get("app_id").getAsLong();
                            reliefService.markApplicationAsClaimed(appId);
                            
                            // Try to deduct from inventory if item name matches drive name
                            if (app.has("relief_drives") && !app.get("relief_drives").isJsonNull()) {
                                String driveName = app.get("relief_drives").getAsJsonObject().get("name").getAsString();
                                // Attempt to deduct 1 unit for each released drive item
                                com.barangay.services.InventoryService.getInstance().deductStockByName(driveName, 1);
                            }
                        }
                        
                        // ⭐ Also notify of general change just in case
                        com.barangay.services.InventoryService.getInstance().notifyChange();
                        
                        SwingUtilities.invokeLater(() -> {
                            // Refresh Log
                            loadRecentTransactions();
                            
                            // Show custom success modal
                            showHandoverSuccessModal(residentName);
                            
                            // Reset state
                            currentResidentId = null;
                            currentFullName = null;
                            currentApprovedApps = null;
                            capturedProofImage = null;
                            createInitialStatusPanel();
                            step2Label.setText("Step 2: Allocation Details");
                        });
                    } catch (IOException ex) {
                        ex.printStackTrace();
                        SwingUtilities.invokeLater(() -> {
                            JOptionPane.showMessageDialog(this, "Error processing release: " + ex.getMessage());
                        });
                    }
                }).start();
            }
        });
        tableAndButtonsPanel.add(confirmButton);
        tableAndButtonsPanel.add(Box.createVerticalStrut(10));
        
        // ⭐ Reset/Cancel Button (Gray)
        JButton resetButton = new JButton("Cancel / Scan Another");
        resetButton.setFont(new Font("Arial", Font.BOLD, 15));
        resetButton.setBackground(Color.decode("#6C757D"));
        resetButton.setForeground(Color.WHITE);
        resetButton.setFocusPainted(false);
        resetButton.setPreferredSize(new Dimension(Integer.MAX_VALUE, 45));
        resetButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 45));
        resetButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        resetButton.addActionListener(e -> {
            currentResidentId = null;
            currentFullName = null;
            currentApprovedApps = null;
            createInitialStatusPanel();
            step2Label.setText("Step 2: Allocation Details");
        });
        tableAndButtonsPanel.add(resetButton);
        
        // Replace status panel with table and buttons
        detailsContainer.removeAll();
        detailsContainer.add(tableAndButtonsPanel, BorderLayout.CENTER);
        detailsContainer.revalidate();
        detailsContainer.repaint();
    }
    
    private int showConfirmHandoverModal(String residentName) {
        Frame parentFrame = (Frame) SwingUtilities.getWindowAncestor(this);
        JDialog modal = new JDialog(parentFrame, "Confirm Handover", true);
        modal.setSize(500, 300);
        modal.setLocationRelativeTo(parentFrame);
        modal.setLayout(new BorderLayout());
        
        // Main panel
        JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.Y_AXIS));
        mainPanel.setBorder(new EmptyBorder(30, 30, 30, 30));
        mainPanel.setBackground(Color.WHITE);
        
        // Title - "Confirm Goods Handover" in green (LEFT ALIGNED)
        JPanel titlePanel = new JPanel(new BorderLayout());
        titlePanel.setOpaque(false);
        titlePanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        JLabel titleLabel = new JLabel("Confirm Goods Handover");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 22));
        titleLabel.setForeground(Color.decode("#28A745")); // Green color
        titlePanel.add(titleLabel, BorderLayout.WEST);
        mainPanel.add(titlePanel);
        mainPanel.add(Box.createVerticalStrut(20));
        
        // Warning message (LEFT ALIGNED)
        JPanel messagePanel = new JPanel(new BorderLayout());
        messagePanel.setOpaque(false);
        messagePanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 80));
        
        String messageText = "<html>By confirming, you verify that the resident has received all<br>" +
                           "allocated items. This action cannot be undone and updates<br>" +
                           "the resident's claim record.</html>";
        JLabel messageLabel = new JLabel(messageText);
        messageLabel.setFont(new Font("Arial", Font.BOLD, 14));
        messageLabel.setForeground(Color.BLACK);
        messagePanel.add(messageLabel, BorderLayout.WEST);
        mainPanel.add(messagePanel);
        mainPanel.add(Box.createVerticalStrut(30));
        
        // Buttons panel (CENTERED)
        JPanel buttonsPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 0));
        buttonsPanel.setOpaque(false);
        buttonsPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        
        // Cancel button (gray)
        JButton cancelButton = new JButton("Cancel");
        cancelButton.setBackground(Color.decode("#D9D9D9"));
        cancelButton.setForeground(Color.BLACK);
        cancelButton.setFont(new Font("Arial", Font.BOLD, 13));
        cancelButton.setFocusPainted(false);
        cancelButton.setBorderPainted(false);
        cancelButton.setPreferredSize(new Dimension(140, 40));
        cancelButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        
        // Confirm Handover button (green)
        JButton confirmButton = new JButton("Confirm Handover");
        confirmButton.setBackground(Color.decode("#28A745"));
        confirmButton.setForeground(Color.WHITE);
        confirmButton.setFont(new Font("Arial", Font.BOLD, 13));
        confirmButton.setFocusPainted(false);
        confirmButton.setBorderPainted(false);
        confirmButton.setPreferredSize(new Dimension(140, 40));
        confirmButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        
        // Store result
        final int[] result = {JOptionPane.NO_OPTION};
        
        cancelButton.addActionListener(e -> {
            result[0] = JOptionPane.NO_OPTION;
            modal.dispose();
        });
        
        confirmButton.addActionListener(e -> {
            result[0] = JOptionPane.YES_OPTION;
            modal.dispose();
        });
        
        buttonsPanel.add(cancelButton);
        buttonsPanel.add(confirmButton);
        
        mainPanel.add(buttonsPanel);
        
        modal.add(mainPanel);
        modal.setVisible(true);
        
        return result[0];
    }
    
    private void showHandoverSuccessModal(String residentName) {
        Frame parentFrame = (Frame) SwingUtilities.getWindowAncestor(this);
        JDialog modal = new JDialog(parentFrame, "Success", true);
        modal.setSize(500, 250);
        modal.setLocationRelativeTo(parentFrame);
        modal.setLayout(new BorderLayout());
        
        // Main panel
        JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.Y_AXIS));
        mainPanel.setBorder(new EmptyBorder(30, 30, 30, 30));
        mainPanel.setBackground(Color.WHITE);
        
        // Title - "Success!" in green (LEFT ALIGNED)
        JPanel titlePanel = new JPanel(new BorderLayout());
        titlePanel.setOpaque(false);
        titlePanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        JLabel titleLabel = new JLabel("Success!");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 22));
        titleLabel.setForeground(Color.decode("#28A745")); // Green color
        titlePanel.add(titleLabel, BorderLayout.WEST);
        mainPanel.add(titlePanel);
        mainPanel.add(Box.createVerticalStrut(20));
        
        // Success message (LEFT ALIGNED)
        JPanel messagePanel = new JPanel(new BorderLayout());
        messagePanel.setOpaque(false);
        messagePanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
        
        String messageText = "<html>Goods successfully handed over to " + residentName + ".<br>" +
                           "Resident record updated and log entry created.</html>";
        JLabel messageLabel = new JLabel(messageText);
        messageLabel.setFont(new Font("Arial", Font.BOLD, 14));
        messageLabel.setForeground(Color.BLACK);
        messagePanel.add(messageLabel, BorderLayout.WEST);
        mainPanel.add(messagePanel);
        mainPanel.add(Box.createVerticalStrut(30));
        
        // OK button panel (CENTERED)
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        buttonPanel.setOpaque(false);
        buttonPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        
        JButton okButton = new JButton("OK");
        okButton.setBackground(Color.decode("#28A745"));
        okButton.setForeground(Color.WHITE);
        okButton.setFont(new Font("Arial", Font.BOLD, 13));
        okButton.setFocusPainted(false);
        okButton.setBorderPainted(false);
        okButton.setPreferredSize(new Dimension(120, 40));
        okButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        okButton.addActionListener(e -> modal.dispose());
        
        buttonPanel.add(okButton);
        mainPanel.add(buttonPanel);
        
        modal.add(mainPanel);
        modal.setVisible(true);
    }
    
    private void showRecipientDetailsModal(JsonObject trans) {
        String receiverName = "[Unknown]";
        String userId = "N/A";
        String address = "N/A";
        String contact = "N/A";
        
        if (trans.has("profiles") && !trans.get("profiles").isJsonNull()) {
            JsonObject profile = trans.get("profiles").getAsJsonObject();
            receiverName = profile.has("full_name") ? profile.get("full_name").getAsString() : "Unknown";
            userId = profile.has("id") ? profile.get("id").getAsString() : "N/A";
            
            String houseNum = profile.has("house_number") && !profile.get("house_number").isJsonNull() ? profile.get("house_number").getAsString() : "";
            String street = profile.has("street") && !profile.get("street").isJsonNull() ? profile.get("street").getAsString() : "All street";
            address = (houseNum + " " + street + " Santa Lucia, Quezon City").trim();
            
            contact = profile.has("contact_number") && !profile.get("contact_number").isJsonNull() ? profile.get("contact_number").getAsString() : "N/A";
        }
        
        String dateClaimed = trans.get("date_claimed").getAsString();
        String date = dateClaimed.length() >= 10 ? dateClaimed.substring(0, 10) : dateClaimed;
        String time = dateClaimed.length() >= 19 ? dateClaimed.substring(11, 19) : "N/A";

        Frame parentFrame = (Frame) SwingUtilities.getWindowAncestor(this);
        JDialog modal = new JDialog(parentFrame, "", true);
        modal.setUndecorated(true);
        modal.setSize(750, 420); // Slightly wider
        modal.setLocationRelativeTo(parentFrame);
        modal.getContentPane().setBackground(Color.WHITE);
        ((JComponent) modal.getContentPane()).setBorder(BorderFactory.createLineBorder(new Color(200, 200, 200), 1));
        modal.setLayout(new BorderLayout());
        
        // Top Bar
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(Color.WHITE);
        topBar.setBorder(new EmptyBorder(15, 25, 10, 25));
        
        JLabel dateLabel = new JLabel(date + " " + time);
        dateLabel.setFont(new Font("Arial", Font.PLAIN, 16));
        dateLabel.setForeground(Color.DARK_GRAY);
        topBar.add(dateLabel, BorderLayout.WEST);
        
        // Custom Close Button (X) using xx.png
        JLabel closeBtn = new JLabel();
        try {
            ImageIcon xIcon = new ImageIcon(getClass().getResource("/com/barangay/assets/xx.png"));
            Image img = xIcon.getImage().getScaledInstance(18, 18, Image.SCALE_SMOOTH);
            closeBtn.setIcon(new ImageIcon(img));
        } catch (Exception e) {
            closeBtn.setText("✕");
            closeBtn.setFont(new Font("Arial", Font.BOLD, 22));
            closeBtn.setForeground(new Color(80, 80, 80));
        }
        
        closeBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        closeBtn.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                modal.dispose();
            }
        });
        topBar.add(closeBtn, BorderLayout.EAST);
        
        modal.add(topBar, BorderLayout.NORTH);
        
        // Main panel with padding
        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBorder(new EmptyBorder(10, 40, 40, 40));
        mainPanel.setBackground(Color.WHITE);
        
        // Title
        JLabel titleLabel = new JLabel("Recipient Details");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 22));
        titleLabel.setBorder(new EmptyBorder(0, 0, 20, 0));
        mainPanel.add(titleLabel, BorderLayout.NORTH);
        
        // Content panel - side by side layout
        JPanel contentPanel = new JPanel(new GridLayout(1, 2, 30, 0));
        contentPanel.setBackground(Color.WHITE);
        
        // LEFT SIDE: Details
        JPanel detailsPanel = new JPanel();
        detailsPanel.setLayout(new BoxLayout(detailsPanel, BoxLayout.Y_AXIS));
        detailsPanel.setBackground(Color.WHITE);
        
        addDetailField(detailsPanel, "User ID:", userId);
        addDetailField(detailsPanel, "Full Name:", receiverName);
        addDetailField(detailsPanel, "House Address:", address);
        addDetailField(detailsPanel, "Contact:", contact);
        addDetailField(detailsPanel, "Date & Time Claimed:", date + " at " + time);
        
        contentPanel.add(detailsPanel);
        
        // RIGHT SIDE: Photo Proof
        JPanel imagePanel = new JPanel(new BorderLayout());
        imagePanel.setBackground(Color.WHITE);
        
        JLabel imageLabel = new JLabel();
        imageLabel.setHorizontalAlignment(SwingConstants.CENTER);
        imageLabel.setVerticalAlignment(SwingConstants.CENTER);
        imageLabel.setBorder(BorderFactory.createLineBorder(new Color(230, 230, 230), 1));
        
        String proofPhotoUrl = trans.has("proof_photo") && !trans.get("proof_photo").isJsonNull() 
            ? trans.get("proof_photo").getAsString() : null;

        if (proofPhotoUrl != null && !proofPhotoUrl.trim().isEmpty()) {
            new Thread(() -> {
                try {
                    java.net.URL url = java.net.URI.create(proofPhotoUrl).toURL();
                    ImageIcon originalIcon = new ImageIcon(url);
                    Image img = originalIcon.getImage();
                    
                    int targetWidth = 320;
                    int targetHeight = (int) (img.getHeight(null) * ((double) targetWidth / img.getWidth(null)));
                    
                    // Cap height if too tall
                    if (targetHeight > 250) {
                        targetHeight = 250;
                        targetWidth = (int) (img.getWidth(null) * ((double) targetHeight / img.getHeight(null)));
                    }

                    Image scaledImg = img.getScaledInstance(targetWidth, targetHeight, Image.SCALE_SMOOTH);
                    SwingUtilities.invokeLater(() -> imageLabel.setIcon(new ImageIcon(scaledImg)));
                } catch (Exception ex) {
                    SwingUtilities.invokeLater(() -> {
                        imageLabel.setText("Photo unavailable");
                        imageLabel.setForeground(Color.LIGHT_GRAY);
                    });
                }
            }).start();
        } else {
            imageLabel.setText("No photo proof uploaded");
            imageLabel.setForeground(Color.LIGHT_GRAY);
            imageLabel.setBackground(new Color(248, 248, 248));
            imageLabel.setOpaque(true);
        }
        
        imagePanel.add(imageLabel, BorderLayout.CENTER);
        contentPanel.add(imagePanel);
        
        mainPanel.add(contentPanel, BorderLayout.CENTER);
        modal.add(mainPanel);
        modal.setVisible(true);
    }

    private void addDetailField(JPanel panel, String label, String value) {
        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Arial", Font.BOLD, 14));
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(lbl);
        panel.add(Box.createVerticalStrut(4));
        
        JLabel val = new JLabel(value != null ? value : "N/A");
        val.setFont(new Font("Arial", Font.PLAIN, 14));
        val.setForeground(Color.GRAY);
        val.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(val);
        panel.add(Box.createVerticalStrut(15));
    }

    private void showWebcamScanner(JDialog parent, JTextField targetField) {
        Webcam webcam = Webcam.getDefault();
        if (webcam == null) {
            JOptionPane.showMessageDialog(parent, "No webcam detected.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Show a temporary status dialog while initializing
        JDialog loadingDialog = new JDialog(parent, "Initializing Camera", true);
        loadingDialog.setLayout(new BorderLayout());
        JLabel statusLabel = new JLabel("Please wait while the camera starts...", SwingConstants.CENTER);
        statusLabel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        loadingDialog.add(statusLabel);
        loadingDialog.pack();
        loadingDialog.setLocationRelativeTo(parent);

        new Thread(() -> {
            try {
                if (webcam.isOpen()) webcam.close();
                webcam.setViewSize(WebcamResolution.VGA.getSize());
                
                if (webcam.open()) {
                    SwingUtilities.invokeLater(() -> {
                        loadingDialog.dispose();
                        startScannerDialog(parent, webcam, targetField);
                    });
                } else {
                    SwingUtilities.invokeLater(() -> {
                        loadingDialog.dispose();
                        JOptionPane.showMessageDialog(parent, "⚠️ Camera Busy: Could not open webcam.");
                    });
                }
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    loadingDialog.dispose();
                    JOptionPane.showMessageDialog(parent, "Camera Error: " + ex.getMessage());
                });
            }
        }).start();
        
        loadingDialog.setVisible(true);
    }

    private void startScannerDialog(JDialog parent, Webcam webcam, JTextField targetField) {
        WebcamPanel panel = new WebcamPanel(webcam, false); // true means it starts automatically
        panel.setFPSDisplayed(true);
        panel.setMirrored(true);
        
        JDialog scannerDialog = new JDialog(parent, "Live QR Scanner", true);
        scannerDialog.setLayout(new BorderLayout());
        scannerDialog.add(panel, BorderLayout.CENTER);
        
        JLabel hintLabel = new JLabel("Searching for QR Code...", SwingConstants.CENTER);
        hintLabel.setForeground(CUSTOM_TEAL);
        hintLabel.setBorder(new EmptyBorder(10, 10, 10, 10));
        scannerDialog.add(hintLabel, BorderLayout.SOUTH);
        
        scannerDialog.pack();
        scannerDialog.setLocationRelativeTo(parent);

        Timer timer = new Timer(500, null);
        timer.addActionListener(e -> {
            if (!scannerDialog.isVisible()) {
                timer.stop();
                if (webcam.isOpen()) webcam.close();
                return;
            }
            BufferedImage image = webcam.getImage();
            if (image != null) {
                try {
                    String result = com.barangay.utils.QRCodeReader.readQRCode(image);
                    if (result != null) {
                        targetField.setText(result);
                        timer.stop();
                        if (webcam.isOpen()) webcam.close();
                        scannerDialog.dispose();
                        JOptionPane.showMessageDialog(parent, "QR Code Scanned Successfully!");
                    }
                } catch (Exception ex) {}
            }
        });

        scannerDialog.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                timer.stop();
                webcam.close();
            }
        });

        panel.start();
        timer.start();
        scannerDialog.setVisible(true);
    }
    private void captureHandoverPhoto() {
        Webcam webcam = Webcam.getDefault();
        if (webcam == null) {
            JOptionPane.showMessageDialog(this, "No webcam detected.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Show loading dialog
        JDialog loadingDialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Initializing Camera", true);
        loadingDialog.setLayout(new BorderLayout());
        JLabel statusLabel = new JLabel("Please wait while the camera starts...", SwingConstants.CENTER);
        statusLabel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        loadingDialog.add(statusLabel);
        loadingDialog.pack();
        loadingDialog.setLocationRelativeTo(this);

        new Thread(() -> {
            try {
                if (webcam.isOpen()) webcam.close();
                webcam.setViewSize(WebcamResolution.VGA.getSize());
                
                if (webcam.open()) {
                    SwingUtilities.invokeLater(() -> {
                        loadingDialog.dispose();
                        startCaptureDialog(webcam);
                    });
                } else {
                    SwingUtilities.invokeLater(() -> {
                        loadingDialog.dispose();
                        JOptionPane.showMessageDialog(this, "⚠️ Camera Busy: Could not open camera.");
                    });
                }
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    loadingDialog.dispose();
                    JOptionPane.showMessageDialog(this, "Camera Error: " + ex.getMessage());
                });
            }
        }).start();

        loadingDialog.setVisible(true);
    }

    private void startCaptureDialog(Webcam webcam) {
        WebcamPanel panel = new WebcamPanel(webcam, false);
        panel.setMirrored(true);

        JDialog cameraDialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Capture Handover Photo", true);
        cameraDialog.setLayout(new BorderLayout());
        cameraDialog.add(panel, BorderLayout.CENTER);

        JButton captureBtn = new JButton("CAPTURE PHOTO");
        captureBtn.setFont(new Font("Arial", Font.BOLD, 14));
        captureBtn.setBackground(CUSTOM_TEAL);
        captureBtn.setForeground(Color.WHITE);
        captureBtn.setFocusPainted(false);
        captureBtn.setPreferredSize(new Dimension(0, 50));
        captureBtn.addActionListener(e -> {
            capturedProofImage = webcam.getImage();
            webcam.close();
            cameraDialog.dispose();
            com.barangay.utils.SweetAlert.showSuccess((Frame) SwingUtilities.getWindowAncestor(this), "Photo Captured", "The handover photo has been successfully captured.");
        });

        cameraDialog.add(captureBtn, BorderLayout.SOUTH);
        cameraDialog.pack();
        cameraDialog.setLocationRelativeTo(this);
        
        cameraDialog.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                webcam.close();
            }
        });

        panel.start();
        cameraDialog.setVisible(true);
    }
}

package com.barangay.pages;

import com.barangay.services.ResidentService;
import com.barangay.utils.GradientPanel;
import com.barangay.utils.QRCodeReader;
import com.barangay.utils.SweetAlert;
import com.github.sarxos.webcam.Webcam;
import com.github.sarxos.webcam.WebcamPanel;
import com.github.sarxos.webcam.WebcamResolution;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;

public class EvacuationPage extends GradientPanel {
    private static final Color CUSTOM_TEAL = Color.decode("#2F8A9F");
    private static final Color LIGHT_BLUE_BG = new Color(232, 244, 248);

    private ResidentService residentService;
    private DefaultTableModel tableModel;
    private JTable residentsTable;
    private JTextField searchField;
    
    // Pagination variables
    private int currentPage = 1;
    private final int rowsPerPage = 10;
    private java.util.List<Object[]> allEvacueesRows = new java.util.ArrayList<>();
    private JPanel paginationPanel;
    
    // Evacuation Centers list (could be dynamic in future, but hardcoded for now as per request)
    private final String[] evacuationCenters = {"Barangay Hall Gym", "Primary School Multi-purpose", "Day Care Center", "Social Hall"};

    public EvacuationPage() {
        this.residentService = ResidentService.getInstance();
        setLayout(new BorderLayout());

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.setBorder(new EmptyBorder(20, 40, 20, 40));

        // Header Section
        JPanel headerSection = new JPanel(new BorderLayout());
        headerSection.setOpaque(false);
        headerSection.setBorder(new EmptyBorder(0, 0, 20, 0));
        
        JLabel pageTitle = new JLabel("EVACUATION MANAGEMENT");
        pageTitle.setFont(new Font("Arial", Font.BOLD, 24));
        headerSection.add(pageTitle, BorderLayout.WEST);

        // Scan QR Button
        JButton scanButton = new JButton("SCAN QR FOR CHECK-IN");
        scanButton.setBackground(CUSTOM_TEAL);
        scanButton.setForeground(Color.WHITE);
        scanButton.setFont(new Font("Arial", Font.BOLD, 14));
        scanButton.setFocusPainted(false);
        scanButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        scanButton.setBorder(new EmptyBorder(10, 20, 10, 20));
        scanButton.addActionListener(e -> showCheckInDialog());
        headerSection.add(scanButton, BorderLayout.EAST);

        wrapper.add(headerSection, BorderLayout.NORTH);

        // Table Section
        JPanel tableContainer = new JPanel(new BorderLayout());
        tableContainer.setBackground(Color.WHITE);
        tableContainer.setBorder(BorderFactory.createLineBorder(new Color(230, 230, 230)));

        String[] columns = {"ID", "Full Name", "Evacuation Center", "Contact Number", "Check-in Date"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };

        residentsTable = new JTable(tableModel);
        residentsTable.setRowHeight(50);
        residentsTable.setFont(new Font("Arial", Font.PLAIN, 14));
        residentsTable.setShowGrid(false);
        residentsTable.setIntercellSpacing(new Dimension(0, 0));

        // Hide ID column
        residentsTable.getColumnModel().getColumn(0).setMinWidth(0);
        residentsTable.getColumnModel().getColumn(0).setMaxWidth(0);
        residentsTable.getColumnModel().getColumn(0).setPreferredWidth(0);

        // Custom Header
        residentsTable.getTableHeader().setBackground(CUSTOM_TEAL);
        residentsTable.getTableHeader().setForeground(Color.WHITE);
        residentsTable.getTableHeader().setFont(new Font("Arial", Font.BOLD, 14));
        residentsTable.getTableHeader().setPreferredSize(new Dimension(0, 50));

        // BOLD CENTER RENDERER
        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                
                // Make all data bold
                c.setFont(c.getFont().deriveFont(Font.BOLD));
                
                if (column == 2) { // Evacuation Center column
                    c.setForeground(CUSTOM_TEAL);
                } else {
                    c.setForeground(Color.DARK_GRAY);
                }
                setHorizontalAlignment(JLabel.CENTER);
                return c;
            }
        };

        for (int i = 0; i < residentsTable.getColumnCount(); i++) {
            residentsTable.getColumnModel().getColumn(i).setCellRenderer(centerRenderer);
        }

        JScrollPane scrollPane = new JScrollPane(residentsTable);
        scrollPane.setBorder(null);
        scrollPane.getViewport().setBackground(Color.WHITE);
        tableContainer.add(scrollPane, BorderLayout.CENTER);

        // Pagination Panel
        paginationPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 0));
        paginationPanel.setOpaque(false);
        paginationPanel.setBorder(new EmptyBorder(10, 0, 0, 0));
        tableContainer.add(paginationPanel, BorderLayout.SOUTH);

        wrapper.add(tableContainer, BorderLayout.CENTER);

        add(wrapper, BorderLayout.CENTER);

        // Initial data load
        loadEvacuees();
    }

    private void loadEvacuees() {
        new Thread(() -> {
            try {
                // Fetch all heads/residents who have a current_evacuation_center
                JsonArray heads = residentService.getAllHeads();
                java.util.List<Object[]> rows = new java.util.ArrayList<>();
                
                for (JsonElement element : heads) {
                    JsonObject profile = element.getAsJsonObject();
                    if (profile.has("current_evacuation_center") && !profile.get("current_evacuation_center").isJsonNull()) {
                        String evacCenter = profile.get("current_evacuation_center").getAsString();
                        if (evacCenter != null && !evacCenter.isEmpty() && !evacCenter.equals("None")) {
                            String id = profile.get("id").getAsString();
                            String name = profile.get("full_name").getAsString();
                            String contact = profile.has("contact_number") && !profile.get("contact_number").isJsonNull() ? profile.get("contact_number").getAsString() : "N/A";
                            String date = "Today"; 
                            
                            rows.add(new Object[]{id, name, evacCenter, contact, date});
                        }
                    }
                }
                
                SwingUtilities.invokeLater(() -> {
                    allEvacueesRows = rows;
                    currentPage = 1;
                    refreshTableDisplay();
                });
            } catch (IOException e) {
                e.printStackTrace();
            }
        }).start();
    }

    private void refreshTableDisplay() {
        if (tableModel == null) return;
        tableModel.setRowCount(0);

        int start = (currentPage - 1) * rowsPerPage;
        int end = Math.min(start + rowsPerPage, allEvacueesRows.size());

        for (int i = start; i < end; i++) {
            tableModel.addRow(allEvacueesRows.get(i));
        }

        updatePaginationControls();
    }

    private void updatePaginationControls() {
        if (paginationPanel == null) return;
        paginationPanel.removeAll();

        int totalPages = (int) Math.ceil((double) allEvacueesRows.size() / rowsPerPage);
        if (totalPages <= 1) {
            paginationPanel.revalidate();
            paginationPanel.repaint();
            return;
        }

        // Prev Button
        JLabel prev = new JLabel("<");
        prev.setFont(new Font("Arial", Font.BOLD, 16));
        prev.setForeground(CUSTOM_TEAL);
        prev.setCursor(new Cursor(Cursor.HAND_CURSOR));
        prev.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                if (currentPage > 1) {
                    currentPage--;
                    refreshTableDisplay();
                }
            }
        });
        paginationPanel.add(prev);
        paginationPanel.add(Box.createHorizontalStrut(10));

        // Page Numbers
        for (int i = 1; i <= totalPages; i++) {
            final int pgNum = i;
            JLabel pg = new JLabel(String.valueOf(i));
            pg.setFont(new Font("Arial", Font.BOLD, 13));
            pg.setPreferredSize(new Dimension(30, 30));
            pg.setHorizontalAlignment(SwingConstants.CENTER);
            pg.setCursor(new Cursor(Cursor.HAND_CURSOR));

            if (i == currentPage) {
                pg.setOpaque(true);
                pg.setBackground(CUSTOM_TEAL);
                pg.setForeground(Color.WHITE);
            } else {
                pg.setForeground(CUSTOM_TEAL);
            }

            pg.addMouseListener(new java.awt.event.MouseAdapter() {
                @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                    currentPage = pgNum;
                    refreshTableDisplay();
                }
            });
            paginationPanel.add(pg);
            paginationPanel.add(Box.createHorizontalStrut(5));
        }

        // Next Button
        paginationPanel.add(Box.createHorizontalStrut(5));
        JLabel next = new JLabel(">");
        next.setFont(new Font("Arial", Font.BOLD, 16));
        next.setForeground(CUSTOM_TEAL);
        next.setCursor(new Cursor(Cursor.HAND_CURSOR));
        next.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                if (currentPage < totalPages) {
                    currentPage++;
                    refreshTableDisplay();
                }
            }
        });
        paginationPanel.add(next);

        paginationPanel.revalidate();
        paginationPanel.repaint();
    }

    private void showCheckInDialog() {
        Frame parent = (Frame) SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(parent, "Resident Check-in", true);
        dialog.setSize(500, 650);
        dialog.setLocationRelativeTo(parent);
        dialog.setLayout(new BorderLayout());

        JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.Y_AXIS));
        mainPanel.setBorder(new EmptyBorder(30, 30, 30, 30));
        mainPanel.setBackground(Color.WHITE);

        JLabel title = new JLabel("Resident Check-in Scanner");
        title.setFont(new Font("Arial", Font.BOLD, 20));
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        mainPanel.add(title);
        mainPanel.add(Box.createVerticalStrut(20));

        // Resident Name Display (Hidden initially)
        JLabel nameDisplay = new JLabel("Scan a QR code to identify resident");
        nameDisplay.setFont(new Font("Arial", Font.BOLD, 16));
        nameDisplay.setForeground(CUSTOM_TEAL);
        nameDisplay.setAlignmentX(Component.CENTER_ALIGNMENT);
        mainPanel.add(nameDisplay);
        mainPanel.add(Box.createVerticalStrut(20));

        // Evacuation Center Selection
        JLabel evacLabel = new JLabel("Select Evacuation Center:");
        evacLabel.setFont(new Font("Arial", Font.BOLD, 14));
        evacLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        mainPanel.add(evacLabel);
        mainPanel.add(Box.createVerticalStrut(10));

        JComboBox<String> centerDropdown = new JComboBox<>(evacuationCenters);
        centerDropdown.setMaximumSize(new Dimension(Integer.MAX_VALUE, 45));
        centerDropdown.setFont(new Font("Arial", Font.PLAIN, 14));
        mainPanel.add(centerDropdown);
        mainPanel.add(Box.createVerticalStrut(30));

        // QR Input / User ID field
        JTextField residentIdField = new JTextField();
        residentIdField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 45));
        residentIdField.setFont(new Font("Arial", Font.PLAIN, 14));
        residentIdField.setBorder(BorderFactory.createTitledBorder("Resident ID / Scanned Code"));
        
        // Final variable for use in lambda
        final String[] resolvedId = {null};

        residentIdField.addActionListener(e -> {
            String query = residentIdField.getText().trim();
            if (!query.isEmpty()) {
                new Thread(() -> {
                    try {
                        JsonObject res = com.barangay.services.ReliefService.getInstance().getResidentInfo(query);
                        if (res != null) {
                            resolvedId[0] = res.get("id").getAsString();
                            String name = res.get("full_name").getAsString();
                            SwingUtilities.invokeLater(() -> {
                                nameDisplay.setText("Check-in: " + name);
                                nameDisplay.setForeground(new Color(40, 167, 69)); // Green
                            });
                        } else {
                            SwingUtilities.invokeLater(() -> {
                                nameDisplay.setText("Resident not found");
                                nameDisplay.setForeground(Color.RED);
                                resolvedId[0] = null;
                            });
                        }
                    } catch (Exception ex) {}
                }).start();
            }
        });

        mainPanel.add(residentIdField);
        mainPanel.add(Box.createVerticalStrut(20));

        JButton cameraBtn = new JButton("OPEN CAMERA SCANNER");
        cameraBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 45));
        cameraBtn.setBackground(CUSTOM_TEAL);
        cameraBtn.setForeground(Color.WHITE);
        cameraBtn.setFont(new Font("Arial", Font.BOLD, 14));
        cameraBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        cameraBtn.addActionListener(e -> showWebcamScanner(dialog, residentIdField));
        mainPanel.add(cameraBtn);
        mainPanel.add(Box.createVerticalGlue());

        JButton confirmBtn = new JButton("CONFIRM CHECK-IN");
        confirmBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 55));
        confirmBtn.setBackground(Color.decode("#28A745"));
        confirmBtn.setForeground(Color.WHITE);
        confirmBtn.setFont(new Font("Arial", Font.BOLD, 16));
        confirmBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        confirmBtn.addActionListener(e -> {
            String idToUse = resolvedId[0] != null ? resolvedId[0] : residentIdField.getText().trim();
            String center = (String) centerDropdown.getSelectedItem();
            if (idToUse.isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "Please scan or enter Resident ID.");
                return;
            }
            performCheckIn(dialog, idToUse, center);
        });
        mainPanel.add(confirmBtn);

        dialog.add(mainPanel, BorderLayout.CENTER);
        dialog.setVisible(true);
    }

    private void performCheckIn(JDialog dialog, String residentId, String evacuationCenter) {
        new Thread(() -> {
            try {
                // Update resident profile
                JsonObject updateData = new JsonObject();
                updateData.addProperty("current_evacuation_center", evacuationCenter);
                
                // We use updateProfile which we know exists in ResidentService
                residentService.updateProfile(residentId, updateData);

                SwingUtilities.invokeLater(() -> {
                    dialog.dispose();
                    SweetAlert.showSuccess((Frame) SwingUtilities.getWindowAncestor(this), "Check-in Successful", 
                        "Resident has been checked into " + evacuationCenter);
                    loadEvacuees();
                });
            } catch (IOException e) {
                SwingUtilities.invokeLater(() -> {
                    JOptionPane.showMessageDialog(dialog, "Error during check-in: " + e.getMessage());
                });
            }
        }).start();
    }

    private void showWebcamScanner(JDialog parent, JTextField targetField) {
        Webcam webcam = Webcam.getDefault();
        if (webcam == null) {
            JOptionPane.showMessageDialog(parent, "No webcam detected.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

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
                        startScanner(parent, webcam, targetField);
                    });
                } else {
                    SwingUtilities.invokeLater(() -> {
                        loadingDialog.dispose();
                        JOptionPane.showMessageDialog(parent, "Camera Busy: Could not open webcam.");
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

    private void startScanner(JDialog parent, Webcam webcam, JTextField targetField) {
        WebcamPanel panel = new WebcamPanel(webcam, false);
        panel.setMirrored(true);
        
        JDialog scannerDialog = new JDialog(parent, "Scan Resident QR", true);
        scannerDialog.setLayout(new BorderLayout());
        scannerDialog.add(panel, BorderLayout.CENTER);
        
        JLabel hintLabel = new JLabel("Hold QR code in front of the camera", SwingConstants.CENTER);
        hintLabel.setForeground(CUSTOM_TEAL);
        hintLabel.setFont(new Font("Arial", Font.BOLD, 14));
        hintLabel.setBorder(new EmptyBorder(15, 15, 15, 15));
        scannerDialog.add(hintLabel, BorderLayout.SOUTH);
        
        scannerDialog.pack();
        scannerDialog.setLocationRelativeTo(parent);

        // Faster polling (200ms instead of 500ms) for more responsive scanning
        Timer timer = new Timer(200, null);
        timer.addActionListener(e -> {
            if (!scannerDialog.isVisible()) {
                timer.stop();
                if (webcam.isOpen()) webcam.close();
                return;
            }
            BufferedImage image = webcam.getImage();
            if (image != null) {
                try {
                    String result = QRCodeReader.readQRCode(image);
                    if (result != null) {
                        targetField.setText(result);
                        
                        // Visual feedback on the hint label
                        hintLabel.setText("QR CODE DETECTED!");
                        hintLabel.setForeground(new Color(40, 167, 69)); // Success Green
                        
                        // Trigger resolution logic
                        for (java.awt.event.ActionListener al : targetField.getActionListeners()) {
                            al.actionPerformed(new java.awt.event.ActionEvent(targetField, java.awt.event.ActionEvent.ACTION_PERFORMED, null));
                        }
                        
                        // Brief pause to show success before closing
                        Timer closeTimer = new Timer(500, ev -> {
                            timer.stop();
                            if (webcam.isOpen()) webcam.close();
                            scannerDialog.dispose();
                        });
                        closeTimer.setRepeats(false);
                        closeTimer.start();
                    }
                } catch (Exception ex) {
                    // Not found is common during scanning, just keep trying
                }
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
}

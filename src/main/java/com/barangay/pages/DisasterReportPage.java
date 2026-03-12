package com.barangay.pages;

import com.barangay.utils.GradientPanel;
import com.barangay.utils.UIHelper;
import com.barangay.services.AnnouncementService;
import com.barangay.components.DatePicker;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import javax.swing.text.JTextComponent;
import java.io.IOException;
import java.time.LocalDate;

public class DisasterReportPage extends GradientPanel {
    private static final long serialVersionUID = 1L;

    private JTextField reportTitleField;
    private JTextField affectedStreetsField;
    private JComboBox<String> disasterTypeDropdown;
    private JTextField dateField;
    private JTextField familiesAffectedField;
    private JTextArea additionalNotesArea;
    private JTextField landmarkField;
    private JTextField latitudeField;
    private JTextField longitudeField;
    private Double manualLat = null;
    private Double manualLng = null;
    private JLabel preciseLocationLabel;
    private File selectedImage = null;
    private JLabel uploadLabel;
    private JFileChooser imageChooser;
    private java.util.List<String> selectedStreets = new java.util.ArrayList<>(); // Store selected streets
    
    // Backend service
    private AnnouncementService announcementService;
    
    // ⭐ For managing report cards - now includes image
    private JPanel cardsContainer;
    private java.util.List<Object[]> reportsList = new java.util.ArrayList<>(); // [title, type, description, imageUrl, date, post_id, status]
    
    // Pagination for Recent Reports
    private int currentRecentPage = 1;
    private final int itemsPerPage = 5;
    private JPanel recentPaginationPanel;



    public DisasterReportPage() {
        // Initialize backend service
        announcementService = AnnouncementService.getInstance();
        
        // ⭐ Pre-initialize file chooser to avoid 10-second delay
        imageChooser = new JFileChooser();
        imageChooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Image files", "jpg", "jpeg", "png", "gif"));
        
        setLayout(new BorderLayout());
        // ⭐ HeaderPanel removed - now at top level in main app

        JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.Y_AXIS));
        mainPanel.setOpaque(false);
        mainPanel.setBorder(new EmptyBorder(20, 20, 20, 20));

        JLabel pageTitle = new JLabel("DISASTER REPORTING");
        pageTitle.setFont(new Font("Arial", Font.BOLD, 24));
        pageTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        mainPanel.add(pageTitle);
        mainPanel.add(Box.createVerticalStrut(20));

        // ⭐ Create light blue background container
        JPanel blueContainer = new JPanel(new BorderLayout());
        blueContainer.setBackground(new Color(232, 244, 248)); // #E8F4F8
        blueContainer.setBorder(new EmptyBorder(20, 20, 0, 20)); // No bottom padding
        
        // ⭐ Create tabbed interface inside the blue container
        JTabbedPane tabbedPane = new JTabbedPane() {
            @Override
            public Dimension getPreferredSize() {
                // Only use the height of the currently selected tab, not the tallest tab
                Dimension size = super.getPreferredSize();
                int selectedIndex = getSelectedIndex();
                if (selectedIndex >= 0 && selectedIndex < getTabCount()) {
                    Component selected = getComponentAt(selectedIndex);
                    if (selected != null) {
                        Dimension tabSize = selected.getPreferredSize();
                        // Add tab header height (approximately 40px)
                        size.height = tabSize.height + 40;
                    }
                }
                return size;
            }
        };
        tabbedPane.setFont(new Font("Arial", Font.BOLD, 14));
        tabbedPane.setBackground(new Color(232, 244, 248)); // Match blue background
        
        // Set custom UI to control tab underline color
        tabbedPane.setUI(new javax.swing.plaf.basic.BasicTabbedPaneUI() {
            @Override
            protected void paintTabBorder(Graphics g, int tabPlacement, int tabIndex,
                                         int x, int y, int w, int h, boolean isSelected) {
                // Don't paint default border
            }
            
            @Override
            protected void paintContentBorder(Graphics g, int tabPlacement, int selectedIndex) {
                // Paint custom underline for selected tab
                if (selectedIndex >= 0) {
                    g.setColor(new Color(39, 134, 155)); // #2F8A9F underline
                    Rectangle bounds = getTabBounds(selectedIndex, new Rectangle());
                    g.fillRect(bounds.x, bounds.y + bounds.height - 3, bounds.width, 3);
                }
            }
            
            @Override
            protected void paintText(Graphics g, int tabPlacement, Font font, FontMetrics metrics,
                                    int tabIndex, String title, Rectangle textRect, boolean isSelected) {
                g.setFont(font);
                g.setColor(Color.BLACK); // Keep text black for all tabs
                g.drawString(title, textRect.x, textRect.y + metrics.getAscent());
            }
        });
        
        // Create the three tabs
        JPanel newReportTab = createNewReportSection();
        JPanel recentReportsTab = createRecentReportsSection();
        JPanel citizenReportsTab = createCitizenReportsSection();
        
        // Add tabs to the tabbed pane
        tabbedPane.addTab("Disaster Report", newReportTab);
        tabbedPane.addTab("Recent Reports", recentReportsTab);
        tabbedPane.addTab("Citizen Reports", citizenReportsTab);
        
        // Force layout recalculation when switching tabs
        tabbedPane.addChangeListener(e -> {
            tabbedPane.revalidate();
            blueContainer.revalidate();
            mainPanel.revalidate();
        });
        
        // Add tabbed pane to blue container
        blueContainer.add(tabbedPane, BorderLayout.CENTER);
        blueContainer.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        mainPanel.add(blueContainer);

        JScrollPane scrollPane = new JScrollPane(mainPanel);
        scrollPane.setBorder(null);
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);

        add(scrollPane, BorderLayout.CENTER);
        
        // Load existing disaster reports from database
        loadReportsFromDatabase();
        
        // ⭐ Real-time refresh every 30 seconds
        new Timer(30000, e -> {
            if (isShowing()) {
                loadReportsFromDatabase();
            }
        }).start();
    }

    private JPanel createNewReportSection() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(new Color(232, 244, 248)); // Match the blue container
        panel.setBorder(new EmptyBorder(30, 30, 20, 30)); // Reduced bottom padding

        JPanel formPanel = new JPanel();
        formPanel.setLayout(new BoxLayout(formPanel, BoxLayout.Y_AXIS));
        formPanel.setBackground(new Color(232, 244, 248));

        int fieldHeight = 40;

        // -------- ROW 1: Report Title (50%) | Disaster Type (25%) | Date (25%) --------
        JPanel row1 = new JPanel(new GridBagLayout());
        row1.setBackground(new Color(232, 244, 248));
        row1.setMaximumSize(new Dimension(Integer.MAX_VALUE, 85));
        
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.BOTH;
        gbc.gridy = 0;
        gbc.weighty = 1.0;

        // Report Title - 50% width
        gbc.gridx = 0;
        gbc.weightx = 0.5;
        gbc.insets = new Insets(0, 0, 0, 40); // Increased gap to 40px for more spacing
        JPanel titlePanel = new JPanel();
        titlePanel.setLayout(new BoxLayout(titlePanel, BoxLayout.Y_AXIS));
        titlePanel.setBackground(new Color(232, 244, 248));
        JLabel titleLabel = new JLabel("Report Title*");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 13));
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        reportTitleField = new JTextField();
        reportTitleField.setPreferredSize(new Dimension(0, fieldHeight));
        reportTitleField.setMaximumSize(new Dimension(Integer.MAX_VALUE, fieldHeight));
        reportTitleField.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(200, 200, 200), 1),
            new EmptyBorder(8, 8, 8, 8)
        ));
        setPlaceholder(reportTitleField, "e.g., Flash Flood Assessment - Teachers St.");
        JLabel titleHint = new JLabel("<html>Provide a clear, summarizing title for easy identification</html>");
        titleHint.setFont(new Font("Arial", Font.PLAIN, 10));
        titleHint.setForeground(new Color(150, 150, 150));
        titlePanel.add(titleLabel);
        titlePanel.add(Box.createVerticalStrut(5));
        titlePanel.add(reportTitleField);
        titlePanel.add(Box.createVerticalStrut(3));
        titlePanel.add(titleHint);
        row1.add(titlePanel, gbc);

        // Disaster Type - takes remaining space with Date
        gbc.gridx = 1;
        gbc.weightx = 0.25;
        gbc.insets = new Insets(0, 0, 0, 7); // Gap between Disaster Type and Date
        JPanel typePanel = new JPanel();
        typePanel.setLayout(new BoxLayout(typePanel, BoxLayout.Y_AXIS));
        typePanel.setBackground(new Color(232, 244, 248));
        JLabel typeLabel = new JLabel("Disaster Type*");
        typeLabel.setFont(new Font("Arial", Font.BOLD, 13));
        typeLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        disasterTypeDropdown = new JComboBox<>(new String[]{"Select", "Typhoon/Flood", "Fire", "Earthquake"});
        disasterTypeDropdown.setPreferredSize(new Dimension(0, fieldHeight));
        disasterTypeDropdown.setMaximumSize(new Dimension(Integer.MAX_VALUE, fieldHeight));
        disasterTypeDropdown.setBackground(Color.WHITE);
        typePanel.add(typeLabel);
        typePanel.add(Box.createVerticalStrut(5));
        typePanel.add(disasterTypeDropdown);
        row1.add(typePanel, gbc);

        // Date of Incident
        gbc.gridx = 2;
        gbc.weightx = 0.25;
        gbc.insets = new Insets(0, 0, 0, 0); // No right margin for last column
        JPanel datePanel = new JPanel();
        datePanel.setLayout(new BoxLayout(datePanel, BoxLayout.Y_AXIS));
        datePanel.setBackground(new Color(232, 244, 248));
        JLabel dateLabel = new JLabel("Date of Incident*");
        dateLabel.setFont(new Font("Arial", Font.BOLD, 13));
        dateLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        dateField = new JTextField("mm/dd/year");
        dateField.setPreferredSize(new Dimension(0, fieldHeight));
        dateField.setMaximumSize(new Dimension(Integer.MAX_VALUE, fieldHeight));
        dateField.setEditable(false);
        dateField.setCursor(new Cursor(Cursor.HAND_CURSOR));
        dateField.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(200, 200, 200), 1),
            new EmptyBorder(8, 8, 8, 8)
        ));
        dateField.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent e) {
                showDatePicker(panel);
            }
        });
        // Allow opening picker via Space or Enter when tabbed in
        dateField.addKeyListener(new java.awt.event.KeyAdapter() {
            @Override
            public void keyPressed(java.awt.event.KeyEvent e) {
                if (e.getKeyCode() == java.awt.event.KeyEvent.VK_ENTER || e.getKeyCode() == java.awt.event.KeyEvent.VK_SPACE) {
                    showDatePicker(panel);
                }
            }
        });
        datePanel.add(dateLabel);
        datePanel.add(Box.createVerticalStrut(5));
        datePanel.add(dateField);
        row1.add(datePanel, gbc);

        formPanel.add(row1);
        formPanel.add(Box.createVerticalStrut(20));

        // -------- ROW 2: Immediate Needs (50%) | Affected Streets (50%) --------
        JPanel row2 = new JPanel(new GridBagLayout());
        row2.setBackground(new Color(232, 244, 248));
        row2.setMaximumSize(new Dimension(Integer.MAX_VALUE, 220)); // Increased from 150 to fit more components
        
        GridBagConstraints gbc2 = new GridBagConstraints();
        gbc2.fill = GridBagConstraints.BOTH;
        gbc2.gridy = 0;
        gbc2.weighty = 1.0;

        // Immediate Needs - 50% width (aligns with Report Title)
        gbc2.gridx = 0;
        gbc2.weightx = 0.5;
        gbc2.insets = new Insets(0, 0, 0, 40); // Increased gap to 40px
        JPanel needsPanel = new JPanel();
        needsPanel.setLayout(new BoxLayout(needsPanel, BoxLayout.Y_AXIS));
        needsPanel.setBackground(new Color(232, 244, 248));
        JLabel needsLabel = new JLabel("Immediate Needs (Mandatory Report)*");
        needsLabel.setFont(new Font("Arial", Font.BOLD, 13));
        needsLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        additionalNotesArea = new JTextArea(4, 20);
        additionalNotesArea.setLineWrap(true);
        additionalNotesArea.setWrapStyleWord(true);
        additionalNotesArea.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(200, 200, 200), 1),
            new EmptyBorder(8, 8, 8, 8)
        ));
        setPlaceholder(additionalNotesArea, "Provide a detailed summary of the damage, evacuation status, and immediate relief requirements.");
        additionalNotesArea.setFocusTraversalKeys(KeyboardFocusManager.FORWARD_TRAVERSAL_KEYS, 
            java.util.Collections.singleton(KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_TAB, 0)));
        additionalNotesArea.setFocusTraversalKeys(KeyboardFocusManager.BACKWARD_TRAVERSAL_KEYS, 
            java.util.Collections.singleton(KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_TAB, java.awt.event.InputEvent.SHIFT_DOWN_MASK)));

        JScrollPane needsScroll = new JScrollPane(additionalNotesArea);
        needsScroll.setBorder(null);
        needsScroll.setPreferredSize(new Dimension(0, 120));
        needsScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 120));
        needsPanel.add(needsLabel);
        needsPanel.add(Box.createVerticalStrut(5));
        needsPanel.add(needsScroll);
        row2.add(needsPanel, gbc2);

        // Auto-detected Street Address - replaces manual dropdown
        gbc2.gridx = 1;
        gbc2.weightx = 0.5;
        gbc2.insets = new Insets(0, 0, 0, 0);
        JPanel streetsPanel = new JPanel();
        streetsPanel.setLayout(new BoxLayout(streetsPanel, BoxLayout.Y_AXIS));
        streetsPanel.setBackground(new Color(232, 244, 248));
        JLabel streetsLabel = new JLabel("Detected Affected Area*");
        streetsLabel.setFont(new Font("Arial", Font.BOLD, 13));
        streetsLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        affectedStreetsField = new JTextField("Pin location on map to detect street...");
        affectedStreetsField.setPreferredSize(new Dimension(0, fieldHeight));
        affectedStreetsField.setMaximumSize(new Dimension(Integer.MAX_VALUE, fieldHeight));
        affectedStreetsField.setEditable(false);
        affectedStreetsField.setFocusable(false);
        affectedStreetsField.setBackground(new Color(245, 245, 245));
        affectedStreetsField.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(200, 200, 200), 1),
            new EmptyBorder(8, 8, 8, 8)
        ));

        // Info box about pinning
        JPanel infoBox = new JPanel(new BorderLayout());
        infoBox.setBackground(new Color(202, 237, 247));
        infoBox.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(47, 138, 159), 1),
            new EmptyBorder(10, 10, 10, 10)
        ));
        infoBox.setPreferredSize(new Dimension(0, 70));
        infoBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));
        
        JLabel infoLabel = new JLabel("<html><b>AUTOMATION ACTIVE:</b> Area is now detected automatically via Map Pinning. Manual selection is no longer required.</html>");
        infoLabel.setFont(new Font("Arial", Font.PLAIN, 11));
        infoLabel.setForeground(new Color(47, 138, 159));
        infoBox.add(infoLabel, BorderLayout.CENTER);

        streetsPanel.add(streetsLabel);
        streetsPanel.add(Box.createVerticalStrut(5));
        streetsPanel.add(affectedStreetsField);
        streetsPanel.add(Box.createVerticalStrut(10));
        streetsPanel.add(infoBox);
        row2.add(streetsPanel, gbc2);

        formPanel.add(row2);
        formPanel.add(Box.createVerticalStrut(20));
        
        // --- COORDINATES ROW ---
        JPanel coordsRow = new JPanel(new GridBagLayout());
        coordsRow.setBackground(new Color(232, 244, 248));
        coordsRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 85));
        
        GridBagConstraints gbcCoords = new GridBagConstraints();
        gbcCoords.fill = GridBagConstraints.BOTH;
        gbcCoords.gridy = 0;
        gbcCoords.weighty = 1.0;
        gbcCoords.insets = new Insets(0, 0, 0, 15);

        // Latitude
        gbcCoords.gridx = 0;
        gbcCoords.weightx = 0.3;
        JPanel latPanel = new JPanel();
        latPanel.setLayout(new BoxLayout(latPanel, BoxLayout.Y_AXIS));
        latPanel.setBackground(new Color(232, 244, 248));
        JLabel latLabel = new JLabel("Latitude");
        latLabel.setFont(new Font("Arial", Font.BOLD, 13));
        latitudeField = new JTextField();
        latitudeField.setPreferredSize(new Dimension(0, fieldHeight));
        latitudeField.setEditable(false);
        latitudeField.setFocusable(false);
        latitudeField.setBackground(new Color(245, 245, 245));
        latitudeField.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(200, 200, 200)),
            new EmptyBorder(8, 8, 8, 8)
        ));
        latPanel.add(latLabel);
        latPanel.add(Box.createVerticalStrut(5));
        latPanel.add(latitudeField);
        coordsRow.add(latPanel, gbcCoords);

        // Longitude
        gbcCoords.gridx = 1;
        gbcCoords.weightx = 0.3;
        JPanel lngPanel = new JPanel();
        lngPanel.setLayout(new BoxLayout(lngPanel, BoxLayout.Y_AXIS));
        lngPanel.setBackground(new Color(232, 244, 248));
        JLabel lngLabel = new JLabel("Longitude");
        lngLabel.setFont(new Font("Arial", Font.BOLD, 13));
        longitudeField = new JTextField();
        longitudeField.setPreferredSize(new Dimension(0, fieldHeight));
        longitudeField.setEditable(false);
        longitudeField.setFocusable(false);
        longitudeField.setBackground(new Color(245, 245, 245));
        longitudeField.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(200, 200, 200)),
            new EmptyBorder(8, 8, 8, 8)
        ));
        lngPanel.add(lngLabel);
        lngPanel.add(Box.createVerticalStrut(5));
        lngPanel.add(longitudeField);
        coordsRow.add(lngPanel, gbcCoords);

        // Map Button
        gbcCoords.gridx = 2;
        gbcCoords.weightx = 0.4;
        gbcCoords.insets = new Insets(20, 0, 0, 0); // Align with fields
        JButton mapPickerBtn = new JButton("<html><b>📍 OPEN MAP PICKER</b><br><small>MANUAL PINNING</small></html>");
        mapPickerBtn.setBackground(new Color(39, 134, 155));
        mapPickerBtn.setForeground(Color.WHITE);
        mapPickerBtn.setFocusPainted(false);
        mapPickerBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        mapPickerBtn.addActionListener(e -> {
            Window parent = SwingUtilities.getWindowAncestor(DisasterReportPage.this);
            com.barangay.components.LocationPickerDialog picker = 
                new com.barangay.components.LocationPickerDialog((Frame)parent, (lat, lng, address) -> {
                    manualLat = lat;
                    manualLng = lng;
                    latitudeField.setText(String.format("%.6f", lat));
                    longitudeField.setText(String.format("%.6f", lng));
                    affectedStreetsField.setText(address); // Set auto-detected street
                    preciseLocationLabel.setText("✓ Location & Street auto-synced via Map Picker");
                    preciseLocationLabel.setForeground(new Color(40, 167, 69));
                });
            picker.setVisible(true);
        });
        coordsRow.add(mapPickerBtn, gbcCoords);

        formPanel.add(coordsRow);
        formPanel.add(Box.createVerticalStrut(10));

        preciseLocationLabel = new JLabel("No precise location set (using street defaults)");
        preciseLocationLabel.setFont(new Font("Arial", Font.ITALIC, 11));
        preciseLocationLabel.setForeground(Color.GRAY);
        formPanel.add(preciseLocationLabel);
        formPanel.add(Box.createVerticalStrut(20));

        // -------- ROW 3: Estimated Families (25%) | Landmark (25%) | Evidence/Photos (50%) --------
        JPanel row3 = new JPanel(new GridBagLayout());
        row3.setBackground(new Color(232, 244, 248));
        row3.setMaximumSize(new Dimension(Integer.MAX_VALUE, 180));
        
        GridBagConstraints gbc3 = new GridBagConstraints();
        gbc3.fill = GridBagConstraints.BOTH;
        gbc3.gridy = 0;
        gbc3.weighty = 1.0;

        // Families Affected - 25% width
        gbc3.gridx = 0;
        gbc3.weightx = 0.25;
        gbc3.insets = new Insets(0, 0, 0, 10); 
        JPanel familiesPanel = new JPanel();
        familiesPanel.setLayout(new BoxLayout(familiesPanel, BoxLayout.Y_AXIS));
        familiesPanel.setBackground(new Color(232, 244, 248));

        JLabel fLabel = new JLabel("Families Affected*");
        fLabel.setFont(new Font("Arial", Font.BOLD, 13));
        fLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        familiesAffectedField = new JTextField("0");
        familiesAffectedField.setPreferredSize(new Dimension(0, fieldHeight));
        familiesAffectedField.setMaximumSize(new Dimension(Integer.MAX_VALUE, fieldHeight));
        familiesAffectedField.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(200, 200, 200), 1),
            new EmptyBorder(8, 8, 8, 8)
        ));
        setPlaceholder(familiesAffectedField, "0");
        
        // Only allow numbers
        familiesAffectedField.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyTyped(java.awt.event.KeyEvent e) {
                if (!Character.isDigit(e.getKeyChar())) e.consume();
            }
        });
        
        familiesPanel.add(fLabel);
        familiesPanel.add(Box.createVerticalStrut(5));
        familiesPanel.add(familiesAffectedField);
        row3.add(familiesPanel, gbc3);

        // Landmark / House No - 25% width
        gbc3.gridx = 1;
        gbc3.weightx = 0.25;
        gbc3.insets = new Insets(0, 0, 0, 40); 
        JPanel landmarkPanel = new JPanel();
        landmarkPanel.setLayout(new BoxLayout(landmarkPanel, BoxLayout.Y_AXIS));
        landmarkPanel.setBackground(new Color(232, 244, 248));

        JLabel lLabel = new JLabel("Landmark / House No.*");
        lLabel.setFont(new Font("Arial", Font.BOLD, 13));
        lLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        landmarkField = new JTextField();
        landmarkField.setPreferredSize(new Dimension(0, fieldHeight));
        landmarkField.setMaximumSize(new Dimension(Integer.MAX_VALUE, fieldHeight));
        landmarkField.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(200, 200, 200), 1),
            new EmptyBorder(8, 8, 8, 8)
        ));
        setPlaceholder(landmarkField, "e.g., Near St. Jude Chapel");
        
        JLabel landmarkHint = new JLabel("Specify house no. for fires");
        landmarkHint.setFont(new Font("Arial", Font.PLAIN, 10));
        landmarkHint.setForeground(new Color(150, 150, 150));
        
        landmarkPanel.add(lLabel);
        landmarkPanel.add(Box.createVerticalStrut(5));
        landmarkPanel.add(landmarkField);
        landmarkPanel.add(Box.createVerticalStrut(3));
        landmarkPanel.add(landmarkHint);
        row3.add(landmarkPanel, gbc3);

        // Conditional Hint updating for Disaster Type
        disasterTypeDropdown.addActionListener(e -> {
            String selected = (String) disasterTypeDropdown.getSelectedItem();
            if ("Fire".equals(selected)) {
                landmarkHint.setText("Required: Please specify exact house number.");
                landmarkHint.setForeground(new Color(196, 26, 26)); // Red alert
            } else {
                landmarkHint.setText("Specify house no. or nearest landmark.");
                landmarkHint.setForeground(new Color(150, 150, 150));
            }
        });

        // Evidence/Photos Upload - 50% width
        gbc3.gridx = 2;
        gbc3.weightx = 0.5;
        gbc3.insets = new Insets(0, 0, 0, 0);
        JPanel photosPanel = new JPanel();
        photosPanel.setLayout(new BoxLayout(photosPanel, BoxLayout.Y_AXIS));
        photosPanel.setBackground(new Color(232, 244, 248));
        JLabel photosLabel = new JLabel("Evidence / Photos");
        photosLabel.setFont(new Font("Arial", Font.BOLD, 13));
        photosLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        JPanel uploadArea = new JPanel(new BorderLayout());
        uploadArea.setBackground(new Color(202, 237, 247));
        uploadArea.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(47, 138, 159), 2),
            new EmptyBorder(20, 20, 20, 20)
        ));
        uploadArea.setPreferredSize(new Dimension(0, 70));
        uploadArea.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));
        uploadArea.setCursor(new Cursor(Cursor.HAND_CURSOR));
        
        uploadLabel = new JLabel("+ Upload Image", SwingConstants.CENTER);
        uploadLabel.setFont(new Font("Arial", Font.BOLD, 13));
        uploadLabel.setForeground(new Color(47, 138, 159));
        uploadArea.add(uploadLabel, BorderLayout.CENTER);
        
        java.awt.event.MouseAdapter uploadClick = new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent e) {
                uploadImage(uploadLabel);
            }
        };
        uploadArea.addMouseListener(uploadClick);
        uploadLabel.addMouseListener(uploadClick);
        
        photosPanel.add(photosLabel);
        photosPanel.add(Box.createVerticalStrut(5));
        photosPanel.add(uploadArea);
        row3.add(photosPanel, gbc3);
        formPanel.add(row3);

        // Create the Submit Report button 
        JButton submitBtn = new JButton("Submit Report");
        submitBtn.setPreferredSize(new Dimension(Integer.MAX_VALUE, 45));
        submitBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 45));
        submitBtn.setBackground(new Color(47, 138, 159)); // #2F8A9F
        submitBtn.setForeground(Color.WHITE);
        submitBtn.setFont(new Font("Arial", Font.BOLD, 14));
        submitBtn.setFocusPainted(false);
        submitBtn.setBorderPainted(false);
        submitBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        submitBtn.addActionListener(e -> submitReport());
        
        // Add button to a container to handle padding/width
        JPanel buttonContainer = new JPanel(new BorderLayout());
        buttonContainer.setBackground(new Color(232, 244, 248));
        buttonContainer.setBorder(new EmptyBorder(80, 0, 20, 0)); // 80px top margin to separate from form
        buttonContainer.add(submitBtn, BorderLayout.CENTER);
        
        formPanel.add(buttonContainer);
        formPanel.setBorder(new EmptyBorder(0, 0, 20, 0)); // Add bottom padding to formPanel

        // Add formPanel directly to a scroll-friendly wrapper
        JPanel scrollWrapper = new JPanel(new BorderLayout());
        scrollWrapper.setBackground(new Color(232, 244, 248));
        scrollWrapper.add(formPanel, BorderLayout.NORTH); // Align to top

        panel.add(scrollWrapper, BorderLayout.NORTH);
        
        return panel;
    }

    private JPanel createRecentReportsSection() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(new Color(232, 244, 248)); // Match blue background
        panel.setBorder(new EmptyBorder(30, 30, 20, 30)); // Reduced bottom padding

        JLabel title = new JLabel("Recent Reports");
        title.setFont(new Font("Arial", Font.BOLD, 16));
        title.setBorder(new EmptyBorder(0, 0, 10, 0));
        title.setForeground(Color.BLACK);
        panel.add(title, BorderLayout.NORTH);

        // ⭐ Create scrollable panel for report cards
        cardsContainer = new JPanel();
        cardsContainer.setLayout(new BoxLayout(cardsContainer, BoxLayout.Y_AXIS));
        cardsContainer.setOpaque(false); // Transparent to show panel's blue background
        cardsContainer.setBackground(new Color(232, 244, 248));
        
        // Initialize sample report data (with actual images from assets)
        // Create temporary files from resources for display
        File floodImg = null;
        File fireImg = null;
        File earthquakeImg = null;
        
        try {
            // Try to create temp files from resource streams
            java.io.InputStream floodStream = getClass().getResourceAsStream("/com/barangay/assets/flood.jpg");
            java.io.InputStream fireStream = getClass().getResourceAsStream("/com/barangay/assets/fire.jpg");
            java.io.InputStream earthquakeStream = getClass().getResourceAsStream("/com/barangay/assets/earthquake.jpg");
            
            if (floodStream != null) {
                floodImg = File.createTempFile("flood", ".jpg");
                floodImg.deleteOnExit();
                java.nio.file.Files.copy(floodStream, floodImg.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                floodStream.close();
            }
            
            if (fireStream != null) {
                fireImg = File.createTempFile("fire", ".jpg");
                fireImg.deleteOnExit();
                java.nio.file.Files.copy(fireStream, fireImg.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                fireStream.close();
            }
            
            if (earthquakeStream != null) {
                earthquakeImg = File.createTempFile("earthquake", ".jpg");
                earthquakeImg.deleteOnExit();
                java.nio.file.Files.copy(earthquakeStream, earthquakeImg.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                earthquakeStream.close();
            }
        } catch (Exception e) {
            System.err.println("Could not load images from resources: " + e.getMessage());
        }
        
        reportsList.add(new Object[]{"Typhoon Report - August", "Typhoon/Flood", "Severe flooding in Sitio 1 and Sitio 2. Multiple families in J.P. Rizal St. and Paguio St. displaced and in need of immediate assistance.", (floodImg != null ? floodImg.getAbsolutePath() : null), "2024-08-15", -1L, "Approved"});
        reportsList.add(new Object[]{"Fire Incident - J. Abad Santos St", "Fire", "Fire broke out in residential area in Sitio 4. 12 families affected in J. Abad Santos St, immediate shelter needed.", (fireImg != null ? fireImg.getAbsolutePath() : null), "2024-08-20", -1L, "Approved"});
        reportsList.add(new Object[]{"Earthquake Alert - Sitio 3", "Earthquake", "Magnitude 5.2 earthquake caused structural damage to several buildings in M. Aquino St. and Francisco Park.", (earthquakeImg != null ? earthquakeImg.getAbsolutePath() : null), "2024-08-22", -1L, "Approved"});
        
        // Create cards for initial reports
        refreshReportCards();
        
        // Create cards for initial reports
        refreshReportCards();
        
        // Wrap cardsContainer to prevent it from stretching tabbedPane height
        JPanel cardsWrapper = new JPanel(new BorderLayout());
        cardsWrapper.setOpaque(false);
        cardsWrapper.add(cardsContainer, BorderLayout.NORTH);
        
        panel.add(cardsWrapper, BorderLayout.NORTH);

        // Recent Reports Pagination Panel
        recentPaginationPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 0));
        recentPaginationPanel.setOpaque(false);
        recentPaginationPanel.setBorder(new EmptyBorder(10, 0, 10, 0));
        panel.add(recentPaginationPanel, BorderLayout.SOUTH);

        return panel;
    }

    private JPanel citizenCardsContainer;
    private java.util.List<JsonObject> citizenReportsList = new java.util.ArrayList<>();
    
    // Pagination for Citizen Reports
    private int currentCitizenPage = 1;
    private JPanel citizenPaginationPanel;

    private JPanel createCitizenReportsSection() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(new Color(232, 244, 248)); // Match blue background
        panel.setBorder(new EmptyBorder(30, 30, 20, 30));

        JLabel title = new JLabel("Citizen Reports Pending Approval");
        title.setFont(new Font("Arial", Font.BOLD, 16));
        title.setBorder(new EmptyBorder(0, 0, 10, 0));
        title.setForeground(Color.BLACK);
        panel.add(title, BorderLayout.NORTH);

        citizenCardsContainer = new JPanel();
        citizenCardsContainer.setLayout(new BoxLayout(citizenCardsContainer, BoxLayout.Y_AXIS));
        citizenCardsContainer.setOpaque(false);
        citizenCardsContainer.setBackground(new Color(232, 244, 248));

        JScrollPane scrollPane = new JScrollPane(citizenCardsContainer);
        scrollPane.setBorder(null);
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);

        JPanel cardsWrapper = new JPanel(new BorderLayout());
        cardsWrapper.setOpaque(false);
        cardsWrapper.add(scrollPane, BorderLayout.CENTER);

        panel.add(cardsWrapper, BorderLayout.CENTER);

        // Citizen Reports Pagination Panel
        citizenPaginationPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 0));
        citizenPaginationPanel.setOpaque(false);
        citizenPaginationPanel.setBorder(new EmptyBorder(10, 0, 10, 0));
        panel.add(citizenPaginationPanel, BorderLayout.SOUTH);

        return panel;
    }
    
    // ⭐ Reusable Capsule Panel for better performance
    private static class CapsulePanel extends JPanel {
        private final int radius;
        public CapsulePanel(int radius) {
            this.radius = radius;
            setOpaque(false);
            setBackground(Color.WHITE);
            setBorder(new EmptyBorder(15, 25, 15, 25));
        }
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(getBackground());
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);
            g2.setColor(new Color(220, 220, 220));
            g2.setStroke(new BasicStroke(1));
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private java.util.Map<String, ImageIcon> iconCache = new java.util.HashMap<>();
    
    // Add logic to populate citizen reports list inside loadReportsFromDatabase
    // and refreshing citizenCardsContainer
    private JPanel createReportCard(String title, String type, String description, String imageUrl, String date, long postId, String status) {
        CapsulePanel card = new CapsulePanel(50);
        card.setLayout(new BorderLayout());
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 100));
        card.setCursor(new Cursor(Cursor.HAND_CURSOR));
        
        // Image icon on the left (if available)
        if (imageUrl != null && !imageUrl.isEmpty()) {
            JPanel imageWrapper = new JPanel(new BorderLayout());
            imageWrapper.setOpaque(false);
            imageWrapper.setPreferredSize(new Dimension(65, 65));
            imageWrapper.setMinimumSize(new Dimension(65, 65));
            imageWrapper.setMaximumSize(new Dimension(65, 65));
            imageWrapper.setBorder(new EmptyBorder(0, 0, 0, 15));
            
            JLabel imageLabel = new JLabel();
            imageLabel.setHorizontalAlignment(SwingConstants.CENTER);
            imageWrapper.add(imageLabel, BorderLayout.CENTER);
            card.add(imageWrapper, BorderLayout.WEST);
            
            if (iconCache.containsKey(imageUrl)) {
                imageLabel.setIcon(iconCache.get(imageUrl));
            } else {
                new SwingWorker<ImageIcon, Void>() {
                    @Override
                    protected ImageIcon doInBackground() throws Exception {
                        try {
                            BufferedImage img = null;
                            if (imageUrl.startsWith("http")) img = ImageIO.read(new java.net.URL(imageUrl));
                            else img = ImageIO.read(new File(imageUrl));
                            
                            if (img == null) return null;
                            int target = 50;
                            double scale = Math.min((double)target/img.getWidth(), (double)target/img.getHeight());
                            int w = (int)(img.getWidth() * scale);
                            int h = (int)(img.getHeight() * scale);
                            Image scaled = img.getScaledInstance(w, h, Image.SCALE_SMOOTH);
                            return new ImageIcon(scaled);
                        } catch (Exception e) { return null; }
                    }
                    @Override
                    protected void done() {
                        try {
                            ImageIcon icon = get();
                            if (icon != null) {
                                iconCache.put(imageUrl, icon);
                                imageLabel.setIcon(icon);
                            } else {
                                imageLabel.setText("🖼️");
                                imageLabel.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 20));
                            }
                        } catch (Exception e) { }
                    }
                }.execute();
            }
        }
        
        // Content panel
        JPanel contentPanel = new JPanel();
        contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));
        contentPanel.setBackground(Color.WHITE);
        contentPanel.setOpaque(false);
        
        // Title
        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 14));
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        contentPanel.add(titleLabel);
        contentPanel.add(Box.createVerticalStrut(8));
        
        // Date and Type
        JLabel infoLabel = new JLabel(date + " • " + type);
        infoLabel.setFont(new Font("Arial", Font.PLAIN, 12));
        infoLabel.setForeground(new Color(100, 100, 100));
        infoLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        contentPanel.add(infoLabel);
        
        card.add(contentPanel, BorderLayout.CENTER);
        
        // --- Action Buttons (Right Side) ---
        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actionPanel.setOpaque(false);
        
        if (status.equalsIgnoreCase("Approved") || status.equalsIgnoreCase("Pending")) {
            JButton resolveBtn = new JButton("Resolve Pin");
            resolveBtn.setFont(new Font("Arial", Font.BOLD, 11));
            resolveBtn.setBackground(new Color(40, 167, 69)); // Success green
            resolveBtn.setForeground(Color.WHITE);
            resolveBtn.setFocusPainted(false);
            resolveBtn.setBorder(BorderFactory.createEmptyBorder(5, 12, 5, 12));
            resolveBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
            
            resolveBtn.addActionListener(e -> {
                int confirm = JOptionPane.showConfirmDialog(this, 
                    "Mark this disaster as Resolved? This will remove the pin from the live map.", 
                    "Confirm Resolution", JOptionPane.YES_NO_OPTION);
                
                if (confirm == JOptionPane.YES_OPTION) {
                    new Thread(() -> {
                        try {
                            JsonObject update = new JsonObject();
                            update.addProperty("status", "Resolved");
                            announcementService.updateAnnouncement(postId, update);
                            
                            SwingUtilities.invokeLater(() -> {
                                com.barangay.utils.SweetAlert.showSuccess((Frame) SwingUtilities.getWindowAncestor(this), 
                                    "Resolved", "The disaster has been marked as resolved and removed from the map.");
                                loadReportsFromDatabase(); // Refresh
                            });
                        } catch (Exception ex) {
                            ex.printStackTrace();
                        }
                    }).start();
                }
            });
            
            // ⭐ NEW: Hard Delete Button
            JButton deleteBtn = new JButton("Delete");
            deleteBtn.setFont(new Font("Arial", Font.BOLD, 11));
            deleteBtn.setBackground(new Color(196, 26, 26)); // Red
            deleteBtn.setForeground(Color.WHITE);
            deleteBtn.setFocusPainted(false);
            deleteBtn.setBorder(BorderFactory.createEmptyBorder(5, 12, 5, 12));
            deleteBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
            
            deleteBtn.addActionListener(e -> {
                int confirm = JOptionPane.showConfirmDialog(this, 
                    "PERMANENTLY DELETE this report? This cannot be undone.", 
                    "Confirm Delete", JOptionPane.YES_NO_OPTION);
                
                if (confirm == JOptionPane.YES_OPTION) {
                    new Thread(() -> {
                        try {
                            announcementService.deleteAnnouncement(postId);
                            
                            SwingUtilities.invokeLater(() -> {
                                com.barangay.utils.SweetAlert.showSuccess((Frame) SwingUtilities.getWindowAncestor(this), 
                                    "Deleted", "The report has been permanently deleted.");
                                loadReportsFromDatabase(); // Refresh
                            });
                        } catch (Exception ex) {
                            ex.printStackTrace();
                        }
                    }).start();
                }
            });
            
            actionPanel.add(resolveBtn);
            actionPanel.add(deleteBtn);
        } else if (status.equalsIgnoreCase("Resolved")) {
            JLabel resolvedBadge = new JLabel("RESOLVED");
            resolvedBadge.setFont(new Font("Arial", Font.BOLD, 10));
            resolvedBadge.setForeground(new Color(100, 100, 100));
            actionPanel.add(resolvedBadge);
        }
        
        card.add(actionPanel, BorderLayout.EAST);
        
        // Add click listener to show modal
        card.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                showReportDetailsModal(title, type, description, imageUrl, date);
            }
            
            @Override
            public void mouseEntered(java.awt.event.MouseEvent e) {
                card.setBackground(new Color(245, 245, 245));
                card.repaint();
            }
            
            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
                card.setBackground(Color.WHITE);
                card.repaint();
            }
        });
        
        return card;
    }
    
    private void showReportDetailsModal(String title, String type, String description, String imageUrl, String date) {
        Window parentWindow = SwingUtilities.getWindowAncestor(this);
        JDialog modal = new JDialog((Frame) parentWindow, "", true);
        modal.setUndecorated(true);
        modal.setSize(520, 580);
        modal.setLocationRelativeTo(parentWindow);
        
        // Main wrapper with shadow-like border effect
        JPanel mainWrapper = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Color.WHITE);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 25, 25);
                g2.setColor(new Color(220, 220, 220));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 25, 25);
                g2.dispose();
            }
        };
        mainWrapper.setOpaque(false);
        
        JPanel contentPanel = new JPanel();
        contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));
        contentPanel.setBorder(new EmptyBorder(25, 35, 25, 35));
        contentPanel.setOpaque(false);
        
        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setAlignmentX(Component.LEFT_ALIGNMENT);
        header.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        
        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 22));
        
        JButton closeBtn = new JButton();
        closeBtn.setIcon(UIHelper.loadImageIcon(getClass(), "/com/barangay/assets/xx.png", 15, 15));
        if (closeBtn.getIcon() == null || ((ImageIcon)closeBtn.getIcon()).getIconWidth() <= 1) {
            closeBtn.setText("✕");
            closeBtn.setFont(new Font("Arial", Font.PLAIN, 18));
            closeBtn.setForeground(Color.GRAY);
        }
        closeBtn.setBorderPainted(false);
        closeBtn.setContentAreaFilled(false);
        closeBtn.setFocusPainted(false);
        closeBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        closeBtn.addActionListener(e -> modal.dispose());
        
        header.add(titleLabel, BorderLayout.WEST);
        header.add(closeBtn, BorderLayout.EAST);
        contentPanel.add(header);
        
        // Date and Type Info
        JLabel dateLabel = new JLabel(date + " • " + type);
        dateLabel.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        dateLabel.setForeground(Color.GRAY);
        dateLabel.setBorder(new EmptyBorder(0, 2, 0, 0));
        dateLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        contentPanel.add(dateLabel);
        
        contentPanel.add(Box.createVerticalStrut(15));
        
        // Image Container (Clean Light Gray Border)
        JPanel imageBox = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(245, 245, 245));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 15, 15);
                g2.setColor(new Color(230, 230, 230));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 15, 15);
                g2.dispose();
            }
        };
        imageBox.setOpaque(false);
        imageBox.setPreferredSize(new Dimension(450, 260));
        imageBox.setMaximumSize(new Dimension(450, 260));
        imageBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        JLabel imageLabel = new JLabel();
        imageLabel.setHorizontalAlignment(SwingConstants.CENTER);
        
        if (imageUrl != null && !imageUrl.isEmpty()) {
            new SwingWorker<ImageIcon, Void>() {
                @Override
                protected ImageIcon doInBackground() throws Exception {
                    try {
                        BufferedImage img = null;
                        try {
                            if (imageUrl.startsWith("http")) {
                                img = ImageIO.read(new java.net.URL(imageUrl));
                            } else {
                                img = ImageIO.read(new File(imageUrl));
                            }
                        } catch (Exception e) {
                            // Fallback to Toolkit for robust decoding
                            Image backupImg = Toolkit.getDefaultToolkit().createImage(imageUrl);
                            MediaTracker tracker = new MediaTracker(new Canvas());
                            tracker.addImage(backupImg, 0);
                            tracker.waitForID(0);
                            if (backupImg.getWidth(null) > 0) {
                                img = new BufferedImage(backupImg.getWidth(null), backupImg.getHeight(null), BufferedImage.TYPE_INT_ARGB);
                                Graphics g = img.getGraphics();
                                g.drawImage(backupImg, 0, 0, null);
                                g.dispose();
                            }
                        }
                        
                        if (img == null) return null;
                        
                        int targetW = 430;
                        int targetH = 240;
                        double scale = Math.min((double)targetW/img.getWidth(), (double)targetH/img.getHeight());
                        int finalW = (int)(img.getWidth() * scale);
                        int finalH = (int)(img.getHeight() * scale);
                        
                        Image scaled = img.getScaledInstance(finalW, finalH, Image.SCALE_SMOOTH);
                        return new ImageIcon(scaled);
                    } catch (Exception e) {
                        e.printStackTrace();
                        return null; 
                    }
                }
                @Override
                protected void done() {
                    try {
                        ImageIcon icon = get();
                        if (icon != null) imageLabel.setIcon(icon);
                        else showPlaceholderIcon(imageLabel);
                    } catch (Exception e) { showPlaceholderIcon(imageLabel); }
                }
            }.execute();
        } else {
            showPlaceholderIcon(imageLabel);
        }
        
        imageBox.add(imageLabel, BorderLayout.CENTER);
        contentPanel.add(imageBox);
        
        contentPanel.add(Box.createVerticalStrut(20));
        
        // Description header
        JLabel descHeader = new JLabel("Report Details:");
        descHeader.setFont(new Font("Segoe UI", Font.BOLD, 15));
        descHeader.setAlignmentX(Component.LEFT_ALIGNMENT);
        contentPanel.add(descHeader);
        contentPanel.add(Box.createVerticalStrut(5));
        
        // Body Content
        JTextArea bodyText = new JTextArea(description);
        bodyText.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        bodyText.setLineWrap(true);
        bodyText.setWrapStyleWord(true);
        bodyText.setEditable(false);
        bodyText.setOpaque(false);
        bodyText.setForeground(new Color(50, 50, 50));
        
        JScrollPane bodyScroll = new JScrollPane(bodyText);
        bodyScroll.setBorder(null);
        bodyScroll.setOpaque(false);
        bodyScroll.getViewport().setOpaque(false);
        bodyScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 150));
        bodyScroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        contentPanel.add(bodyScroll);
        
        contentPanel.add(Box.createVerticalGlue());
        
        mainWrapper.add(contentPanel, BorderLayout.CENTER);
        modal.add(mainWrapper);
        modal.setVisible(true);
    }

    private void showPlaceholderIcon(JLabel label) {
        label.setText("🖼️");
        label.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 64));
        label.setForeground(new Color(200, 200, 200));
    }

    private void uploadImage(JLabel label) {
        if (imageChooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            selectedImage = imageChooser.getSelectedFile();
            label.setText("✔ Image: " + selectedImage.getName());
            label.setForeground(new Color(40, 167, 69)); // Success green
        }
    }

    private void submitReport() {
        String streetInfo = affectedStreetsField.getText().trim();
        boolean hasStreet = !streetInfo.isEmpty() && !streetInfo.contains("Pin location");

        String titleText = reportTitleField.getText();
        String notesText = additionalNotesArea.getText();
        String landmarkText = landmarkField.getText().trim();
        String titlePlaceholder = "e.g., Flash Flood Assessment - Teachers St.";
        String notesPlaceholder = "Provide a detailed summary of the damage, evacuation status, and immediate relief requirements.";
        String landmarkPlaceholder = "e.g., Near St. Jude Chapel";

        String type = disasterTypeDropdown.getSelectedItem().toString();
        boolean isFire = "Fire".equals(type);
        
        String familiesText = familiesAffectedField.getText().trim();
        boolean hasFamilies = !familiesText.isEmpty() && !familiesText.equals("0") && !familiesText.equals("Families Affected*");
        boolean hasDate = !dateField.getText().equals("mm/dd/year");
        boolean hasType = !type.equals("Select");

        if (titleText.trim().isEmpty() || titleText.equals(titlePlaceholder) ||
                !hasStreet || !hasDate || !hasType || !hasFamilies ||
                notesText.trim().isEmpty() || notesText.equals(notesPlaceholder) ||
                (isFire && (landmarkText.isEmpty() || landmarkText.equals(landmarkPlaceholder)))) {
            
            String msg = "Please fill all mandatory fields! (Title, Type, Date, Street, Families Affected, and Needs)";
            if (isFire) msg += " House No. is also required for fire reports.";
            
            com.barangay.utils.SweetAlert.showWarning((Frame) SwingUtilities.getWindowAncestor(this), "Incomplete Form", msg);
            return;
        }

        // ⭐ Add new report to the reports list (with specific type)
        String title = titleText;
        
        // Include families affected in the description for visibility in the cards
        // PRIORITY: Use auto-detected field if it has been updated from the map
        if (streetInfo.isEmpty() || streetInfo.contains("Pin location")) {
            streetInfo = !selectedStreets.isEmpty() ? String.join(", ", selectedStreets) : "Unknown Location";
        }
        
        String families = familiesAffectedField.getText().trim();
        if (families.equals("0") && familiesAffectedField.getForeground().equals(Color.GRAY)) {
            families = "0";
        }
        
        int familiesCount = 0;
        try {
            if (!families.isEmpty()) familiesCount = Integer.parseInt(families);
        } catch (NumberFormatException e) {
            // Keep at 0 if invalid
        }
        
        // Body contains the full report details from staff
        String description = notesText;
        String finalLocation = streetInfo; 
        if (!landmarkText.isEmpty() && !landmarkText.equals(landmarkPlaceholder)) {
            finalLocation = landmarkText + ", " + streetInfo;
        }
        
        try {
            // Save to database announcements table
            String imageUrl = null;
            if (selectedImage != null) {
                try {
                    // Upload image to Supabase Storage and get full public URL
                    imageUrl = announcementService.uploadAnnouncementImage(selectedImage);
                } catch (Exception uploadError) {
                    System.err.println("Image upload failed: " + uploadError.getMessage());
                    // Fallback to absolute path so it shows locally even if upload fails
                    imageUrl = selectedImage.getAbsolutePath(); 
                }
            }
            
            // Lookup coordinates or use manual pin
        double[] coords;
        
        // Prioritize manual fields if they contain valid numbers
        try {
            if (!latitudeField.getText().isEmpty() && !longitudeField.getText().isEmpty()) {
                manualLat = Double.parseDouble(latitudeField.getText().trim());
                manualLng = Double.parseDouble(longitudeField.getText().trim());
            }
        } catch (NumberFormatException e) {
            // Revert to null if invalid
            manualLat = null;
            manualLng = null;
        }

        if (manualLat != null && manualLng != null) {
            coords = new double[]{manualLat, manualLng};
        } else {
                String primaryLocation = !selectedStreets.isEmpty() ? selectedStreets.get(0) : 
                                       (!affectedStreetsField.getText().contains("Pin location") ? affectedStreetsField.getText().trim() : "");
                coords = com.barangay.utils.CoordinateRegistry.getCoordinates(primaryLocation);
            }
            
            JsonObject announcement = announcementService.createAnnouncement(
                title,            // Title (prefix removed for cleanliness)
                description,
                imageUrl,
                "Barangay Staff", // Author
                type + " Disaster", // Specific type (e.g., "Fire Disaster") for database distinction
                null,             // Linked Drive ID
                streetInfo,       // Affected Street
                familiesCount,    // Families Affected
                dateField.getText(), // Event Date (Date of Incident)
                null,             // Event Time (not used in disaster)
                finalLocation,    // Location (Specific details)
                coords[0],        // Latitude
                coords[1],        // Longitude
                "Approved"        // ⭐ Status (Directly Approved for map visibility)
            );
            
            if (announcement != null) {
                long postId = announcement.get("post_id").getAsLong();
                String status = "Approved"; 
                
                // Add to beginning of list (most recent first)
                reportsList.add(0, new Object[]{title, type, description, imageUrl, dateField.getText(), postId, status});
                
                // Refresh the cards display
                refreshReportCards();
                
                // ⭐ Refresh Map Data Immediately
                new Thread(() -> com.barangay.services.DisasterService.getInstance().refreshData()).start();
                
                clearForm();
                com.barangay.utils.SweetAlert.showSuccess((Frame) SwingUtilities.getWindowAncestor(this), "Success!", "Report submitted and added to Recent Reports!");
            } else {
                com.barangay.utils.SweetAlert.showError((Frame) SwingUtilities.getWindowAncestor(this), "Submission Error", "Failed to save report. The database returned an empty response.");
            }
        } catch (IOException e) {
            e.printStackTrace();
            com.barangay.utils.SweetAlert.showError((Frame) SwingUtilities.getWindowAncestor(this), "Database Error", "Error connecting to database: " + e.getMessage());
        }
    }
    
    // Load disaster reports from database announcements table
private void loadReportsFromDatabase() {
    new Thread(() -> {
        try {
            // ⭐ Fetch ALL announcements to ensure no resident reports are missed
            JsonArray allAnnouncements = announcementService.getAllAnnouncements();
            
            java.util.List<Object[]> staffReports = new java.util.ArrayList<>();
            java.util.List<JsonObject> citizenReports = new java.util.ArrayList<>();
            
            if (allAnnouncements != null) {
                for (int i = 0; i < allAnnouncements.size(); i++) {
                    JsonObject announcement = allAnnouncements.get(i).getAsJsonObject();
                    String author = announcement.has("author") && !announcement.get("author").isJsonNull() ? 
                                   announcement.get("author").getAsString().trim() : "Unknown";
                    String typeStr = announcement.has("type") && !announcement.get("type").isJsonNull() ? 
                                    announcement.get("type").getAsString() : "";
                    
                    // Logic based on USER request:
                    // Author is Staff or Admin -> Recent Reports tab ONLY (if Disaster related)
                    // Anyone else -> Citizen Reports tab ONLY
                    boolean isOfficial = author.equalsIgnoreCase("Barangay Staff") || author.equalsIgnoreCase("Barangay Admin");
                    
                    if (isOfficial) {
                        // For official reports, only show if it's disaster-related to keep the tab clean
                        if (typeStr.toLowerCase().contains("disaster")) {
                            String title = announcement.has("title") ? announcement.get("title").getAsString() : "No Title";
                            String description = announcement.has("body") ? announcement.get("body").getAsString() : "No Description";
                            String type = typeStr.replace(" Disaster", "");
                            String date = announcement.has("event_date") && !announcement.get("event_date").isJsonNull() ? announcement.get("event_date").getAsString() : 
                                         (announcement.has("created_at") && !announcement.get("created_at").isJsonNull() ? announcement.get("created_at").getAsString().substring(0, 10) : LocalDate.now().toString());
                            
                            String imageUrl = announcement.has("image_url") && !announcement.get("image_url").isJsonNull() ? announcement.get("image_url").getAsString() : null;
                            long postId = announcement.has("post_id") ? announcement.get("post_id").getAsLong() : -1;
                            String status = announcement.has("status") ? announcement.get("status").getAsString() : "Approved";
                            
                            staffReports.add(new Object[]{title, type, description, imageUrl, date, postId, status});
                        }
                    } else {
                        // --- Process for Citizen Reports Tab ---
                        // Show all non-official reports regardless of type/status as requested by user
                        citizenReports.add(announcement);
                    }
                }
            }
            
            SwingUtilities.invokeLater(() -> {
                reportsList.clear();
                reportsList.addAll(staffReports);
                refreshReportCards();
                
                citizenReportsList.clear();
                citizenReportsList.addAll(citizenReports);
                refreshCitizenReportCards();
            });
            
        } catch (IOException e) {
            e.printStackTrace();
            System.err.println("Error loading reports: " + e.getMessage());
        }
    }).start();
}

    private void refreshReportCards() {
        if (cardsContainer == null) return;
        cardsContainer.removeAll();
        
        if (reportsList.isEmpty()) {
            JLabel emptyLbl = new JLabel("No recent disaster reports.");
            emptyLbl.setFont(new Font("Arial", Font.ITALIC, 14));
            emptyLbl.setForeground(Color.GRAY);
            emptyLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
            cardsContainer.add(Box.createVerticalStrut(50));
            cardsContainer.add(emptyLbl);
        } else {
            // Apply Pagination
            int start = (currentRecentPage - 1) * itemsPerPage;
            int end = Math.min(start + itemsPerPage, reportsList.size());
            
            // If current page is empty due to deletions, go back
            if (start >= reportsList.size() && reportsList.size() > 0) {
                currentRecentPage = (int) Math.ceil((double) reportsList.size() / itemsPerPage);
                refreshReportCards();
                return;
            }

            for (int i = start; i < end; i++) {
                Object[] report = reportsList.get(i);
                JPanel card = createReportCard(
                    (String)report[0], (String)report[1], (String)report[2], 
                    (String)report[3], (String)report[4], (long)report[5], (String)report[6]
                );
                cardsContainer.add(card);
                cardsContainer.add(Box.createVerticalStrut(15));
            }
            cardsContainer.add(Box.createVerticalGlue());
        }
        
        updateRecentPagination();
        cardsContainer.revalidate();
        cardsContainer.repaint();
    }

    private void updateRecentPagination() {
        if (recentPaginationPanel == null) return;
        recentPaginationPanel.removeAll();

        int totalPages = (int) Math.ceil((double) reportsList.size() / itemsPerPage);
        if (totalPages <= 1) {
            recentPaginationPanel.revalidate();
            recentPaginationPanel.repaint();
            return;
        }

        // Prev Button
        JLabel prev = new JLabel("<");
        prev.setFont(new Font("Arial", Font.BOLD, 16));
        prev.setForeground(new Color(39, 134, 155));
        prev.setCursor(new Cursor(Cursor.HAND_CURSOR));
        prev.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                if (currentRecentPage > 1) {
                    currentRecentPage--;
                    refreshReportCards();
                }
            }
        });
        recentPaginationPanel.add(prev);
        recentPaginationPanel.add(Box.createHorizontalStrut(10));

        // Page Numbers
        for (int i = 1; i <= totalPages; i++) {
            final int pgNum = i;
            JLabel pg = new JLabel(String.valueOf(i));
            pg.setFont(new Font("Arial", Font.BOLD, 13));
            pg.setPreferredSize(new Dimension(30, 30));
            pg.setHorizontalAlignment(SwingConstants.CENTER);
            pg.setCursor(new Cursor(Cursor.HAND_CURSOR));

            if (i == currentRecentPage) {
                pg.setOpaque(true);
                pg.setBackground(new Color(39, 134, 155));
                pg.setForeground(Color.WHITE);
            } else {
                pg.setForeground(new Color(39, 134, 155));
            }

            pg.addMouseListener(new java.awt.event.MouseAdapter() {
                @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                    currentRecentPage = pgNum;
                    refreshReportCards();
                }
            });
            recentPaginationPanel.add(pg);
            recentPaginationPanel.add(Box.createHorizontalStrut(5));
        }

        // Next Button
        recentPaginationPanel.add(Box.createHorizontalStrut(5));
        JLabel next = new JLabel(">");
        next.setFont(new Font("Arial", Font.BOLD, 16));
        next.setForeground(new Color(39, 134, 155));
        next.setCursor(new Cursor(Cursor.HAND_CURSOR));
        next.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                if (currentRecentPage < totalPages) {
                    currentRecentPage++;
                    refreshReportCards();
                }
            }
        });
        recentPaginationPanel.add(next);

        recentPaginationPanel.revalidate();
        recentPaginationPanel.repaint();
    }

    private void refreshCitizenReportCards() {
        if (citizenCardsContainer == null) return;
        citizenCardsContainer.removeAll();
        
        if (citizenReportsList.isEmpty()) {
            JLabel emptyLbl = new JLabel("No pending citizen reports.");
            emptyLbl.setFont(new Font("Arial", Font.ITALIC, 14));
            emptyLbl.setForeground(Color.GRAY);
            emptyLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
            citizenCardsContainer.add(Box.createVerticalStrut(50));
            citizenCardsContainer.add(emptyLbl);
        } else {
            // Apply Pagination
            int start = (currentCitizenPage - 1) * itemsPerPage;
            int end = Math.min(start + itemsPerPage, citizenReportsList.size());
            
            // If current page is empty due to deletions, go back
            if (start >= citizenReportsList.size() && citizenReportsList.size() > 0) {
                currentCitizenPage = (int) Math.ceil((double) citizenReportsList.size() / itemsPerPage);
                refreshCitizenReportCards();
                return;
            }

            for (int i = start; i < end; i++) {
                JsonObject report = citizenReportsList.get(i);
                long postId = report.get("post_id").getAsLong();
                String title = report.has("title") ? report.get("title").getAsString() : "Untitled";
                String body = report.has("body") ? report.get("body").getAsString() : "No details.";
                String imageUrl = report.has("image_url") && !report.get("image_url").isJsonNull() ? report.get("image_url").getAsString() : null;
                String date = report.has("created_at") ? report.get("created_at").getAsString().substring(0, 10) : "N/A";
                
                JPanel card = createCitizenReportCard(report, title, body, imageUrl, date, postId);
                citizenCardsContainer.add(card);
                citizenCardsContainer.add(Box.createVerticalStrut(15));
            }
            citizenCardsContainer.add(Box.createVerticalGlue());
        }
        
        updateCitizenPagination();
        citizenCardsContainer.revalidate();
        citizenCardsContainer.repaint();
    }

    private void updateCitizenPagination() {
        if (citizenPaginationPanel == null) return;
        citizenPaginationPanel.removeAll();

        int totalPages = (int) Math.ceil((double) citizenReportsList.size() / itemsPerPage);
        if (totalPages <= 1) {
            citizenPaginationPanel.revalidate();
            citizenPaginationPanel.repaint();
            return;
        }

        // Prev Button
        JLabel prev = new JLabel("<");
        prev.setFont(new Font("Arial", Font.BOLD, 16));
        prev.setForeground(new Color(39, 134, 155));
        prev.setCursor(new Cursor(Cursor.HAND_CURSOR));
        prev.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                if (currentCitizenPage > 1) {
                    currentCitizenPage--;
                    refreshCitizenReportCards();
                }
            }
        });
        citizenPaginationPanel.add(prev);
        citizenPaginationPanel.add(Box.createHorizontalStrut(10));

        // Page Numbers
        for (int i = 1; i <= totalPages; i++) {
            final int pgNum = i;
            JLabel pg = new JLabel(String.valueOf(i));
            pg.setFont(new Font("Arial", Font.BOLD, 13));
            pg.setPreferredSize(new Dimension(30, 30));
            pg.setHorizontalAlignment(SwingConstants.CENTER);
            pg.setCursor(new Cursor(Cursor.HAND_CURSOR));

            if (i == currentCitizenPage) {
                pg.setOpaque(true);
                pg.setBackground(new Color(39, 134, 155));
                pg.setForeground(Color.WHITE);
            } else {
                pg.setForeground(new Color(39, 134, 155));
            }

            pg.addMouseListener(new java.awt.event.MouseAdapter() {
                @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                    currentCitizenPage = pgNum;
                    refreshCitizenReportCards();
                }
            });
            citizenPaginationPanel.add(pg);
            citizenPaginationPanel.add(Box.createHorizontalStrut(5));
        }

        // Next Button
        citizenPaginationPanel.add(Box.createHorizontalStrut(5));
        JLabel next = new JLabel(">");
        next.setFont(new Font("Arial", Font.BOLD, 16));
        next.setForeground(new Color(39, 134, 155));
        next.setCursor(new Cursor(Cursor.HAND_CURSOR));
        next.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                if (currentCitizenPage < totalPages) {
                    currentCitizenPage++;
                    refreshCitizenReportCards();
                }
            }
        });
        citizenPaginationPanel.add(next);

        citizenPaginationPanel.revalidate();
        citizenPaginationPanel.repaint();
    }
    
    private JPanel createCitizenReportCard(JsonObject reportData, String title, String body, String imageUrl, String date, long postId) {
        CapsulePanel card = new CapsulePanel(50);
        card.setLayout(new BorderLayout());
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 100));
        card.setCursor(new Cursor(Cursor.HAND_CURSOR));
        
        // Image logic (similar to regular report card)
        if (imageUrl != null && !imageUrl.isEmpty()) {
            JPanel imageWrapper = new JPanel(new BorderLayout());
            imageWrapper.setOpaque(false);
            imageWrapper.setPreferredSize(new Dimension(65, 65));
            imageWrapper.setMinimumSize(new Dimension(65, 65));
            imageWrapper.setMaximumSize(new Dimension(65, 65));
            imageWrapper.setBorder(new EmptyBorder(0, 0, 0, 15));
            
            JLabel imageLabel = new JLabel();
            imageLabel.setHorizontalAlignment(SwingConstants.CENTER);
            imageWrapper.add(imageLabel, BorderLayout.CENTER);
            card.add(imageWrapper, BorderLayout.WEST);
            
            if (iconCache.containsKey(imageUrl)) {
                imageLabel.setIcon(iconCache.get(imageUrl));
            } else {
                new SwingWorker<ImageIcon, Void>() {
                    @Override
                    protected ImageIcon doInBackground() throws Exception {
                        try {
                            BufferedImage img = null;
                            if (imageUrl.startsWith("http")) img = ImageIO.read(new java.net.URL(imageUrl));
                            else img = ImageIO.read(new File(imageUrl));
                            
                            if (img == null) return null;
                            int target = 50;
                            double scale = Math.min((double)target/img.getWidth(), (double)target/img.getHeight());
                            int w = (int)(img.getWidth() * scale);
                            int h = (int)(img.getHeight() * scale);
                            Image scaled = img.getScaledInstance(w, h, Image.SCALE_SMOOTH);
                            return new ImageIcon(scaled);
                        } catch (Exception e) { return null; }
                    }
                    @Override
                    protected void done() {
                        try {
                            ImageIcon icon = get();
                            if (icon != null) {
                                iconCache.put(imageUrl, icon);
                                imageLabel.setIcon(icon);
                            } else {
                                imageLabel.setText("🖼️");
                                imageLabel.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 20));
                            }
                        } catch (Exception e) { }
                    }
                }.execute();
            }
        }
        
        // Content
        JPanel contentPanel = new JPanel();
        contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));
        contentPanel.setOpaque(false);
        
        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 14));
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        contentPanel.add(titleLabel);
        contentPanel.add(Box.createVerticalStrut(5));
        
        String status = reportData.has("status") ? reportData.get("status").getAsString() : "Pending";
        JLabel infoLabel = new JLabel(date + " • " + status);
        infoLabel.setFont(new Font("Arial", Font.PLAIN, 12));
        
        if ("Approved".equalsIgnoreCase(status)) {
            infoLabel.setForeground(new Color(40, 167, 69)); // Success green
        } else if ("Rejected".equalsIgnoreCase(status)) {
            infoLabel.setForeground(new Color(196, 26, 26)); // Red for rejected
        } else {
            infoLabel.setForeground(Color.GRAY); // Gray for pending
        }
        infoLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        contentPanel.add(infoLabel);
        
        card.add(contentPanel, BorderLayout.CENTER);
        
        // Review Button
        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actionPanel.setOpaque(false);
        JButton reviewBtn = new JButton("Review & Edit");
        reviewBtn.setFont(new Font("Arial", Font.BOLD, 12));
        reviewBtn.setBackground(new Color(39, 134, 155));
        reviewBtn.setForeground(Color.WHITE);
        reviewBtn.setFocusPainted(false);
        reviewBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        reviewBtn.addActionListener(e -> showCitizenReportReviewModal(reportData, title, body, imageUrl, date, postId));
        
        actionPanel.add(reviewBtn);
        card.add(actionPanel, BorderLayout.EAST);
        
        card.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                showCitizenReportReviewModal(reportData, title, body, imageUrl, date, postId);
            }
            @Override
            public void mouseEntered(java.awt.event.MouseEvent e) {
                card.setBackground(new Color(245, 245, 245));
                card.repaint();
            }
            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
                card.setBackground(Color.WHITE);
                card.repaint();
            }
        });
        
        return card;
    }
    
    private void showCitizenReportReviewModal(JsonObject reportData, String title, String body, String imageUrl, String date, long postId) {
        Window parentWindow = SwingUtilities.getWindowAncestor(this);
        JDialog modal = new JDialog((Frame) parentWindow, "", true);
        modal.setUndecorated(true);
        modal.setSize(520, 720); 
        modal.setLocationRelativeTo(parentWindow);
        
        // Main wrapper with shadow-like border effect
        JPanel mainWrapper = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Color.WHITE);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 25, 25);
                g2.setColor(new Color(220, 220, 220));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 25, 25);
                g2.dispose();
            }
        };
        mainWrapper.setOpaque(false);
        
        JPanel contentPanel = new JPanel();
        contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));
        contentPanel.setBorder(new EmptyBorder(25, 35, 25, 35));
        contentPanel.setOpaque(false);
        
        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setAlignmentX(Component.LEFT_ALIGNMENT);
        header.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        
        JLabel titleLabel = new JLabel("CITIZEN REPORT");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 24));
        
        JLabel closeBtn = new JLabel();
        try {
            closeBtn.setIcon(UIHelper.loadImageIcon(getClass(), "/com/barangay/assets/xx.png", 15, 15));
        } catch (Exception e) {
            closeBtn.setText("✕");
            closeBtn.setFont(new Font("Arial", Font.BOLD, 18));
        }
        closeBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        closeBtn.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                modal.dispose();
            }
        });
        
        header.add(titleLabel, BorderLayout.WEST);
        header.add(closeBtn, BorderLayout.EAST);
        contentPanel.add(header);
        
        // Date
        JLabel dateLabel = new JLabel("Submitted: " + date);
        dateLabel.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        dateLabel.setForeground(Color.GRAY);
        dateLabel.setBorder(new EmptyBorder(0, 2, 0, 0));
        dateLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        contentPanel.add(dateLabel);
        
        contentPanel.add(Box.createVerticalStrut(15));
        
        // Image Container
        if (imageUrl != null && !imageUrl.isEmpty()) {
            JPanel imageBox = new JPanel(new BorderLayout()) {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(new Color(245, 245, 245));
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 15, 15);
                    g2.setColor(new Color(230, 230, 230));
                    g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 15, 15);
                    g2.dispose();
                }
            };
            imageBox.setOpaque(false);
            imageBox.setPreferredSize(new Dimension(450, 180));
            imageBox.setMaximumSize(new Dimension(450, 180));
            
            JLabel imageLabel = new JLabel();
            imageLabel.setHorizontalAlignment(SwingConstants.CENTER);
            
            new SwingWorker<ImageIcon, Void>() {
                @Override
                protected ImageIcon doInBackground() throws Exception {
                    try {
                        BufferedImage img = null;
                        if (imageUrl.startsWith("http")) img = ImageIO.read(new java.net.URL(imageUrl));
                        else img = ImageIO.read(new File(imageUrl));
                        
                        if (img == null) return null;
                        int targetW = 430;
                        int targetH = 160;
                        double scale = Math.min((double)targetW/img.getWidth(), (double)targetH/img.getHeight());
                        int finalW = (int)(img.getWidth() * scale);
                        int finalH = (int)(img.getHeight() * scale);
                        Image scaled = img.getScaledInstance(finalW, finalH, Image.SCALE_SMOOTH);
                        return new ImageIcon(scaled);
                    } catch (Exception e) { return null; }
                }
                @Override
                protected void done() {
                    try {
                        ImageIcon icon = get();
                        if (icon != null) imageLabel.setIcon(icon);
                    } catch (Exception e) {}
                }
            }.execute();
            
            imageBox.add(imageLabel, BorderLayout.CENTER);
            imageBox.setAlignmentX(Component.LEFT_ALIGNMENT);
            contentPanel.add(imageBox);
            contentPanel.add(Box.createVerticalStrut(20));
        }
        
        // Editable fields
        JLabel editTitleLbl = new JLabel("Edit Title:");
        editTitleLbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
        editTitleLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        contentPanel.add(editTitleLbl);
        contentPanel.add(Box.createVerticalStrut(5));
        
        JTextField editTitleField = new JTextField(title);
        editTitleField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 35));
        editTitleField.setAlignmentX(Component.LEFT_ALIGNMENT);
        contentPanel.add(editTitleField);
        contentPanel.add(Box.createVerticalStrut(15));
        
        JLabel editBodyLbl = new JLabel("Edit Report Body:");
        editBodyLbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
        editBodyLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        contentPanel.add(editBodyLbl);
        contentPanel.add(Box.createVerticalStrut(5));
        
        JTextArea editBodyArea = new JTextArea(body);
        editBodyArea.setLineWrap(true);
        editBodyArea.setWrapStyleWord(true);
        editBodyArea.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        
        JScrollPane scrollEdit = new JScrollPane(editBodyArea);
        scrollEdit.setMaximumSize(new Dimension(Integer.MAX_VALUE, 150));
        scrollEdit.setAlignmentX(Component.LEFT_ALIGNMENT);
        contentPanel.add(scrollEdit);
        
        contentPanel.add(Box.createVerticalStrut(20));
        
        // Actions Bar
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.setAlignmentX(Component.LEFT_ALIGNMENT);
        footer.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));
        
        JButton rejectBtn = new JButton("Reject");
        rejectBtn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        rejectBtn.setForeground(Color.WHITE);
        rejectBtn.setBackground(new Color(196, 26, 26));
        rejectBtn.setFocusPainted(false);
        rejectBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        rejectBtn.setPreferredSize(new Dimension(160, 40));
        rejectBtn.addActionListener(e -> {
            updateReportStatus(postId, null, null, "Rejected");
            modal.dispose();
        });
        
        JButton approveBtn = new JButton("POST & APPROVE");
        approveBtn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        approveBtn.setForeground(Color.WHITE);
        approveBtn.setBackground(new Color(39, 134, 155));
        approveBtn.setFocusPainted(false);
        approveBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        approveBtn.setPreferredSize(new Dimension(160, 40));
        approveBtn.addActionListener(e -> {
            String newTitle = editTitleField.getText().trim();
            String newBody = editBodyArea.getText().trim();
            
            if (newTitle.isEmpty() || newBody.isEmpty()) {
                JOptionPane.showMessageDialog(modal, "Please fill in all fields.");
                return;
            }
            updateReportStatus(postId, newTitle, newBody, "Approved");
            modal.dispose();
        });
        
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnPanel.setOpaque(false);
        btnPanel.add(rejectBtn);
        btnPanel.add(approveBtn);
        
        footer.add(btnPanel, BorderLayout.EAST);
        contentPanel.add(footer);
        
        mainWrapper.add(contentPanel, BorderLayout.CENTER);
        modal.add(mainWrapper);
        modal.setVisible(true);
    }

    private void updateReportStatus(long id, String newTitle, String newBody, String status) {
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                JsonObject update = new JsonObject();
                update.addProperty("status", status);
                if (newTitle != null) update.addProperty("title", newTitle);
                if (newBody != null) update.addProperty("body", newBody);
                
                announcementService.updateAnnouncement(id, update);
                return null;
            }

            @Override
            protected void done() {
                loadReportsFromDatabase();
                com.barangay.utils.SweetAlert.showSuccess((Frame) SwingUtilities.getWindowAncestor(DisasterReportPage.this), 
                    "Report Updated", "Citizen Report " + status.toLowerCase() + " successfully!");
            }
        }.execute();
    }
    

    private void clearForm() {
        reportTitleField.setText("e.g., Flash Flood Assessment - Teachers St.");
        reportTitleField.setForeground(Color.GRAY);
        
        affectedStreetsField.setText("Pin location on map to detect street...");
        
        familiesAffectedField.setText("0");
        familiesAffectedField.setForeground(Color.GRAY);
        
        additionalNotesArea.setText("Provide a detailed summary of the damage, evacuation status, and immediate relief requirements.");
        additionalNotesArea.setForeground(Color.GRAY);
        
        landmarkField.setText("e.g., Near St. Jude Chapel");
        landmarkField.setForeground(Color.GRAY);
        
        dateField.setText("mm/dd/year");
        disasterTypeDropdown.setSelectedIndex(0);
        selectedStreets.clear();
        manualLat = null;
        manualLng = null;
        latitudeField.setText("");
        longitudeField.setText("");
        preciseLocationLabel.setText("Pin a location on the map for precise coordinates");
        preciseLocationLabel.setForeground(Color.GRAY);
        selectedImage = null;
        uploadLabel.setText("+ Upload Image");
        uploadLabel.setForeground(new Color(47, 138, 159));
        uploadLabel.setIcon(null);
    }

    // Show street selection dialog
    private void showStreetSelectionDialog(String[] streets) {
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Select Affected Street", true);
        dialog.setSize(400, 200);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout());
        
        JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.Y_AXIS));
        mainPanel.setBorder(new EmptyBorder(20, 20, 20, 20));
        mainPanel.setBackground(Color.WHITE);
        
        // Label
        JLabel label = new JLabel("Select a street to add:");
        label.setFont(new Font("Arial", Font.BOLD, 14));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        mainPanel.add(label);
        mainPanel.add(Box.createVerticalStrut(15));
        
        // Dropdown
        JComboBox<String> streetCombo = new JComboBox<>(streets);
        streetCombo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        streetCombo.setAlignmentX(Component.LEFT_ALIGNMENT);
        streetCombo.setBackground(Color.WHITE);
        mainPanel.add(streetCombo);
        mainPanel.add(Box.createVerticalStrut(20));
        
        // Buttons panel
        JPanel buttonsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttonsPanel.setBackground(Color.WHITE);
        buttonsPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        buttonsPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        
        JButton addButton = new JButton("Add");
        addButton.setBackground(new Color(47, 138, 159));
        addButton.setForeground(Color.WHITE);
        addButton.setFont(new Font("Arial", Font.BOLD, 12));
        addButton.setFocusPainted(false);
        addButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        addButton.addActionListener(ev -> {
            String selected = (String) streetCombo.getSelectedItem();
            if (selected != null && !selected.equals("Select Street") && !selected.startsWith("---") && !selectedStreets.contains(selected)) {
                selectedStreets.add(selected);
                affectedStreetsField.setText(String.join(", ", selectedStreets));
                JOptionPane.showMessageDialog(dialog, "Street added: " + selected);
            } else if (selectedStreets.contains(selected)) {
                JOptionPane.showMessageDialog(dialog, "Street already added!");
            }
        });
        
        JButton cancelButton = new JButton("Cancel");
        cancelButton.setBackground(Color.LIGHT_GRAY);
        cancelButton.setForeground(Color.BLACK);
        cancelButton.setFont(new Font("Arial", Font.BOLD, 12));
        cancelButton.setFocusPainted(false);
        cancelButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        cancelButton.addActionListener(ev -> dialog.dispose());
        
        buttonsPanel.add(addButton);
        buttonsPanel.add(cancelButton);
        mainPanel.add(buttonsPanel);
        
        dialog.add(mainPanel, BorderLayout.CENTER);
        dialog.setVisible(true);
    }

    private void showDatePicker(JPanel parentPanel) {
        Window parent = SwingUtilities.getWindowAncestor(parentPanel);
        DatePicker picker = new DatePicker(parent);
        picker.setVisible(true);
        String selected = picker.getSelectedDate();
        if (selected != null) dateField.setText(selected);
    }

    private void setPlaceholder(JTextComponent component, String placeholder) {
        component.setText(placeholder);
        component.setForeground(Color.GRAY);
        component.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                if (component.getText().equals(placeholder)) {
                    component.setText("");
                    component.setForeground(Color.BLACK);
                }
            }
            @Override
            public void focusLost(FocusEvent e) {
                if (component.getText().isEmpty()) {
                    component.setText(placeholder);
                    component.setForeground(Color.GRAY);
                }
            }
        });
    }
}

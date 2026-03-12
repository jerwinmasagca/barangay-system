package com.barangay.pages;

import com.barangay.utils.GradientPanel;
import com.barangay.utils.UIHelper;
import com.barangay.services.AnnouncementService;
import com.barangay.services.ReliefService;
import com.barangay.components.DatePicker;
import com.barangay.components.TimePicker;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.image.BufferedImage;
import javax.swing.border.EmptyBorder;
import javax.swing.text.JTextComponent;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.io.File;
import java.io.IOException;

/**
 * Announcements Page
 * Aligned left form with Recent Announcements panel (capsule cards)
 */
public class AnnouncementsPage extends GradientPanel {
    private static final long serialVersionUID = 1L;
    
    private JTextField titleField;
    private JTextArea contentArea;
    private JComboBox<String> typeCombo, inventoryCombo;
    private JPanel ayudaPanel, selectedItemsPanel;
    private java.util.Set<String> selectedItems = new java.util.LinkedHashSet<>();
    private File selectedImage = null;
    private JFileChooser imageChooser;
    
    // Date/Time and Location fields
    private JTextField date1Field, time1Field, date2Field, time2Field;
    private JTextField locationField;
    
    // Backend service
    private AnnouncementService announcementService;
    private com.barangay.services.InventoryService inventoryService;
    
    // For managing announcement cards
    private JPanel cardsContainer;
    private java.util.List<Object[]> announcementsList = new java.util.ArrayList<>(); // [title, date, status, imageUrl, body]
    
    // Pagination variables
    private int currentPage = 1;
    private final int itemsPerPage = 5;
    private JPanel paginationPanel;

    public AnnouncementsPage() {
        // Initialize backend services
        announcementService = AnnouncementService.getInstance();
        inventoryService = com.barangay.services.InventoryService.getInstance();
        
        // ⭐ Pre-initialize file chooser to avoid 10-second delay
        imageChooser = new JFileChooser();
        imageChooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Image files", "jpg", "jpeg", "png", "gif"));
        
        setLayout(new BorderLayout());

        // MAIN WRAPPER
        JPanel mainWrapper = new JPanel();
        mainWrapper.setLayout(new BoxLayout(mainWrapper, BoxLayout.Y_AXIS));
        mainWrapper.setOpaque(false);
        mainWrapper.setBorder(new EmptyBorder(20, 20, 20, 20));

        // PAGE TITLE
        JLabel pageTitle = new JLabel("ANNOUNCEMENTS");
        pageTitle.setFont(new Font("Arial", Font.BOLD, 24));
        pageTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        mainWrapper.add(pageTitle);
        mainWrapper.add(Box.createVerticalStrut(20));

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
            protected void paintTabBackground(Graphics g, int tabPlacement, int tabIndex,
                                             int x, int y, int w, int h, boolean isSelected) {
                // Don't paint any background - keep tabs transparent
            }
            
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
        
        // Create the two tabs
        JPanel newAnnouncementTab = createFormPanel();
        JPanel recentAnnouncementTab = createRecentPanel();
        
        // Add tabs to the tabbed pane
        tabbedPane.addTab("New Announcement", newAnnouncementTab);
        tabbedPane.addTab("Recent Announcement", recentAnnouncementTab);
        
        // Force layout recalculation when switching tabs
        tabbedPane.addChangeListener(e -> {
            tabbedPane.revalidate();
            blueContainer.revalidate();
            mainWrapper.revalidate();
        });
        
        // Add tabbed pane to blue container
        blueContainer.add(tabbedPane, BorderLayout.CENTER);
        blueContainer.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        mainWrapper.add(blueContainer);
        
        JScrollPane scrollPane = new JScrollPane(mainWrapper);
        scrollPane.setBorder(null);
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);

        add(scrollPane, BorderLayout.CENTER);
        
        // Load announcements from database
        loadAnnouncementsFromDatabase();
        
        // ⭐ Real-time refresh every 30 seconds
        new Timer(30000, e -> {
            if (isShowing()) {
                loadAnnouncementsFromDatabase();
            }
        }).start();
    }
    
    
    // ======================================================
    // STAFF VIEW - Original Announcement Interface
    // ======================================================

    // NEW ANNOUNCEMENT FORM
    private JPanel createFormPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(new Color(232, 244, 248)); // Match blue background
        panel.setBorder(new EmptyBorder(30, 30, 20, 30)); // Reduced bottom padding

        JPanel formPanel = new JPanel();
        formPanel.setLayout(new BoxLayout(formPanel, BoxLayout.Y_AXIS));
        formPanel.setBackground(new Color(232, 244, 248));

        int fieldHeight = 40;

        // -------- ROW 1: Title (50%) | Announcement Type (50%) --------
        JPanel row1 = new JPanel(new GridLayout(1, 2, 40, 0));
        row1.setBackground(new Color(232, 244, 248));
        row1.setMaximumSize(new Dimension(Integer.MAX_VALUE, 85));

        // Title
        JPanel titlePanel = new JPanel();
        titlePanel.setLayout(new BoxLayout(titlePanel, BoxLayout.Y_AXIS));
        titlePanel.setBackground(new Color(232, 244, 248));
        JLabel titleLabel = new JLabel("Title*");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 13));
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        titleField = new JTextField();
        titleField.setPreferredSize(new Dimension(0, fieldHeight));
        titleField.setMaximumSize(new Dimension(Integer.MAX_VALUE, fieldHeight));
        titleField.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(200, 200, 200), 1),
            new EmptyBorder(8, 8, 8, 8)
        ));
        setPlaceholder(titleField, "Enter Title");
        titlePanel.add(titleLabel);
        titlePanel.add(Box.createVerticalStrut(5));
        titlePanel.add(titleField);

        // Announcement Type
        JPanel typePanel = new JPanel();
        typePanel.setLayout(new BoxLayout(typePanel, BoxLayout.Y_AXIS));
        typePanel.setBackground(new Color(232, 244, 248));
        JLabel typeLabel = new JLabel("Announcement Type*");
        typeLabel.setFont(new Font("Arial", Font.BOLD, 13));
        typeLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        typeCombo = new JComboBox<>(new String[]{"Select", "Announcement", "Application for Ayuda"});
        typeCombo.setPreferredSize(new Dimension(0, fieldHeight));
        typeCombo.setMaximumSize(new Dimension(Integer.MAX_VALUE, fieldHeight));
        typeCombo.setBackground(Color.WHITE);
        typePanel.add(typeLabel);
        typePanel.add(Box.createVerticalStrut(5));
        typePanel.add(typeCombo);

        row1.add(titlePanel);
        row1.add(typePanel);
        formPanel.add(row1);
        formPanel.add(Box.createVerticalStrut(20));

        // -------- AYUDA PANEL: Item List (Only shown for Application for Ayuda) --------
        ayudaPanel = new JPanel();
        ayudaPanel.setLayout(new BoxLayout(ayudaPanel, BoxLayout.Y_AXIS));
        ayudaPanel.setBackground(new Color(232, 244, 248));
        ayudaPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 85));
        ayudaPanel.setBorder(new javax.swing.border.EmptyBorder(0, 0, 20, 0));
        ayudaPanel.setVisible(false);

        JLabel itemLabel = new JLabel("Select Relief Item* (from Inventory)");
        itemLabel.setFont(new Font("Arial", Font.BOLD, 13));
        itemLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        inventoryCombo = new JComboBox<>(new String[]{"Select an item..."});
        inventoryCombo.setPreferredSize(new Dimension(0, fieldHeight));
        inventoryCombo.setMaximumSize(new Dimension(Integer.MAX_VALUE, fieldHeight));
        inventoryCombo.setBackground(Color.WHITE);
        
        ayudaPanel.add(itemLabel);
        ayudaPanel.add(Box.createVerticalStrut(5));
        ayudaPanel.add(inventoryCombo);
        ayudaPanel.add(Box.createVerticalStrut(10));

        // Panel to show selected items
        selectedItemsPanel = new JPanel();
        selectedItemsPanel.setLayout(new FlowLayout(FlowLayout.LEFT, 5, 5));
        selectedItemsPanel.setBackground(new Color(232, 244, 248));
        selectedItemsPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        ayudaPanel.add(selectedItemsPanel);
        
        formPanel.add(ayudaPanel);

        // Add listener to inventoryCombo to add items
        inventoryCombo.addActionListener(e -> {
            String selected = (String) inventoryCombo.getSelectedItem();
            if (selected != null && !selected.equals("Select an item...") && !selected.equals("Loading items...") && !selected.equals("No items found in inventory")) {
                if (selectedItems.add(selected)) {
                    refreshSelectedItemsUI();
                    ayudaPanel.revalidate();
                    formPanel.revalidate();
                }
                inventoryCombo.setSelectedIndex(0);
            }
        });

        // Add listener to typeCombo
        typeCombo.addActionListener(e -> {
            boolean isAyuda = "Application for Ayuda".equals(typeCombo.getSelectedItem());
            ayudaPanel.setVisible(isAyuda);
            if (isAyuda) {
                loadInventoryItems();
            }
            ayudaPanel.revalidate();
            formPanel.revalidate();
        });

        // -------- ROW 2: Date/Time fields (Left) | Announcement Content (Right) --------
        JPanel row2 = new JPanel(new GridLayout(1, 2, 40, 0));
        row2.setBackground(new Color(232, 244, 248));
        row2.setMaximumSize(new Dimension(Integer.MAX_VALUE, 250));

        // LEFT COLUMN: Date and Time fields
        JPanel leftColumn = new JPanel();
        leftColumn.setLayout(new BoxLayout(leftColumn, BoxLayout.Y_AXIS));
        leftColumn.setBackground(new Color(232, 244, 248));

        // Date 1 and Time 1
        JPanel dateTime1 = new JPanel(new GridLayout(1, 2, 10, 0));
        dateTime1.setBackground(new Color(232, 244, 248));
        dateTime1.setMaximumSize(new Dimension(Integer.MAX_VALUE, 85));

        JPanel date1Panel = new JPanel();
        date1Panel.setLayout(new BoxLayout(date1Panel, BoxLayout.Y_AXIS));
        date1Panel.setBackground(new Color(232, 244, 248));
        JLabel date1Label = new JLabel("Date*");
        date1Label.setFont(new Font("Arial", Font.BOLD, 13));
        date1Field = new JTextField("mm/dd/year");
        date1Field.setPreferredSize(new Dimension(0, fieldHeight));
        date1Field.setForeground(Color.GRAY);
        date1Field.setEditable(false);
        date1Field.setFocusable(false);
        date1Field.setHighlighter(null);
        date1Field.setBackground(new Color(245, 245, 245));
        date1Field.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(200, 200, 200), 1),
            new EmptyBorder(8, 8, 8, 8)
        ));
        date1Field.setCursor(new Cursor(Cursor.HAND_CURSOR));
        date1Field.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent e) {
                Window parent = SwingUtilities.getWindowAncestor(AnnouncementsPage.this);
                DatePicker picker = new DatePicker(parent);
                picker.setVisible(true);
                if (picker.getSelectedDate() != null) {
                    date1Field.setText(picker.getSelectedDate());
                    date1Field.setForeground(Color.BLACK);
                }
            }
        });
        date1Panel.add(date1Label);
        date1Panel.add(Box.createVerticalStrut(5));
        date1Panel.add(date1Field);

        JPanel time1Panel = new JPanel();
        time1Panel.setLayout(new BoxLayout(time1Panel, BoxLayout.Y_AXIS));
        time1Panel.setBackground(new Color(232, 244, 248));
        JLabel time1Label = new JLabel("Time*");
        time1Label.setFont(new Font("Arial", Font.BOLD, 13));
        time1Field = new JTextField("hh:mm AM/PM");
        time1Field.setPreferredSize(new Dimension(0, fieldHeight));
        time1Field.setForeground(Color.GRAY);
        time1Field.setEditable(false);
        time1Field.setFocusable(false);
        time1Field.setHighlighter(null);
        time1Field.setBackground(new Color(245, 245, 245));
        time1Field.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(200, 200, 200), 1),
            new EmptyBorder(8, 8, 8, 8)
        ));
        time1Field.setCursor(new Cursor(Cursor.HAND_CURSOR));
        time1Field.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent e) {
                Window parent = SwingUtilities.getWindowAncestor(AnnouncementsPage.this);
                TimePicker picker = new TimePicker(parent);
                picker.setVisible(true);
                if (picker.getSelectedTime() != null) {
                    time1Field.setText(picker.getSelectedTime());
                    time1Field.setForeground(Color.BLACK);
                }
            }
        });
        time1Panel.add(time1Label);
        time1Panel.add(Box.createVerticalStrut(5));
        time1Panel.add(time1Field);

        dateTime1.add(date1Panel);
        dateTime1.add(time1Panel);
        leftColumn.add(dateTime1);
        leftColumn.add(Box.createVerticalStrut(10));

        // "to" label
        JLabel toLabel = new JLabel("to");
        toLabel.setFont(new Font("Arial", Font.PLAIN, 12));
        toLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        leftColumn.add(toLabel);
        leftColumn.add(Box.createVerticalStrut(10));

        // Date 2 and Time 2
        JPanel dateTime2 = new JPanel(new GridLayout(1, 2, 10, 0));
        dateTime2.setBackground(new Color(232, 244, 248));
        dateTime2.setMaximumSize(new Dimension(Integer.MAX_VALUE, 85));

        JPanel date2Panel = new JPanel();
        date2Panel.setLayout(new BoxLayout(date2Panel, BoxLayout.Y_AXIS));
        date2Panel.setBackground(new Color(232, 244, 248));
        JLabel date2Label = new JLabel("Date*");
        date2Label.setFont(new Font("Arial", Font.BOLD, 13));
        date2Field = new JTextField("mm/dd/year");
        date2Field.setPreferredSize(new Dimension(0, fieldHeight));
        date2Field.setForeground(Color.GRAY);
        date2Field.setEditable(false);
        date2Field.setFocusable(false);
        date2Field.setHighlighter(null);
        date2Field.setBackground(new Color(245, 245, 245));
        date2Field.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(200, 200, 200), 1),
            new EmptyBorder(8, 8, 8, 8)
        ));
        date2Field.setCursor(new Cursor(Cursor.HAND_CURSOR));
        date2Field.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent e) {
                Window parent = SwingUtilities.getWindowAncestor(AnnouncementsPage.this);
                DatePicker picker = new DatePicker(parent);
                picker.setVisible(true);
                if (picker.getSelectedDate() != null) {
                    date2Field.setText(picker.getSelectedDate());
                    date2Field.setForeground(Color.BLACK);
                }
            }
        });
        date2Panel.add(date2Label);
        date2Panel.add(Box.createVerticalStrut(5));
        date2Panel.add(date2Field);

        JPanel time2Panel = new JPanel();
        time2Panel.setLayout(new BoxLayout(time2Panel, BoxLayout.Y_AXIS));
        time2Panel.setBackground(new Color(232, 244, 248));
        JLabel time2Label = new JLabel("Time*");
        time2Label.setFont(new Font("Arial", Font.BOLD, 13));
        time2Field = new JTextField("hh:mm AM/PM");
        time2Field.setPreferredSize(new Dimension(0, fieldHeight));
        time2Field.setForeground(Color.GRAY);
        time2Field.setEditable(false);
        time2Field.setFocusable(false);
        time2Field.setHighlighter(null);
        time2Field.setBackground(new Color(245, 245, 245));
        time2Field.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(200, 200, 200), 1),
            new EmptyBorder(8, 8, 8, 8)
        ));
        time2Field.setCursor(new Cursor(Cursor.HAND_CURSOR));
        time2Field.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent e) {
                Window parent = SwingUtilities.getWindowAncestor(AnnouncementsPage.this);
                TimePicker picker = new TimePicker(parent);
                picker.setVisible(true);
                if (picker.getSelectedTime() != null) {
                    time2Field.setText(picker.getSelectedTime());
                    time2Field.setForeground(Color.BLACK);
                }
            }
        });
        time2Panel.add(time2Label);
        time2Panel.add(Box.createVerticalStrut(5));
        time2Panel.add(time2Field);

        dateTime2.add(date2Panel);
        dateTime2.add(time2Panel);
        leftColumn.add(dateTime2);

        // RIGHT COLUMN: Announcement Content
        JPanel contentPanel = new JPanel();
        contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));
        contentPanel.setBackground(new Color(232, 244, 248));
        
        JLabel contentLabel = new JLabel("Announcement Content)*");
        contentLabel.setFont(new Font("Arial", Font.BOLD, 13));
        contentLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        contentArea = new JTextArea(6, 20);
        contentArea.setLineWrap(true);
        contentArea.setWrapStyleWord(true);
        contentArea.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(200, 200, 200), 1),
            new EmptyBorder(8, 8, 8, 8)
        ));
        setPlaceholder(contentArea, "Write your Announcement here...");
        
        JScrollPane contentScroll = new JScrollPane(contentArea);
        contentScroll.setBorder(null);
        contentScroll.setPreferredSize(new Dimension(0, 200));
        contentScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 200));
        
        contentPanel.add(contentLabel);
        contentPanel.add(Box.createVerticalStrut(5));
        contentPanel.add(contentScroll);

        row2.add(leftColumn);
        row2.add(contentPanel);
        formPanel.add(row2);
        formPanel.add(Box.createVerticalStrut(20));

        // -------- ROW 3: Location (Left) | Add File (Right) --------
        JPanel row3 = new JPanel(new GridLayout(1, 2, 40, 0));
        row3.setBackground(new Color(232, 244, 248));
        row3.setMaximumSize(new Dimension(Integer.MAX_VALUE, 100));

        // Location
        JPanel locationPanel = new JPanel();
        locationPanel.setLayout(new BoxLayout(locationPanel, BoxLayout.Y_AXIS));
        locationPanel.setBackground(new Color(232, 244, 248));
        JLabel locationLabel = new JLabel("Location (Pin on Map)*");
        locationLabel.setFont(new Font("Arial", Font.BOLD, 13));
        locationLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        locationField = new JTextField("Click to pin location on map...");
        locationField.setPreferredSize(new Dimension(0, fieldHeight));
        locationField.setMaximumSize(new Dimension(Integer.MAX_VALUE, fieldHeight));
        locationField.setEditable(false);
        locationField.setFocusable(false);
        locationField.setHighlighter(null);
        locationField.setBackground(new Color(245, 245, 245));
        locationField.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(200, 200, 200), 1),
            new EmptyBorder(8, 8, 8, 8)
        ));
        locationField.setForeground(Color.GRAY);
        locationField.setCursor(new Cursor(Cursor.HAND_CURSOR));
        
        locationField.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent e) {
                Window parent = SwingUtilities.getWindowAncestor(AnnouncementsPage.this);
                com.barangay.components.LocationPickerDialog picker = 
                    new com.barangay.components.LocationPickerDialog((Frame)parent, "Venue Selection Hub", "/announcement-location-picker.html", (lat, lng, address) -> {
                        locationField.setText(address);
                        locationField.setForeground(Color.BLACK);
                    });
                picker.setVisible(true);
            }
        });
        
        locationPanel.add(locationLabel);
        locationPanel.add(Box.createVerticalStrut(5));
        locationPanel.add(locationField);

        // Add File
        JPanel uploadPanel = new JPanel();
        uploadPanel.setLayout(new BoxLayout(uploadPanel, BoxLayout.Y_AXIS));
        uploadPanel.setBackground(new Color(232, 244, 248));
        
        JLabel uploadLabel = new JLabel("Add file");
        uploadLabel.setFont(new Font("Arial", Font.BOLD, 13));
        uploadLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        JPanel uploadArea = new JPanel(new BorderLayout());
        uploadArea.setBackground(new Color(202, 237, 247));
        uploadArea.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(47, 138, 159), 2),
            new EmptyBorder(20, 20, 20, 20)
        ));
        uploadArea.setPreferredSize(new Dimension(0, 70));
        uploadArea.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));
        uploadArea.setCursor(new Cursor(Cursor.HAND_CURSOR));
        
        JLabel uploadButtonLabel = new JLabel("+ Upload Image", SwingConstants.CENTER);
        uploadButtonLabel.setFont(new Font("Arial", Font.BOLD, 13));
        uploadButtonLabel.setForeground(new Color(47, 138, 159));
        uploadArea.add(uploadButtonLabel, BorderLayout.CENTER);
        
        // Success label for selected file
        JLabel selectedFileLabel = new JLabel("No file selected");
        selectedFileLabel.setFont(new Font("Arial", Font.ITALIC, 11));
        selectedFileLabel.setForeground(Color.GRAY);
        selectedFileLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        java.awt.event.MouseAdapter uploadClick = new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent e) {
                Window parent = SwingUtilities.getWindowAncestor(AnnouncementsPage.this);
                if (imageChooser.showOpenDialog(parent) == JFileChooser.APPROVE_OPTION) {
                    selectedImage = imageChooser.getSelectedFile();
                    uploadButtonLabel.setText("✓ " + selectedImage.getName());
                    uploadButtonLabel.setForeground(new Color(40, 167, 69)); // Green
                    selectedFileLabel.setText("Ready: " + selectedImage.getName());
                    selectedFileLabel.setForeground(new Color(40, 167, 69));
                }
            }
        };
        uploadArea.addMouseListener(uploadClick);
        uploadButtonLabel.addMouseListener(uploadClick);
        
        uploadPanel.add(uploadArea);
        uploadPanel.add(Box.createVerticalStrut(3));
        uploadPanel.add(selectedFileLabel);

        row3.add(locationPanel);
        row3.add(uploadPanel);
        formPanel.add(row3);

        // Create the Post button
        JButton submitBtn = new JButton("Post Announcement");
        submitBtn.setPreferredSize(new Dimension(Integer.MAX_VALUE, 45));
        submitBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 45));
        submitBtn.setBackground(new Color(47, 138, 159)); // #2F8A9F
        submitBtn.setForeground(Color.WHITE);
        submitBtn.setFont(new Font("Arial", Font.BOLD, 14));
        submitBtn.setFocusPainted(false);
        submitBtn.setBorderPainted(false);
        submitBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        submitBtn.addActionListener(e -> submitAnnouncement());
        
        // Add button to a container to handle padding/width
        JPanel buttonContainer = new JPanel(new BorderLayout());
        buttonContainer.setBackground(new Color(232, 244, 248));
        buttonContainer.setBorder(new EmptyBorder(80, 0, 20, 0)); // 80px top margin
        buttonContainer.add(submitBtn, BorderLayout.CENTER);
        
        formPanel.add(buttonContainer);

        // Add formPanel directly to a scroll-friendly wrapper
        JPanel scrollWrapper = new JPanel(new BorderLayout());
        scrollWrapper.setBackground(new Color(232, 244, 248));
        scrollWrapper.add(formPanel, BorderLayout.NORTH); // Align to top

        panel.add(scrollWrapper, BorderLayout.NORTH);
        
        return panel;
    }

    // RIGHT SIDE – RECENT ANNOUNCEMENTS (CAPSULE CARDS)
    private JPanel createRecentPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(new Color(232, 244, 248)); // Match blue background
        panel.setBorder(new EmptyBorder(30, 30, 20, 30)); // Reduced bottom padding

        JLabel title = new JLabel("Recent Announcements");
        title.setFont(new Font("Arial", Font.BOLD, 16));
        title.setBorder(new EmptyBorder(0, 0, 10, 0));
        panel.add(title, BorderLayout.NORTH);

        // Create scrollable panel for announcement cards
        cardsContainer = new JPanel();
        cardsContainer.setLayout(new BoxLayout(cardsContainer, BoxLayout.Y_AXIS));
        cardsContainer.setBackground(new Color(232, 244, 248)); // Match blue background
        
        // Announcements will be loaded from database in constructor
        
        // Cards will be populated when database loads
        
        JScrollPane scrollPane = new JScrollPane(cardsContainer);
        scrollPane.setBorder(null);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        
        // Wrap for top alignment
        JPanel scrollWrap = new JPanel(new BorderLayout());
        scrollWrap.setOpaque(false);
        scrollWrap.add(scrollPane, BorderLayout.NORTH);
        
        panel.add(scrollWrap, BorderLayout.NORTH);

        // Pagination Panel
        paginationPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 0));
        paginationPanel.setOpaque(false);
        paginationPanel.setBorder(new EmptyBorder(10, 0, 10, 0));
        panel.add(paginationPanel, BorderLayout.SOUTH);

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

    private int lastAnnCount = -1;
    private void refreshAnnouncementCards() {
        if (cardsContainer == null) return;
        cardsContainer.removeAll();
        
        if (announcementsList.isEmpty()) {
            JLabel emptyLbl = new JLabel("No announcements found.");
            emptyLbl.setFont(new Font("Arial", Font.ITALIC, 14));
            emptyLbl.setForeground(Color.GRAY);
            emptyLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
            cardsContainer.add(Box.createVerticalStrut(50));
            cardsContainer.add(emptyLbl);
        } else {
            // Apply Pagination
            int start = (currentPage - 1) * itemsPerPage;
            int end = Math.min(start + itemsPerPage, announcementsList.size());
            
            // If current page is empty due to deletions, go back
            if (start >= announcementsList.size() && announcementsList.size() > 0) {
                currentPage = (int) Math.ceil((double) announcementsList.size() / itemsPerPage);
                refreshAnnouncementCards();
                return;
            }

            for (int i = start; i < end; i++) {
                Object[] announcement = announcementsList.get(i);
                String title = (String) announcement[0];
                String date = (String) announcement[1];
                String status = (String) announcement[2];
                String imageUrl = (String) announcement[3];
                String body = (String) announcement[4];
                
                JPanel announcementCard = createAnnouncementCard(title, date, status, imageUrl, body);
                cardsContainer.add(announcementCard);
                cardsContainer.add(Box.createVerticalStrut(15));
            }
            cardsContainer.add(Box.createVerticalGlue());
        }
        
        updatePaginationControls();
        cardsContainer.revalidate();
        cardsContainer.repaint();
    }

    private void updatePaginationControls() {
        if (paginationPanel == null) return;
        paginationPanel.removeAll();

        int totalPages = (int) Math.ceil((double) announcementsList.size() / itemsPerPage);
        if (totalPages <= 1) {
            paginationPanel.revalidate();
            paginationPanel.repaint();
            return;
        }

        // Prev Button
        JLabel prev = new JLabel("<");
        prev.setFont(new Font("Arial", Font.BOLD, 16));
        prev.setForeground(new Color(39, 134, 155));
        prev.setCursor(new Cursor(Cursor.HAND_CURSOR));
        prev.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                if (currentPage > 1) {
                    currentPage--;
                    refreshAnnouncementCards();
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
                pg.setBackground(new Color(39, 134, 155));
                pg.setForeground(Color.WHITE);
            } else {
                pg.setForeground(new Color(39, 134, 155));
            }

            pg.addMouseListener(new java.awt.event.MouseAdapter() {
                @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                    currentPage = pgNum;
                    refreshAnnouncementCards();
                }
            });
            paginationPanel.add(pg);
            paginationPanel.add(Box.createHorizontalStrut(5));
        }

        // Next Button
        paginationPanel.add(Box.createHorizontalStrut(5));
        JLabel next = new JLabel(">");
        next.setFont(new Font("Arial", Font.BOLD, 16));
        next.setForeground(new Color(39, 134, 155));
        next.setCursor(new Cursor(Cursor.HAND_CURSOR));
        next.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                if (currentPage < totalPages) {
                    currentPage++;
                    refreshAnnouncementCards();
                }
            }
        });
        paginationPanel.add(next);

        paginationPanel.revalidate();
        paginationPanel.repaint();
    }
    
    private java.util.Map<String, ImageIcon> iconCache = new java.util.HashMap<>();
    private JPanel createAnnouncementCard(String title, String date, String status, String imageUrl, String body) {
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
        
        // Date and Status
        JLabel infoLabel = new JLabel(date + " • " + status);
        infoLabel.setFont(new Font("Arial", Font.PLAIN, 12));
        infoLabel.setForeground(new Color(100, 100, 100));
        infoLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        contentPanel.add(infoLabel);
        
        card.add(contentPanel, BorderLayout.CENTER);
        
        // Add click listener to show modal
        card.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                showAnnouncementDetailsModal(title, date, status, imageUrl, body);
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
    
    // Show Announcement Details Modal
    private void showAnnouncementDetailsModal(String title, String date, String status, String imageUrl, String body) {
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
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 24));
        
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
        
        // Date
        JLabel dateLabel = new JLabel(date);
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
                            // Fallback to Toolkit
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
        imageBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        contentPanel.add(imageBox);
        
        contentPanel.add(Box.createVerticalStrut(25));
        
        // Body Content
        JTextArea bodyText = new JTextArea(body);
        bodyText.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        bodyText.setLineWrap(true);
        bodyText.setWrapStyleWord(true);
        bodyText.setEditable(false);
        bodyText.setOpaque(false);
        bodyText.setForeground(new Color(50, 50, 50));
        
        JScrollPane bodyScroll = new JScrollPane(bodyText);
        bodyScroll.setBorder(null);
        bodyScroll.setOpaque(false);
        bodyScroll.getViewport().setOpaque(false);
        bodyScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 180));
        bodyScroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        contentPanel.add(bodyScroll);
        
        contentPanel.add(Box.createVerticalGlue());
        
        // Status indicator
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        footer.setOpaque(false);
        footer.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel statusLbl = new JLabel("Status: ");
        statusLbl.setFont(new Font("Segoe UI", Font.BOLD, 14));
        JLabel valLbl = new JLabel(status);
        valLbl.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        valLbl.setForeground(status.equalsIgnoreCase("Active") ? new Color(40, 167, 69) : Color.GRAY);
        
        footer.add(statusLbl);
        footer.add(valLbl);
        contentPanel.add(footer);
        
        mainWrapper.add(contentPanel, BorderLayout.CENTER);
        modal.add(mainWrapper);
        modal.setVisible(true);
    }

    private void showPlaceholderIcon(JLabel label) {
        // Simple icon font or text placeholder
        label.setText("🖼️");
        label.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 64));
        label.setForeground(Color.WHITE);
    }
    
    // Upload image
    private void uploadImage() {
        if (imageChooser.showOpenDialog(SwingUtilities.getWindowAncestor(this)) == JFileChooser.APPROVE_OPTION) {
            selectedImage = imageChooser.getSelectedFile();
            // Using SweetAlert for consistent notifications
            com.barangay.utils.SweetAlert.showSuccess((Frame) SwingUtilities.getWindowAncestor(this), "Image Selected", "File: " + selectedImage.getName());
        }
    }
    
    // Submit announcement
    private void submitAnnouncement() {
        String title = titleField.getText();
        String content = contentArea.getText();
        String type = (String) typeCombo.getSelectedItem();
        
        // Validation
        if (title.isEmpty() || title.equals("Enter Title") || 
            content.isEmpty() || content.equals("Write your Announcement here...") ||
            type.equals("Select") ||
            locationField.getText().equals("Click to pin location on map...")) {
            com.barangay.utils.SweetAlert.showWarning((Frame) SwingUtilities.getWindowAncestor(this), "Incomplete Form", "Please fill in all required fields!");
            return;
        }

        // Additional Ayuda Validation
        String selectedReliefItem = null;
        if (type.equalsIgnoreCase("Application for Ayuda")) {
            if (selectedItems.isEmpty()) {
                com.barangay.utils.SweetAlert.showWarning((Frame) SwingUtilities.getWindowAncestor(this), "Items Required", "Please select at least one item from the inventory for this Ayuda application!");
                return;
            }
            selectedReliefItem = String.join(", ", selectedItems);
        }
        
        try {
            // Map announcement type to database format
            type = type.trim(); // Use the existing 'type' variable
            String dbType = "General";
            Long linkedDriveId = null;
            if (type.trim().equalsIgnoreCase("Application for Ayuda")) {
                System.out.println("🚩 'Application for Ayuda' detected. Starting automatic Relief Drive creation...");
                dbType = "Donation Drive";
                
                // ⭐ Also create a corresponding Relief Drive
                try {
                    System.out.println("🚀 Attempting to create Relief Drive: " + title);
                    String startDate = date1Field.getText();
                    String endDate = date2Field.getText();
                    String location = locationField.getText();
                    
                    JsonObject driveResult = ReliefService.getInstance().createReliefDrive(
                        title,
                        content,
                        "Donation Drive",
                        "Active",
                        startDate,
                        endDate,
                        location,
                        selectedReliefItem
                    );
                    
                    if (driveResult != null) {
                        if (driveResult.has("drive_id")) {
                            linkedDriveId = driveResult.get("drive_id").getAsLong();
                        } else if (driveResult.has("id")) {
                            linkedDriveId = driveResult.get("id").getAsLong();
                        }
                        
                        if (linkedDriveId != null) {
                            System.out.println("✅ Linked Relief Drive created in database: " + linkedDriveId);
                        } else {
                            System.err.println("⚠️ Relief Drive was created but no ID was returned.");
                        }
                    }
                } catch (Exception driveError) {
                    System.err.println("❌ Failed to create Relief Drive: " + driveError.getMessage());
                    com.barangay.utils.SweetAlert.showWarning((Frame) SwingUtilities.getWindowAncestor(this), 
                        "Relief Drive Issue", "Note: Announcement will be posted, but Relief Drive creation failed:\n" + driveError.getMessage());
                }
            }
            
            // Save to database
            String imageUrl = null;
            if (selectedImage != null) {
                try {
                    // Upload image to Supabase Storage and get full public URL
                    imageUrl = announcementService.uploadAnnouncementImage(selectedImage);
                    System.out.println("✅ Image stored in 'images' bucket: " + imageUrl);
                } catch (Exception uploadError) {
                    System.err.println("❌ Image upload failed: " + uploadError.getMessage());
                    // Fallback to absolute path so it shows locally
                    imageUrl = selectedImage.getAbsolutePath();
                }
            }
            
            // Optional: Lookup coordinates for the location if it's a known landmark
            String locStr = locationField.getText();
            double[] coords = com.barangay.utils.CoordinateRegistry.getCoordinates(locStr);
            
            // Create announcement in database
            // ⭐ Handle Announcement Creation (with duplicate prevention for linked drives)
            JsonObject announcement = null;
            
            if (linkedDriveId != null) {
                // Check if an announcement was automatically created by a database trigger
                JsonArray existing = announcementService.getAnnouncementsByDriveId(linkedDriveId);
                if (existing.size() > 0) {
                    System.out.println("🔄 Automatic announcement detected. Updating existing record instead of creating duplicate...");
                    long existingId = existing.get(0).getAsJsonObject().get("post_id").getAsLong();
                    
                    JsonObject updateData = new JsonObject();
                    updateData.addProperty("title", title);
                    updateData.addProperty("body", content);
                    if (imageUrl != null) updateData.addProperty("image_url", imageUrl);
                    updateData.addProperty("type", dbType);
                    updateData.addProperty("affected_street", "All Streets");
                    updateData.addProperty("event_date", date1Field.getText() + " to " + date2Field.getText());
                    updateData.addProperty("event_time", time1Field.getText() + " to " + time2Field.getText());
                    updateData.addProperty("location", locStr);
                    updateData.addProperty("latitude", coords[0]);
                    updateData.addProperty("longitude", coords[1]);
                    
                    announcementService.updateAnnouncement(existingId, updateData);
                    announcement = announcementService.getAnnouncementById(existingId);
                }
            }
            
            // If no existing announcement was updated, create it manually
            if (announcement == null) {
                announcement = announcementService.createAnnouncement(
                    title,
                    content,
                    imageUrl,
                    "Barangay Staff", // or get from logged-in user
                    dbType,
                    linkedDriveId, // linked_drive_id (now dynamic)
                    "All Streets", // affected_street (Defaulted as requested)
                    null, // families_affected
                    date1Field.getText() + " to " + date2Field.getText(), // Combined dates
                    time1Field.getText() + " to " + time2Field.getText(), // Combined times
                    locStr,               // Location
                    coords[0],            // Latitude
                    coords[1],             // Longitude
                    null                  // Status (Defaults to Pending)
                );
            }
            
            if (announcement != null) {
                com.barangay.utils.SweetAlert.showSuccess((Frame) SwingUtilities.getWindowAncestor(this), 
                    "Success!", "Announcement posted successfully!");
                
                // Clear form
                titleField.setText("Enter Title");
                titleField.setForeground(Color.GRAY);
                contentArea.setText("Write your Announcement here...");
                contentArea.setForeground(Color.GRAY);
                typeCombo.setSelectedIndex(0);
                selectedImage = null;
                selectedItems.clear();
                refreshSelectedItemsUI();
                
                locationField.setText("Click to pin location on map...");
                locationField.setForeground(Color.GRAY);
                
                // Clear date/time fields
                date1Field.setText("mm/dd/year");
                date1Field.setForeground(Color.GRAY);
                time1Field.setText("hh:mm AM/PM");
                time1Field.setForeground(Color.GRAY);
                date2Field.setText("mm/dd/year");
                date2Field.setForeground(Color.GRAY);
                time2Field.setText("hh:mm AM/PM");
                time2Field.setForeground(Color.GRAY);
                
                // Reload announcements from database
                loadAnnouncementsFromDatabase();
            } else {
                com.barangay.utils.SweetAlert.showError((Frame) SwingUtilities.getWindowAncestor(this), 
                    "Error", "Failed to create announcement. Please try again.");
            }
            
        } catch (IOException e) {
            e.printStackTrace();
            com.barangay.utils.SweetAlert.showError((Frame) SwingUtilities.getWindowAncestor(this), 
                "Database Error", "Error saving announcement: " + e.getMessage());
        }
    }
    
    // Load announcements from database
private void loadAnnouncementsFromDatabase() {
    new Thread(() -> {
        try {
            // Get all announcements from database
            JsonArray announcements = announcementService.getAllAnnouncements();
            
            // Clear existing list
            java.util.List<Object[]> newList = new java.util.ArrayList<>();
            
            // Convert JsonArray to our format
            for (int i = 0; i < announcements.size(); i++) {
                JsonObject announcement = announcements.get(i).getAsJsonObject();
                
                // Get Author to distinguish between Official and Citizen reports
                String author = announcement.has("author") && !announcement.get("author").isJsonNull() ? 
                               announcement.get("author").getAsString().trim() : "Unknown";
                
                // Only show reports from Official sources (Staff/Admin)
                boolean isOfficial = author.equalsIgnoreCase("Barangay Staff") || author.equalsIgnoreCase("Barangay Admin");
                if (!isOfficial) {
                    continue;
                }

                // Skip disaster reports in the Recent Announcements tab
                String type = (announcement.has("type") && !announcement.get("type").isJsonNull()) ? 
                             announcement.get("type").getAsString() : "General";
                if (type.toLowerCase().contains("disaster")) {
                    continue;
                }
                
                String title = (announcement.has("title") && !announcement.get("title").isJsonNull()) ? announcement.get("title").getAsString() : "No Title";
                String body = (announcement.has("body") && !announcement.get("body").isJsonNull()) ? announcement.get("body").getAsString() : "No Content";
                
                String date = (announcement.has("created_at") && !announcement.get("created_at").isJsonNull()) ? 
                              announcement.get("created_at").getAsString().substring(0, 10) : 
                              java.time.LocalDate.now().toString();
                
                String status = (announcement.has("status") && !announcement.get("status").isJsonNull()) ? announcement.get("status").getAsString() : "Pending";
                
                String imageUrl = null;
                if (announcement.has("image_url") && !announcement.get("image_url").isJsonNull()) {
                    imageUrl = announcement.get("image_url").getAsString();
                }
                
                newList.add(new Object[]{title, date, status, imageUrl, body});
            }
            
            // ⭐ Filter for only last 7 days
            java.time.LocalDate sevenDaysAgo = java.time.LocalDate.now().minusDays(7);
            java.util.List<Object[]> filteredList = newList.stream()
                .filter(ann -> {
                    try {
                        String dateStr = (String) ann[1];
                        java.time.LocalDate d = java.time.LocalDate.parse(dateStr);
                        return !d.isBefore(sevenDaysAgo);
                    } catch (Exception e) { return false; }
                })
                .collect(java.util.stream.Collectors.toList());
            
            SwingUtilities.invokeLater(() -> {
                announcementsList.clear();
                announcementsList.addAll(filteredList);
                refreshAnnouncementCards();
            });
            
        } catch (IOException e) {
            e.printStackTrace();
            System.err.println("Error loading announcements: " + e.getMessage());
            // Show error to user on EDT
            SwingUtilities.invokeLater(() -> {
                com.barangay.utils.SweetAlert.showError((Frame) SwingUtilities.getWindowAncestor(this),
                    "Database Error", "Error loading announcements from database.");
            });
        }
    }).start();
}
    

    private void setPlaceholder(JTextComponent field, String placeholder) {
        field.setText(placeholder);
        field.setForeground(Color.GRAY);
        field.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                if (field.getText().equals(placeholder)) {
                    field.setText("");
                    field.setForeground(Color.BLACK);
                }
            }
            @Override
            public void focusLost(FocusEvent e) {
                if (field.getText().isEmpty()) {
                    field.setText(placeholder);
                    field.setForeground(Color.GRAY);
                }
            }
        });
    }

    // Load items from inventory
    private void loadInventoryItems() {
        inventoryCombo.removeAllItems();
        inventoryCombo.addItem("Loading items...");
        
        new Thread(() -> {
            try {
                JsonArray items = inventoryService.getApprovedItems();
                java.util.List<String> itemNames = new java.util.ArrayList<>();
                
                for (int i = 0; i < items.size(); i++) {
                    JsonObject item = items.get(i).getAsJsonObject();
                    if (item.has("item_name") && !item.get("item_name").isJsonNull()) {
                        itemNames.add(item.get("item_name").getAsString());
                    }
                }
                
                // Sort for better UX
                java.util.Collections.sort(itemNames);
                
                SwingUtilities.invokeLater(() -> {
                    inventoryCombo.removeAllItems();
                    inventoryCombo.addItem("Select an item...");
                    if (itemNames.isEmpty()) {
                        inventoryCombo.addItem("No items found in inventory");
                    } else {
                        for (String name : itemNames) {
                            inventoryCombo.addItem(name);
                        }
                    }
                });
            } catch (IOException e) {
                e.printStackTrace();
                SwingUtilities.invokeLater(() -> {
                    inventoryCombo.removeAllItems();
                    inventoryCombo.addItem("Error loading items");
                });
            }
        }).start();
    }

    // Refresh the UI displaying selected items
    private void refreshSelectedItemsUI() {
        selectedItemsPanel.removeAll();
        for (String itemName : selectedItems) {
            JPanel chip = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
            chip.setBackground(new Color(47, 138, 159));
            chip.setBorder(BorderFactory.createEmptyBorder(2, 5, 2, 5));
            
            JLabel label = new JLabel(itemName);
            label.setForeground(Color.WHITE);
            label.setFont(new Font("Arial", Font.BOLD, 12));
            
            JLabel removeBtn = new JLabel("✕");
            removeBtn.setForeground(Color.WHITE);
            removeBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
            removeBtn.addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mouseClicked(java.awt.event.MouseEvent e) {
                    selectedItems.remove(itemName);
                    refreshSelectedItemsUI();
                    ayudaPanel.revalidate();
                    SwingUtilities.getWindowAncestor(AnnouncementsPage.this).revalidate();
                }
            });
            
            chip.add(label);
            chip.add(removeBtn);
            selectedItemsPanel.add(chip);
        }
        selectedItemsPanel.revalidate();
        selectedItemsPanel.repaint();
    }
}

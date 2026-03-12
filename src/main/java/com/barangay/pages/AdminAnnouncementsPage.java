package com.barangay.pages;

import com.barangay.utils.GradientPanel;
import com.barangay.utils.UIHelper;
import com.barangay.services.AnnouncementService;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.HashMap;
import java.util.Map;

/**
 * Admin Announcements Page - Staff Accounts Approval
 * Shows pending announcement requests from staff for admin approval
 */
public class AdminAnnouncementsPage extends GradientPanel {
    private static final long serialVersionUID = 1L;
    
    private static final Color CUSTOM_TEAL = Color.decode("#27869B");
    private static final Color LIGHT_BLUE_BG = new Color(232, 244, 248);
    
    private JTable table;
    private DefaultTableModel tableModel;
    private AnnouncementService announcementService;
    private Map<Long, JsonObject> announcementDataMap = new HashMap<>();
    
    // Pagination variables
    private int currentPage = 1;
    private final int rowsPerPage = 10;
    private java.util.List<Object[]> allAnnouncementsRows = new java.util.ArrayList<>();
    private JPanel paginationPanel;
    
    // Filter components
    private JTextField searchField;
    private JComboBox<String> statusCombo;
    
    public AdminAnnouncementsPage() {
        announcementService = AnnouncementService.getInstance();
        setLayout(new BorderLayout());
        
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.setBorder(new EmptyBorder(25, 25, 25, 25));

        // ⭐ Page Title (Black color, outside blue container)
        JLabel pageTitle = new JLabel("ANNOUNCEMENT APPROVAL");
        pageTitle.setFont(new Font("Arial", Font.BOLD, 24));
        pageTitle.setForeground(Color.BLACK);
        pageTitle.setBorder(new EmptyBorder(0, 0, 20, 0));
        wrapper.add(pageTitle, BorderLayout.NORTH);

        // ⭐ Main Content in Rounded Container
        RoundedPanel container = new RoundedPanel(20);
        container.setLayout(new BorderLayout());
        container.setBackground(LIGHT_BLUE_BG);
        container.add(createStaffAccountsPanel(), BorderLayout.CENTER);
        wrapper.add(container, BorderLayout.CENTER);

        JScrollPane scrollPane = new JScrollPane(wrapper);
        scrollPane.setBorder(null);
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);

        add(scrollPane, BorderLayout.CENTER);
        
        // Initial load
        loadAnnouncements();
        
        // ⭐ Real-time refresh every 20 seconds
        new Timer(20000, e -> {
            if (isShowing()) {
                loadAnnouncements();
            }
        }).start();
    }

    // ======================================================
    // ROUNDED PANEL HELPER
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
    
    private JPanel createStaffAccountsPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setBackground(LIGHT_BLUE_BG);
        panel.setBorder(new EmptyBorder(25, 25, 25, 25));
        
        // --- TOP PORTION: Filters ---
        JPanel topContainer = new JPanel(new BorderLayout(0, 15));
        topContainer.setOpaque(false);
        topContainer.setBorder(new EmptyBorder(0, 0, 10, 0));
        
        // Filter Panel
        JPanel filterPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 10));
        filterPanel.setBackground(Color.WHITE);
        filterPanel.setBorder(BorderFactory.createLineBorder(new Color(220, 230, 235), 1));
        
        // Search
        SearchField searchFieldComp = new SearchField("Search Announcements...");
        searchField = searchFieldComp;
        searchFieldComp.addActionListener(e -> loadAnnouncements());
        filterPanel.add(searchFieldComp);
        
        filterPanel.add(Box.createHorizontalStrut(20));
        JLabel statusLabel = new JLabel("Status:");
        filterPanel.add(statusLabel);
        
        String[] statusOptions = {"All", "Pending", "Approved", "Rejected"};
        statusCombo = new JComboBox<>(statusOptions);
        statusCombo.setPreferredSize(new Dimension(130, 35));
        filterPanel.add(statusCombo);
        
        JButton applyButton = new JButton("Apply Filters");
        applyButton.setPreferredSize(new Dimension(120, 35));
        applyButton.setBackground(CUSTOM_TEAL);
        applyButton.setForeground(Color.WHITE);
        applyButton.setFocusPainted(false);
        applyButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        applyButton.addActionListener(e -> loadAnnouncements());
        filterPanel.add(applyButton);
        
        JButton resetButton = new JButton("Reset");
        resetButton.setPreferredSize(new Dimension(80, 35));
        resetButton.setBackground(Color.WHITE);
        resetButton.setForeground(CUSTOM_TEAL);
        resetButton.setFocusPainted(false);
        resetButton.setBorder(BorderFactory.createLineBorder(CUSTOM_TEAL));
        resetButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        resetButton.addActionListener(e -> {
            if (searchField instanceof SearchField) {
                ((SearchField) searchField).resetPlaceholder();
            } else {
                searchField.setText("Search Announcements...");
                searchField.setForeground(Color.GRAY);
            }
            statusCombo.setSelectedIndex(0); // Set to "All"
            loadAnnouncements();
        });
        filterPanel.add(resetButton);
        
        // Auto-refresh when status changes
        statusCombo.addActionListener(e -> loadAnnouncements());
        
        // Trigger search on Enter
        searchField.addActionListener(e -> loadAnnouncements());
        
        topContainer.add(filterPanel, BorderLayout.CENTER);
        panel.add(topContainer, BorderLayout.NORTH);
        
        // --- CENTER PORTION: Table ---
        String[] columns = {"ID", "Title", "Status", "Date", "Action"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return col == 4; // Only Action column is editable
            }
        };
        
        table = new JTable(tableModel);
        table.removeColumn(table.getColumnModel().getColumn(0)); // Hide ID
        table.setRowHeight(60);
        table.setFont(new Font("Arial", Font.PLAIN, 14));
        table.setShowVerticalLines(false);
        table.setIntercellSpacing(new Dimension(0, 5));
        
        // Table Header Styling
        JTableHeader header = table.getTableHeader();
        header.setBackground(CUSTOM_TEAL);
        header.setForeground(Color.WHITE);
        header.setFont(new Font("Arial", Font.BOLD, 14));
        header.setPreferredSize(new Dimension(header.getWidth(), 45));
        
        // Column Renderers
        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(SwingConstants.CENTER);
        for (int i = 0; i < table.getColumnCount() - 1; i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(centerRenderer);
        }
        
        // Status Column Color
        table.getColumnModel().getColumn(1).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                                                         boolean isSelected, boolean hasFocus,
                                                         int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                setHorizontalAlignment(SwingConstants.CENTER);
                String status = value.toString();
                if (status.equals("Pending")) c.setForeground(new Color(255, 152, 0));
                else if (status.equals("Approved")) c.setForeground(new Color(76, 175, 80));
                else if (status.equals("Rejected")) c.setForeground(new Color(244, 67, 54));
                return c;
            }
        });
        
        table.getColumnModel().getColumn(3).setCellRenderer(new ActionButtonRenderer());
        table.getColumnModel().getColumn(3).setCellEditor(new ActionButtonEditor(new JCheckBox()));
        
        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBorder(BorderFactory.createLineBorder(new Color(230, 235, 240), 1));
        tableScroll.getViewport().setBackground(Color.WHITE);
        
        // Force height based on rows (60px * 10 rows + 45px header = 645px) to show exactly 10 rows
        tableScroll.setPreferredSize(new Dimension(0, 650)); 
        
        panel.add(tableScroll, BorderLayout.CENTER);
        
        // Pagination Panel
        paginationPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 0));
        paginationPanel.setOpaque(false);
        paginationPanel.setBorder(new EmptyBorder(10, 0, 10, 0));
        panel.add(paginationPanel, BorderLayout.SOUTH);
        
        loadAnnouncements();
        
        return panel;
    }

    private void loadAnnouncements() {
        final String filterStatus = statusCombo != null ? statusCombo.getSelectedItem().toString() : "All";
        String tempSearch = "";
        if (searchField != null) {
            String txt = searchField.getText().trim();
            if (!txt.isEmpty() && !txt.equals("Search Announcements...")) {
                tempSearch = txt.toLowerCase();
            }
        }
        final String searchQuery = tempSearch;
        
        new SwingWorker<JsonArray, Void>() {
            @Override
            protected JsonArray doInBackground() throws Exception {
                return announcementService.getAllAnnouncements();
            }

            @Override
            protected void done() {
                try {
                    JsonArray announcements = get();
                    announcementDataMap.clear();
                    allAnnouncementsRows.clear();
                    
                    for (int i = 0; i < announcements.size(); i++) {
                        JsonObject obj = announcements.get(i).getAsJsonObject();
                        long id = obj.get("post_id").getAsLong();
                        String title = obj.has("title") ? obj.get("title").getAsString() : "Untitled";
                        String status = obj.has("status") ? obj.get("status").getAsString() : "Pending";
                        String date = obj.has("created_at") ? obj.get("created_at").getAsString().substring(0, 10) : "N/A";
                        
                        // Apply filters
                        if (!filterStatus.equals("All") && !status.equalsIgnoreCase(filterStatus)) continue;
                        if (!searchQuery.isEmpty() && !title.toLowerCase().contains(searchQuery)) continue;
                        
                        announcementDataMap.put(id, obj);
                        allAnnouncementsRows.add(new Object[]{id, title, status, date, ""});
                    }
                    
                    currentPage = 1;
                    refreshTableDisplay();
                    
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }.execute();
    }
    
    private void refreshTableDisplay() {
        if (tableModel == null) return;
        tableModel.setRowCount(0);
        
        int start = (currentPage - 1) * rowsPerPage;
        int end = Math.min(start + rowsPerPage, allAnnouncementsRows.size());
        
        for (int i = start; i < end; i++) {
            tableModel.addRow(allAnnouncementsRows.get(i));
        }
        
        updatePaginationControls();
    }
    
    private void updatePaginationControls() {
        if (paginationPanel == null) return;
        paginationPanel.removeAll();
        
        int totalPages = (int) Math.ceil((double) allAnnouncementsRows.size() / rowsPerPage);
        if (totalPages <= 0) totalPages = 1;
        
        // Prev Button
        JLabel prev = new JLabel("<");
        prev.setFont(new Font("Arial", Font.BOLD, 18));
        prev.setForeground(CUSTOM_TEAL);
        prev.setCursor(new Cursor(Cursor.HAND_CURSOR));
        prev.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (currentPage > 1) {
                    currentPage--;
                    refreshTableDisplay();
                }
            }
        });
        paginationPanel.add(prev);
        paginationPanel.add(Box.createHorizontalStrut(15));
        
        // Page Numbers
        for (int i = 1; i <= totalPages; i++) {
            final int pgNum = i;
            JLabel pg = new JLabel(String.valueOf(i));
            pg.setFont(new Font("Arial", Font.BOLD, 14));
            pg.setPreferredSize(new Dimension(35, 35));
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
                @Override
                public void mouseClicked(java.awt.event.MouseEvent e) {
                    currentPage = pgNum;
                    refreshTableDisplay();
                }
            });
            paginationPanel.add(pg);
            paginationPanel.add(Box.createHorizontalStrut(8));
        }
        
        // Next Button
        paginationPanel.add(Box.createHorizontalStrut(10));
        JLabel next = new JLabel(">");
        next.setFont(new Font("Arial", Font.BOLD, 18));
        next.setForeground(CUSTOM_TEAL);
        next.setCursor(new Cursor(Cursor.HAND_CURSOR));
        next.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (currentPage < (int) Math.ceil((double) allAnnouncementsRows.size() / rowsPerPage)) {
                    currentPage++;
                    refreshTableDisplay();
                }
            }
        });
        paginationPanel.add(next);
        
        paginationPanel.revalidate();
        paginationPanel.repaint();
    }
    
    // Action Button Renderer
    class ActionButtonRenderer extends JPanel implements TableCellRenderer {
        private JButton approveButton;
        private JButton rejectButton;
        private JButton infoButton;
        
        public ActionButtonRenderer() {
            setLayout(new FlowLayout(FlowLayout.CENTER, 5, 5));
            setOpaque(true);
            
            // Approve button (Green checkmark with icon)
            approveButton = createRoundButton(UIHelper.loadImageIcon(getClass(), "/com/barangay/assets/check.png", 35, 35), new Color(40, 167, 69));
            if (approveButton.getIcon() == null || ((ImageIcon)approveButton.getIcon()).getIconWidth() <= 1) {
                approveButton.setText("✓");
            }
            
            // Reject button (Red X with icon)
            rejectButton = createRoundButton(UIHelper.loadImageIcon(getClass(), "/com/barangay/assets/ex.png", 35, 35), new Color(196, 26, 26));
            if (rejectButton.getIcon() == null || ((ImageIcon)rejectButton.getIcon()).getIconWidth() <= 1) {
                rejectButton.setText("✕");
            }
            
            // Info button (Blue i)
            infoButton = createRoundButton(null, CUSTOM_TEAL);
            infoButton.setText("i");
            
            add(approveButton);
            add(rejectButton);
            add(infoButton);
        }
        
        private JButton createRoundButton(ImageIcon icon, Color bgColor) {
            JButton btn = new JButton(icon) {
                @Override
                protected void paintComponent(Graphics g) {
                    if (icon == null && getText() != null && !getText().isEmpty()) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        if (getModel().isPressed()) g2.setColor(bgColor.darker());
                        else if (getModel().isRollover()) g2.setColor(bgColor.brighter());
                        else g2.setColor(bgColor);
                        g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                        g2.dispose();
                    }
                    super.paintComponent(g);
                }
            };
            btn.setPreferredSize(new Dimension(35, 35));
            btn.setFont(new Font("Arial", Font.BOLD, 16));
            btn.setForeground(Color.WHITE);
            btn.setContentAreaFilled(false);
            btn.setBorderPainted(false);
            btn.setFocusPainted(false);
            btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
            return btn;
        }
        
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                     boolean isSelected, boolean hasFocus,
                                                     int row, int column) {
            setBackground(row % 2 == 0 ? Color.WHITE : new Color(240, 248, 250));
            
            // Hide approve button if already approved
            String status = table.getValueAt(row, 1).toString();
            approveButton.setVisible("Pending".equals(status));
            rejectButton.setVisible("Pending".equals(status));
            
            return this;
        }
    }
    
    // Action Button Editor
    class ActionButtonEditor extends DefaultCellEditor {
        private JPanel panel;
        private JButton approveButton;
        private JButton rejectButton;
        private JButton infoButton;
        
        public ActionButtonEditor(JCheckBox checkBox) {
            super(checkBox);
            
            panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 5));
            panel.setBackground(Color.WHITE);
            
            // Approve button (with icon)
            approveButton = createRoundButton(UIHelper.loadImageIcon(getClass(), "/com/barangay/assets/check.png", 35, 35), new Color(40, 167, 69));
            if (approveButton.getIcon() == null || ((ImageIcon)approveButton.getIcon()).getIconWidth() <= 1) {
                approveButton.setText("✓");
            }
            
            // Reject button (with icon)
            rejectButton = createRoundButton(UIHelper.loadImageIcon(getClass(), "/com/barangay/assets/ex.png", 35, 35), new Color(196, 26, 26));
            if (rejectButton.getIcon() == null || ((ImageIcon)rejectButton.getIcon()).getIconWidth() <= 1) {
                rejectButton.setText("✕");
            }
            
            // Info button
            infoButton = createRoundButton(null, CUSTOM_TEAL);
            infoButton.setText("i");
            
            approveButton.addActionListener(e -> {
                int row = table.getEditingRow();
                long postId = (long) tableModel.getValueAt(row, 0);
                JsonObject data = announcementDataMap.get(postId);
                if (data != null) {
                    showAnnouncementDetailsModal(data, "APPROVE");
                }
                fireEditingStopped();
            });
            
            rejectButton.addActionListener(e -> {
                int row = table.getEditingRow();
                long postId = (long) tableModel.getValueAt(row, 0);
                JsonObject data = announcementDataMap.get(postId);
                if (data != null) {
                    showAnnouncementDetailsModal(data, "REJECT");
                }
                fireEditingStopped();
            });
            
            infoButton.addActionListener(e -> {
                int row = table.getEditingRow();
                long postId = (long) tableModel.getValueAt(row, 0);
                JsonObject data = announcementDataMap.get(postId);
                if (data != null) {
                    showAnnouncementDetailsModal(data, "VIEW");
                }
                fireEditingStopped();
            });
            
            panel.add(approveButton);
            panel.add(rejectButton);
            panel.add(infoButton);
        }

        
        private JButton createRoundButton(ImageIcon icon, Color bgColor) {
            JButton btn = new JButton(icon) {
                @Override
                protected void paintComponent(Graphics g) {
                    if (icon == null && getText() != null && !getText().isEmpty()) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        if (getModel().isPressed()) g2.setColor(bgColor.darker());
                        else if (getModel().isRollover()) g2.setColor(bgColor.brighter());
                        else g2.setColor(bgColor);
                        g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                        g2.dispose();
                    }
                    super.paintComponent(g);
                }
            };
            btn.setPreferredSize(new Dimension(35, 35));
            btn.setFont(new Font("Arial", Font.BOLD, 16));
            btn.setForeground(Color.WHITE);
            btn.setContentAreaFilled(false);
            btn.setBorderPainted(false);
            btn.setFocusPainted(false);
            btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
            return btn;
        }
        
        @Override
        public Component getTableCellEditorComponent(JTable table, Object value,
                                                    boolean isSelected, int row, int column) {
            String status = table.getValueAt(row, 1).toString();
            approveButton.setVisible("Pending".equals(status));
            rejectButton.setVisible("Pending".equals(status));
            return panel;
        }
        
    }

    private void updateStatus(long id, String status) {
        String title = "ID: " + id;
        if (announcementDataMap.containsKey(id) && announcementDataMap.get(id).has("title")) {
            title = announcementDataMap.get(id).get("title").getAsString();
        }
        final String finalTitle = title;
        
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                JsonObject update = new JsonObject();
                update.addProperty("status", status);
                announcementService.updateAnnouncement(id, update);
                
                // Log activity
                com.barangay.services.HistoryService.getInstance().logActivity(status + " announcement: " + finalTitle);
                
                return null;
            }

            @Override
            protected void done() {
                loadAnnouncements();
                com.barangay.utils.SweetAlert.showSuccess((Frame) SwingUtilities.getWindowAncestor(AdminAnnouncementsPage.this), 
                    "Status Updated", "Announcement " + status.toLowerCase() + " successfully!");
            }
        }.execute();
    }

    // Overloaded helper for modal
    private void showAnnouncementDetailsModal(JsonObject data, String mode) {
        long id = data.get("post_id").getAsLong();
        String title = data.has("title") ? data.get("title").getAsString() : "Untitled";
        String date = data.has("created_at") ? data.get("created_at").getAsString().substring(0, 10) : "N/A";
        String status = data.has("status") ? data.get("status").getAsString() : "Pending";
        String imageUrl = data.has("image_url") && !data.get("image_url").isJsonNull() ? data.get("image_url").getAsString() : null;
        String body = data.has("body") ? data.get("body").getAsString() : "No details provided.";
        
        showAnnouncementDetailsModal(id, title, date, status, imageUrl, body, mode);
    }

    // Show Announcement Details Modal (Premium UI)
    private void showAnnouncementDetailsModal(long id, String title, String date, String status, String imageUrl, String body, String mode) {
        Window parentWindow = SwingUtilities.getWindowAncestor(this);
        JDialog modal = new JDialog((Frame) parentWindow, "", true);
        modal.setUndecorated(true);
        modal.setSize(520, mode.equals("VIEW") ? 580 : 640); // Slightly taller for buttons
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
        
        contentPanel.add(Box.createVerticalStrut(20));
        
        // Actions / Status Bar
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.setAlignmentX(Component.LEFT_ALIGNMENT);
        footer.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));
        
        JPanel statusGroup = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        statusGroup.setOpaque(false);
        JLabel statusLbl = new JLabel("Status: ");
        statusLbl.setFont(new Font("Segoe UI", Font.BOLD, 14));
        JLabel valLbl = new JLabel(status);
        valLbl.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        valLbl.setForeground(status.equalsIgnoreCase("Approved") ? new Color(40, 167, 69) : 
                            status.equalsIgnoreCase("Pending") ? new Color(255, 152, 0) : Color.GRAY);
        statusGroup.add(statusLbl);
        statusGroup.add(valLbl);
        footer.add(statusGroup, BorderLayout.WEST);
        
        // Action Buttons in Modal
        if (!mode.equals("VIEW") && status.equalsIgnoreCase("Pending")) {
            JButton actionBtn = new JButton();
            actionBtn.setFont(new Font("Segoe UI", Font.BOLD, 14));
            actionBtn.setForeground(Color.WHITE);
            actionBtn.setFocusPainted(false);
            actionBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
            actionBtn.setPreferredSize(new Dimension(160, 40));
            
            if (mode.equals("APPROVE")) {
                actionBtn.setText("Confirm Approve");
                actionBtn.setBackground(new Color(40, 167, 69));
                actionBtn.addActionListener(e -> {
                    updateStatus(id, "Approved");
                    modal.dispose();
                });
            } else if (mode.equals("REJECT")) {
                actionBtn.setText("Confirm Reject");
                actionBtn.setBackground(new Color(196, 26, 26));
                actionBtn.addActionListener(e -> {
                    updateStatus(id, "Rejected");
                    modal.dispose();
                });
            }
            
            footer.add(actionBtn, BorderLayout.EAST);
        }
        
        contentPanel.add(footer);
        
        mainWrapper.add(contentPanel, BorderLayout.CENTER);
        modal.add(mainWrapper);
        modal.setVisible(true);
    }

    private void showPlaceholderIcon(JLabel label) {
        label.setIcon(new ImageIcon(new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB))); // Clear if no asset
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

package com.barangay.pages;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;

/**
 * History Page (Admin Only)
 * Shows system activity logs and audit trail with a modern tabbed UI.
 */
public class HistoryPage extends JPanel {
    private static final long serialVersionUID = 1L;
    
    // Custom Colors
    private static final Color CUSTOM_TEAL = Color.decode("#2F8A9F");
    private static final Color DARK_TEXT = Color.decode("#3D2B1F");
    private static final Color LIGHT_BLUE_BG = new Color(231, 243, 246);
    private static final Color TABLE_HEADER_COLOR = Color.decode("#2F8A9F");
    private static final Color ALTERNATE_ROW_COLOR = new Color(210, 235, 240);
    
    private final com.barangay.services.HistoryService historyService;
    private DefaultTableModel staffTableModel;
    private DefaultTableModel residentTableModel;
    private JTable staffTable;
    private JTable residentTable;

    public HistoryPage() {
        this.historyService = com.barangay.services.HistoryService.getInstance();
        setLayout(new BorderLayout());
        setBackground(new Color(248, 250, 251)); // Very light off-white background
        
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.setBorder(new EmptyBorder(40, 50, 40, 50));

        // Top Header Panel for Title and Refresh button
        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.setOpaque(false);
        topPanel.setBorder(new EmptyBorder(0, 0, 20, 0));
        
        JLabel pageTitle = new JLabel("HISTORY");
        pageTitle.setFont(new Font("Arial", Font.BOLD, 32));
        pageTitle.setForeground(DARK_TEXT);
        topPanel.add(pageTitle, BorderLayout.WEST);
        
        JButton refreshBtn = new JButton("🔄 Refresh Logs");
        refreshBtn.setFont(new Font("Arial", Font.BOLD, 14));
        refreshBtn.setBackground(CUSTOM_TEAL);
        refreshBtn.setForeground(Color.WHITE);
        refreshBtn.setFocusPainted(false);
        refreshBtn.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(CUSTOM_TEAL.darker()),
            new EmptyBorder(8, 15, 8, 15)
        ));
        refreshBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        refreshBtn.addActionListener(e -> {
            loadStaffHistory();
            loadResidentHistory();
        });
        topPanel.add(refreshBtn, BorderLayout.EAST);
        
        wrapper.add(topPanel, BorderLayout.NORTH);

        // Tabbed Pane Wrapper (for padding/margins)
        JPanel tabWrapper = new JPanel(new BorderLayout());
        tabWrapper.setOpaque(false);

        // Custom JTabbedPane
        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.setFont(new Font("Arial", Font.BOLD, 14));
        tabbedPane.setForeground(CUSTOM_TEAL);
        tabbedPane.setBorder(null);
        tabbedPane.setOpaque(false);

        // Customize Tab UI
        tabbedPane.setUI(new javax.swing.plaf.basic.BasicTabbedPaneUI() {
            @Override
            protected void paintTabBackground(Graphics g, int tabPlacement, int tabIndex,
                    int x, int y, int w, int h, boolean isSelected) {
                Graphics2D g2d = (Graphics2D) g;
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                
                if (isSelected) {
                    g2d.setColor(LIGHT_BLUE_BG);
                } else {
                    g2d.setColor(new Color(210, 225, 235));
                }
                // Background fills are handled by the container now
            }

            @Override
            protected void paintTabBorder(Graphics g, int tabPlacement, int tabIndex,
                    int x, int y, int w, int h, boolean isSelected) {
                if (isSelected) {
                    Graphics2D g2d = (Graphics2D) g;
                    g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2d.setColor(CUSTOM_TEAL);
                    g2d.setStroke(new BasicStroke(3));
                    g2d.drawLine(x, y + h - 2, x + w, y + h - 2);
                }
            }

            @Override
            protected void paintText(Graphics g, int tabPlacement, Font font, FontMetrics metrics,
                    int tabIndex, String title, Rectangle textRect, boolean isSelected) {
                g.setFont(font);
                g.setColor(Color.BLACK); // Set text black for all tabs
                g.drawString(title, textRect.x, textRect.y + metrics.getAscent());
            }

            @Override
            protected void paintContentBorder(Graphics g, int tabPlacement, int selectedIndex) {
                // Remove the border around the content area
            }
        });

        // Add Pages as Tabs
        tabbedPane.addTab("Staff History", createStaffHistoryPanel());
        tabbedPane.addTab("Resident History", createResidentHistoryPanel());

        // Create rounded container for tabbed interface (Same as InventoryPage)
        com.barangay.pages.InventoryPage.RoundedPanel tabbedContainer = new com.barangay.pages.InventoryPage.RoundedPanel(20);
        tabbedContainer.setLayout(new BorderLayout());
        tabbedContainer.setBackground(LIGHT_BLUE_BG);
        tabbedContainer.setBorder(new EmptyBorder(20, 20, 20, 20));
        tabbedContainer.add(tabbedPane, BorderLayout.CENTER);

        wrapper.add(tabbedContainer, BorderLayout.CENTER);

        JScrollPane scrollPane = new JScrollPane(wrapper);
        scrollPane.setBorder(null);
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);

        add(scrollPane, BorderLayout.CENTER);
        
        // Load initial data
        loadStaffHistory();
        loadResidentHistory();
    }

    /**
     * Creates the Staff Activity History panel
     */
    private JPanel createStaffHistoryPanel() {
        JPanel contentPanel = new JPanel(new BorderLayout(0, 20));
        contentPanel.setOpaque(false); // Let the rounded container handle background
        contentPanel.setBorder(new EmptyBorder(20, 0, 0, 0));

        // Header Section (Subtitle + Search)
        JPanel headerPanel = new JPanel(new BorderLayout(0, 15));
        headerPanel.setOpaque(false);
        
        JLabel subTitle = new JLabel("Staff Activity History");
        subTitle.setFont(new Font("Arial", Font.BOLD, 18));
        subTitle.setForeground(DARK_TEXT);
        headerPanel.add(subTitle, BorderLayout.NORTH);

        // Custom Search Bar
        SearchField searchField = new SearchField("Search Items");
        searchField.addActionListener(e -> {
            String query = searchField.getText().trim();
            if (query.equals("Search Items")) query = "";
            searchStaffHistory(query);
        });
        
        JPanel searchBox = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        searchBox.setOpaque(false);
        searchBox.add(searchField);
        headerPanel.add(searchBox, BorderLayout.CENTER);

        contentPanel.add(headerPanel, BorderLayout.NORTH);

        // Table Implementation
        String[] columns = {"Staff Name", "Activity", "Date", "Time"};
        staffTableModel = new DefaultTableModel(null, columns) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false; // No cells editable in History
            }
        };

        staffTable = createStyledTable(staffTableModel);
        JScrollPane scrollPane = new JScrollPane(staffTable);
        scrollPane.setBorder(null);
        scrollPane.getViewport().setBackground(LIGHT_BLUE_BG);
        scrollPane.setBackground(LIGHT_BLUE_BG);
        
        contentPanel.add(scrollPane, BorderLayout.CENTER);

        return wrapInRoundedPanel(contentPanel);
    }

    private void loadStaffHistory() {
        new SwingWorker<com.google.gson.JsonArray, Void>() {
            @Override
            protected com.google.gson.JsonArray doInBackground() throws Exception {
                return historyService.getStaffHistory();
            }

            @Override
            protected void done() {
                try {
                    com.google.gson.JsonArray logs = get();
                    updateTableFromLogs(logs, staffTableModel);
                } catch (Exception e) {
                    e.printStackTrace();
                    staffTableModel.setRowCount(0);
                    staffTableModel.addRow(new Object[]{"Error", "Make sure 'staff_activity' table exists", "-", ""});
                }
            }
        }.execute();
    }

    private void searchStaffHistory(String query) {
        if (query.isEmpty()) {
            loadStaffHistory();
            return;
        }
        new SwingWorker<com.google.gson.JsonArray, Void>() {
            @Override
            protected com.google.gson.JsonArray doInBackground() throws Exception {
                return historyService.getStaffHistorySearch(query);
            }

            @Override
            protected void done() {
                try {
                    com.google.gson.JsonArray logs = get();
                    updateTableFromLogs(logs, staffTableModel);
                } catch (Exception e) {
                    e.printStackTrace();
                    staffTableModel.setRowCount(0);
                    staffTableModel.addRow(new Object[]{"Search Error", "Check console for details", "-", ""});
                }
            }
        }.execute();
    }

    private void updateTableFromLogs(com.google.gson.JsonArray logs, DefaultTableModel model) {
        model.setRowCount(0);
        if (logs.size() == 0) {
            model.addRow(new Object[]{"No records found", "Perform admin actions to see logs here.", "-", ""});
            return;
        }
        for (int i = 0; i < logs.size(); i++) {
            com.google.gson.JsonObject log = logs.get(i).getAsJsonObject();
            String name = log.has("staff_name") ? log.get("staff_name").getAsString() : "System";
            String activity = log.has("activity") ? log.get("activity").getAsString() : "No details";
            
            String logCreatedAt = log.has("created_at") ? log.get("created_at").getAsString() : null;
            String date = "N/A";
            String time = "N/A";
            
            if (logCreatedAt != null && logCreatedAt.length() >= 16) {
                date = logCreatedAt.substring(0, 10);
                // Extract time (HH:mm) from "2026-02-11T13:45:00..."
                if (logCreatedAt.contains("T")) {
                    time = logCreatedAt.substring(logCreatedAt.indexOf("T") + 1, logCreatedAt.indexOf("T") + 6);
                }
            }
            
            model.addRow(new Object[]{name, activity, date, time});
        }
    }

    /**
     * Creates the Resident Activity History panel
     */
    private JPanel createResidentHistoryPanel() {
        JPanel contentPanel = new JPanel(new BorderLayout(0, 20));
        contentPanel.setOpaque(false); // Let the rounded container handle background
        contentPanel.setBorder(new EmptyBorder(20, 0, 0, 0));

        // Header Section
        JPanel headerPanel = new JPanel(new BorderLayout(0, 15));
        headerPanel.setOpaque(false);
        
        JLabel subTitle = new JLabel("Resident Activity History");
        subTitle.setFont(new Font("Arial", Font.BOLD, 18));
        subTitle.setForeground(DARK_TEXT);
        headerPanel.add(subTitle, BorderLayout.NORTH);

        // Search Bar
        SearchField searchField = new SearchField("Search Items");
        JPanel searchBox = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        searchBox.setOpaque(false);
        searchBox.add(searchField);
        headerPanel.add(searchBox, BorderLayout.CENTER);

        contentPanel.add(headerPanel, BorderLayout.NORTH);

        // Table Implementation
        String[] columns = {"Name", "History Details", "Date", "Time"};
        residentTableModel = new DefaultTableModel(null, columns) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };

        residentTable = createStyledTable(residentTableModel);
        JScrollPane scrollPane = new JScrollPane(residentTable);
        scrollPane.setBorder(null);
        scrollPane.getViewport().setBackground(LIGHT_BLUE_BG);
        scrollPane.setBackground(LIGHT_BLUE_BG);
        
        contentPanel.add(scrollPane, BorderLayout.CENTER);

        return wrapInRoundedPanel(contentPanel);
    }

    private void loadResidentHistory() {
        new SwingWorker<com.google.gson.JsonArray, Void>() {
            @Override
            protected com.google.gson.JsonArray doInBackground() throws Exception {
                return com.barangay.services.ReliefService.getInstance().getRecentTransactions();
            }

            @Override
            protected void done() {
                try {
                    com.google.gson.JsonArray transactions = get();
                    residentTableModel.setRowCount(0);
                    if (transactions.size() == 0) {
                        residentTableModel.addRow(new Object[]{"No records found", "-", "-", ""});
                    } else {
                        for (int i = 0; i < transactions.size(); i++) {
                            com.google.gson.JsonObject trans = transactions.get(i).getAsJsonObject();
                            String name = "Unknown";
                            if (trans.has("profiles") && !trans.get("profiles").isJsonNull()) {
                                name = trans.get("profiles").getAsJsonObject().get("full_name").getAsString();
                            }
                            String ref = trans.has("items_received") ? trans.get("items_received").getAsString() : "N/A";
                            
                            String dateClaimed = trans.has("date_claimed") ? trans.get("date_claimed").getAsString() : 
                                               (trans.has("created_at") ? trans.get("created_at").getAsString() : null);
                            
                            String date = "N/A";
                            String time = "N/A";
                            
                            if (dateClaimed != null && dateClaimed.length() >= 10) {
                                date = dateClaimed.substring(0, 10);
                                if (dateClaimed.contains("T") && dateClaimed.length() >= 16) {
                                    time = dateClaimed.substring(dateClaimed.indexOf("T") + 1, dateClaimed.indexOf("T") + 6);
                                }
                            }
                            
                            residentTableModel.addRow(new Object[]{name, ref, date, time});
                        }
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                    residentTableModel.setRowCount(0);
                    residentTableModel.addRow(new Object[]{"Error loading data", "-", "-", ""});
                }
            }
        }.execute();
    }

    /**
     * Wraps a panel in a rounded container
     */
    private JPanel wrapInRoundedPanel(JPanel inner) {
        JPanel rounded = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(LIGHT_BLUE_BG);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 20, 20);
                g2.dispose();
            }
        };
        rounded.setOpaque(false);
        rounded.add(inner, BorderLayout.CENTER);
        return rounded;
    }

    /**
     * Creates a styled JTable consistent with the provided design
     */
    private JTable createStyledTable(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setRowHeight(50);
        table.setFont(new Font("Arial", Font.PLAIN, 13));
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setBackground(Color.WHITE);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        // Header Styling
        JTableHeader header = table.getTableHeader();
        header.setBackground(TABLE_HEADER_COLOR);
        header.setForeground(Color.WHITE);
        header.setFont(new Font("Arial", Font.BOLD, 15));
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 50));
        header.setReorderingAllowed(false);

        // Center Alignment & Alternating Colors
        DefaultTableCellRenderer cellRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                if (!isSelected) {
                    c.setBackground(row % 2 == 0 ? ALTERNATE_ROW_COLOR : Color.WHITE);
                }
                setHorizontalAlignment(JLabel.CENTER);
                setForeground(DARK_TEXT);
                setBorder(new EmptyBorder(0, 10, 0, 10));
                return c;
            }
        };

        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(cellRenderer);
        }

        return table;
    }

    /**
     * Custom Search Field component with an icon
     */
    static class SearchField extends JTextField {
        private final String placeholder;

        public SearchField(String placeholder) {
            this.placeholder = placeholder;
            setPreferredSize(new Dimension(300, 40));
            setFont(new Font("Arial", Font.PLAIN, 14));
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
            g2.setColor(new Color(100, 100, 100));
            g2.setStroke(new BasicStroke(2));
            g2.drawOval(15, 12, 12, 12);
            g2.drawLine(25, 22, 30, 27);

            g2.dispose();
            super.paintComponent(g);
        }
    }

    /**
     * Renderer for the 'i' action button in the table
     */
    static class ActionButtonRenderer extends JPanel implements TableCellRenderer {
        private final JButton infoBtn;

        public ActionButtonRenderer() {
            setLayout(new FlowLayout(FlowLayout.CENTER, 0, 5));
            setOpaque(true);
            
            infoBtn = new JButton() {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(CUSTOM_TEAL);
                    g2.fillOval(0, 0, getWidth(), getHeight());
                    
                    g2.setColor(Color.WHITE);
                    g2.setFont(new Font("Arial", Font.BOLD, 16));
                    FontMetrics fm = g2.getFontMetrics();
                    int x = (getWidth() - fm.stringWidth("i")) / 2;
                    int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                    g2.drawString("i", x, y);
                    g2.dispose();
                }
            };
            infoBtn.setPreferredSize(new Dimension(32, 32));
            infoBtn.setContentAreaFilled(false);
            infoBtn.setBorderPainted(false);
            infoBtn.setFocusPainted(false);
            add(infoBtn);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            if (isSelected) {
                setBackground(table.getSelectionBackground());
            } else {
                setBackground(row % 2 == 0 ? ALTERNATE_ROW_COLOR : Color.WHITE);
            }
            return this;
        }
    }

    /**
     * Editor for the 'i' action button in the table
     */
    static class ActionButtonEditor extends AbstractCellEditor implements TableCellEditor {
        private final JPanel panel;
        private final JButton infoBtn;

        public ActionButtonEditor() {
            panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 5));
            panel.setOpaque(true);

            infoBtn = new JButton() {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(CUSTOM_TEAL.darker());
                    g2.fillOval(0, 0, getWidth(), getHeight());
                    
                    g2.setColor(Color.WHITE);
                    g2.setFont(new Font("Arial", Font.BOLD, 16));
                    FontMetrics fm = g2.getFontMetrics();
                    int x = (getWidth() - fm.stringWidth("i")) / 2;
                    int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                    g2.drawString("i", x, y);
                    g2.dispose();
                }
            };
            infoBtn.setPreferredSize(new Dimension(32, 32));
            infoBtn.setContentAreaFilled(false);
            infoBtn.setBorderPainted(false);
            infoBtn.setFocusPainted(false);
            infoBtn.addActionListener(e -> {
                JOptionPane.showMessageDialog(null, "Viewing detailed history information...");
                fireEditingStopped();
            });
            panel.add(infoBtn);
        }

        @Override
        public Component getTableCellEditorComponent(JTable table, Object value, boolean isSelected, int row, int column) {
            panel.setBackground(row % 2 == 0 ? ALTERNATE_ROW_COLOR : Color.WHITE);
            return panel;
        }

        @Override
        public Object getCellEditorValue() {
            return "";
        }
    }
}

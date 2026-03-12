package com.barangay.pages;

import com.formdev.flatlaf.FlatClientProperties;
import com.barangay.services.SuggestionService;
import com.barangay.services.DonationService;
import com.barangay.services.AnnouncementService;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.data.category.DefaultCategoryDataset;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.Arrays;
import java.util.ArrayList;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.imageio.ImageIO;

import com.barangay.utils.SupabaseClient;
import com.barangay.utils.UIHelper;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * Dashboard Page
 * Layout: 75% left column + 25% right column with white background
 */
public class DashboardPage extends JPanel {
    private static final long serialVersionUID = 1L;

    private JLabel familiesHelpedLabel;
    private JLabel activeUsersLabel;
    private JLabel goodsInStockLabel;
    
    private JLabel familiesHelpedSubLabel;
    private JLabel activeUsersSubLabel;
    private JLabel goodsInStockSubLabel;
    
    // Dataset members for charts
    private DefaultCategoryDataset registrationDataset;
    private DefaultCategoryDataset donationDataset;


    // Reference to the main scroll pane to enable scrolling action
    private JScrollPane mainScrollPane;
    
    // Table model for recent donations
    private DefaultTableModel recentDonationsModel;
    
    // Affected households chart
    private DonutChart affectedHouseholdsChart;
    private JLabel affectedDateLabel;

    // =======================
    // ROUNDED PANEL HELPER
    // =======================
    public static class RoundedPanel extends JPanel {
        private static final long serialVersionUID = 1L;
        private final int radius;
        private Color bottomBorderColor = null;

        public RoundedPanel(int radius) {
            this.radius = radius;
            setOpaque(false);
        }

        public void setBottomBorderColor(Color color) {
            this.bottomBorderColor = color;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // Draw base background
            g2.setColor(getBackground());
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);

            // Clip & drawing inner bottom colored line over the background
            if (bottomBorderColor != null) {
                Shape clip = new java.awt.geom.RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), radius, radius);
                g2.setClip(clip);
                g2.setColor(bottomBorderColor);
                g2.fillRect(0, getHeight() - 5, getWidth(), 5); // 5px thick line
            }

            g2.dispose();
            super.paintComponent(g);
        }
    }

    public DashboardPage() {
        setLayout(new BorderLayout());
        setBackground(Color.WHITE); // ⭐ White background instead of gradient
        
        // ⭐ Store reference to the main scroll pane
        mainScrollPane = new JScrollPane(createMainContent());
        mainScrollPane.setBorder(null);
        mainScrollPane.setOpaque(false);
        mainScrollPane.getViewport().setOpaque(false);
        mainScrollPane.getVerticalScrollBar().setUnitIncrement(16);

        add(mainScrollPane, BorderLayout.CENTER);

        // Load initial data
        loadDashboardStats();
        loadTrendData();

        // Refresh when shown
        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & java.awt.event.HierarchyEvent.SHOWING_CHANGED) != 0 && isShowing()) {
                loadDashboardStats();
                loadTrendData();
            }
        });
    }

    private JPanel createMainContent() {
        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setOpaque(false);
        mainPanel.setBackground(Color.WHITE); // ⭐ White background
        mainPanel.setBorder(new EmptyBorder(20, 20, 20, 20));

        // ⭐ Dashboard Title
        JLabel pageTitle = new JLabel("DASHBOARD");
        pageTitle.setFont(new Font("Arial", Font.BOLD, 24));
        pageTitle.setBorder(new EmptyBorder(0, 0, 20, 0));
        mainPanel.add(pageTitle, BorderLayout.NORTH);

        // ⭐ Main content: 75% left + 25% right columns
        JPanel contentPanel = new JPanel(new BorderLayout(20, 0));
        contentPanel.setOpaque(false);
        contentPanel.setBackground(Color.WHITE);

        // ============================
        // LEFT COLUMN (75%)
        // ============================
        JPanel leftColumn = new JPanel();
        leftColumn.setLayout(new BoxLayout(leftColumn, BoxLayout.Y_AXIS));
        leftColumn.setOpaque(false);
        leftColumn.setBackground(Color.WHITE);

        // 3 Stat Cards (in left column)
        JPanel statsPanel = new JPanel(new GridLayout(1, 3, 20, 0));
        statsPanel.setOpaque(false);
        statsPanel.setBackground(Color.WHITE);
        statsPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 140));
        statsPanel.add(createStatCard("Total Families Helped", familiesHelpedLabel = new JLabel("0"), familiesHelpedSubLabel = new JLabel("No data yet")));
        statsPanel.add(createStatCard("Active Users", activeUsersLabel = new JLabel("0"), activeUsersSubLabel = new JLabel("No data yet")));
        statsPanel.add(createStatCard("Goods in Stock", goodsInStockLabel = new JLabel("0"), goodsInStockSubLabel = new JLabel("No data yet")));
        leftColumn.add(statsPanel);
        leftColumn.add(Box.createVerticalStrut(20));

        // Map Section (in left column) - fills full width
        JPanel mapSection = createMapSection();
        // Only limit max height, let width fill the column
        mapSection.setMaximumSize(new Dimension(Integer.MAX_VALUE, 500));
        leftColumn.add(mapSection);
        leftColumn.add(Box.createVerticalStrut(20));

        // Bottom Row: Recent Donations + Pie Chart (side by side in left column)
        JPanel bottomRow = new JPanel(new GridLayout(1, 2, 20, 0));
        bottomRow.setOpaque(false);
        bottomRow.setBackground(Color.WHITE);
        bottomRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 400));
        bottomRow.add(createTablePanel("Recent Donations"));
        bottomRow.add(createAffectedHouseholdsPanel());
        leftColumn.add(bottomRow);

        // ============================
        // RIGHT COLUMN (30%) - Light blue background container
        // ============================
        JPanel rightColumn = new RoundedPanel(20);
        rightColumn.setLayout(new BoxLayout(rightColumn, BoxLayout.Y_AXIS));
        rightColumn.setBackground(Color.decode("#A6D9E7")); // Requested blue background
        rightColumn.setPreferredSize(new Dimension(400, 0)); 
        rightColumn.setBorder(new EmptyBorder(15, 15, 15, 15)); // Padding inside the column

        // Resident Suggestions Card (white background)
        JPanel residentCard = createResidentSuggestionCard();
        residentCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 280));
        residentCard.setAlignmentX(Component.CENTER_ALIGNMENT);
        rightColumn.add(residentCard);
        rightColumn.add(Box.createVerticalStrut(20));

        // Family Registration Growth Chart (white background)
        registrationDataset = new DefaultCategoryDataset();
        // initDefaultDataset(registrationDataset, "Residents");
        JPanel registrationChart = createChartPanel("Family Registration Growth", createLineChart(registrationDataset, "Residents"), () -> {
            showExtendedChartModal("Family Registration Growth", "Residents", "profiles", "created_at", true);
        });
        registrationChart.setMaximumSize(new Dimension(Integer.MAX_VALUE, 380));
        registrationChart.setAlignmentX(Component.CENTER_ALIGNMENT);
        rightColumn.add(registrationChart);
        rightColumn.add(Box.createVerticalStrut(20));

        // Donation Trends Chart (white background)
        donationDataset = new DefaultCategoryDataset();
        // initDefaultDataset(donationDataset, "Donations");
        JPanel donationTrends = createChartPanel("Donation Trends", createLineChart(donationDataset, "Donations"), () -> {
            showExtendedChartModal("Donation Trends", "Donations", "donations", "created_at", false);
        });
        donationTrends.setMaximumSize(new Dimension(Integer.MAX_VALUE, 380));
        donationTrends.setAlignmentX(Component.CENTER_ALIGNMENT);
        rightColumn.add(donationTrends);

        // Add columns to content panel
        contentPanel.add(leftColumn, BorderLayout.CENTER); // Takes remaining space (75%)
        contentPanel.add(rightColumn, BorderLayout.EAST);  // Fixed width (25%)

        mainPanel.add(contentPanel, BorderLayout.CENTER);

        return mainPanel;
    }
    
    // ⭐ New method to create the map section with simple Java2D rendering
    private JPanel createMapSection() {
        System.out.println("🗺️ Creating map section...");
        
        RoundedPanel panel = new RoundedPanel(20);
        panel.setLayout(new BorderLayout());
        panel.setBackground(Color.WHITE);
        panel.setBorder(new EmptyBorder(0, 0, 0, 0));

        // Title (no border)
        JLabel titleLabel = new JLabel("Sta. Lucia Barangay Map - Live Disaster Monitoring");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 16));
        titleLabel.setBorder(new EmptyBorder(15, 15, 10, 15));
        panel.add(titleLabel, BorderLayout.NORTH);

        // ⭐ Map preview without border
        try {
            System.out.println("🔄 Loading map preview panel...");
            
            // Container without border (just padding)
            JPanel mapContainer = new JPanel(new BorderLayout());
            mapContainer.setBackground(Color.WHITE);
            mapContainer.setBorder(new EmptyBorder(0, 15, 15, 15)); // Just padding, no border
            
            com.barangay.components.MapPreviewPanel mapPreview = 
                new com.barangay.components.MapPreviewPanel();
            
            mapContainer.add(mapPreview, BorderLayout.CENTER);
            panel.add(mapContainer, BorderLayout.CENTER);
            System.out.println("✅ Map preview panel added to dashboard");
            
        } catch (Exception e) {
            System.err.println("❌ Error loading map preview: " + e.getMessage());
            e.printStackTrace();
        }
        
        System.out.println("✅ Map section panel created");
        return panel;
    }
    
    // ⭐ Custom rounded border class
    static class RoundedBorder extends javax.swing.border.AbstractBorder {
        private static final long serialVersionUID = 1L;
        private Color color;
        private int thickness;
        private int radius;
        
        RoundedBorder(Color color, int thickness, int radius) {
            this.color = color;
            this.thickness = thickness;
            this.radius = radius;
        }
        
        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
            Graphics2D g2d = (Graphics2D) g.create();
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2d.setColor(color);
            g2d.setStroke(new BasicStroke(thickness));
            g2d.drawRoundRect(x + thickness/2, y + thickness/2, 
                width - thickness, height - thickness, radius, radius);
            g2d.dispose();
        }
        
        @Override
        public Insets getBorderInsets(Component c) {
            return new Insets(thickness, thickness, thickness, thickness);
        }
    }
    
    // ⭐ Custom shadow border class
    static class ShadowBorder extends javax.swing.border.AbstractBorder {
        private static final long serialVersionUID = 1L;
        private int shadowSize;
        
        ShadowBorder(int shadowSize, Color shadowColor) {
            this.shadowSize = shadowSize;
        }
        
        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
            Graphics2D g2d = (Graphics2D) g.create();
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            
            // Draw shadow on all sides
            for (int i = 0; i < shadowSize; i++) {
                float opacity = 0.06f * (1.0f - (float)i / shadowSize);
                g2d.setColor(new Color(0, 0, 0, (int)(opacity * 255)));
                g2d.drawRoundRect(
                    x + i, 
                    y + i, 
                    width - i * 2 - 1, 
                    height - i * 2 - 1, 
                    20, 20
                );
            }
            g2d.dispose();
        }
        
        @Override
        public Insets getBorderInsets(Component c) {
            return new Insets(shadowSize, shadowSize, shadowSize, shadowSize);
        }
        
        @Override
        public boolean isBorderOpaque() {
            return false;
        }
    }
    
    // ⭐ Updated method for Affected Households panel with real Donut Chart
    private JPanel createAffectedHouseholdsPanel() {
        RoundedPanel panel = new RoundedPanel(20);
        panel.setLayout(new BorderLayout());
        panel.setBackground(Color.WHITE);
        panel.setBorder(new RoundedBorder(Color.decode("#2F8A9F"), 2, 15));

        // Title and Date
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(Color.WHITE);
        headerPanel.setBorder(new EmptyBorder(15, 20, 0, 20));
        
        JLabel titleLabel = new JLabel("Number of Affected Households");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 18));
        
        affectedDateLabel = new JLabel("Date: " + LocalDate.now().format(DateTimeFormatter.ofPattern("MMMM dd, yyyy")));
        affectedDateLabel.setFont(new Font("Arial", Font.PLAIN, 13));
        affectedDateLabel.setForeground(new Color(100, 100, 100));
        
        headerPanel.add(titleLabel, BorderLayout.NORTH);
        headerPanel.add(affectedDateLabel, BorderLayout.SOUTH);
        panel.add(headerPanel, BorderLayout.NORTH);

        // Donut Chart Container
        affectedHouseholdsChart = new DonutChart();
        affectedHouseholdsChart.setCursor(new Cursor(Cursor.HAND_CURSOR));
        affectedHouseholdsChart.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                showExtendedPieChartModal();
            }
        });
        panel.add(affectedHouseholdsChart, BorderLayout.CENTER);
        
        // Make panel clickable to show extended pie chart modal
        panel.setCursor(new Cursor(Cursor.HAND_CURSOR));
        panel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                showExtendedPieChartModal();
            }
        });
        
        // Legend Section
        JPanel legendContainer = new JPanel();
        legendContainer.setLayout(new BoxLayout(legendContainer, BoxLayout.Y_AXIS));
        legendContainer.setBackground(Color.WHITE);
        legendContainer.setOpaque(false);
        legendContainer.setBorder(new EmptyBorder(0, 20, 20, 20));

        JLabel legendTitle = new JLabel("LEGEND:");
        legendTitle.setFont(new Font("Arial", Font.BOLD, 12));
        legendTitle.setForeground(new Color(60, 60, 60));
        legendTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        legendContainer.add(legendTitle);
        legendContainer.add(Box.createVerticalStrut(10));

        JPanel legendItems = new JPanel(new FlowLayout(FlowLayout.LEFT, 40, 0));
        legendItems.setBackground(Color.WHITE);
        legendItems.setOpaque(false);
        legendItems.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        legendItems.add(createLegendItem("fired.png", "Fire", new Color(244, 67, 54)));
        legendItems.add(createLegendItem("floodd.png", "Flood", new Color(33, 150, 243)));
        legendItems.add(createLegendItem("earthquaked.png", "Earthquake", new Color(121, 85, 72)));
        
        legendContainer.add(legendItems);
        panel.add(legendContainer, BorderLayout.SOUTH);
        
        return panel;
    }

    private JPanel createLegendItem(String icon, String label, Color color) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        p.setOpaque(false);
        p.setCursor(new Cursor(Cursor.HAND_CURSOR));
        
        JLabel iconLbl = new JLabel();
        iconLbl.setIcon(UIHelper.loadImageIcon(getClass(), "/com/barangay/assets/" + icon, 26, 26));
        iconLbl.setHorizontalAlignment(SwingConstants.CENTER);
        
        JLabel textLbl = new JLabel(label);
        textLbl.setFont(new Font("Arial", Font.BOLD, 13));
        textLbl.setForeground(new Color(60, 60, 60));
        
        p.add(iconLbl);
        p.add(textLbl);

        // Recursive listener to ensure clicks on icon/text/panel all trigger the switch
        MouseAdapter sharedListener = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                loadAffectedHouseholdsData(label);
            }
            @Override
            public void mouseEntered(MouseEvent e) {
                textLbl.setForeground(Color.BLACK);
            }
            @Override
            public void mouseExited(MouseEvent e) {
                textLbl.setForeground(new Color(60, 60, 60));
            }
        };

        p.addMouseListener(sharedListener);
        iconLbl.addMouseListener(sharedListener);
        textLbl.addMouseListener(sharedListener);

        return p;
    }


    private JPanel createStatCard(String title, JLabel valueLabel, JLabel subtitleLabel) {
        RoundedPanel card = new RoundedPanel(20);
        card.setLayout(new BorderLayout(15, 0)); // 15px gap between icon and content
        card.setBackground(Color.WHITE);
        // Determine specific bottom border color based on the title
        Color bottomColor = new Color(230, 230, 230); // Default fallback color
        if (title.contains("Families")) {
            bottomColor = Color.decode("#F5901A");
        } else if (title.contains("Users")) {
            bottomColor = Color.decode("#2F8A9F");
        } else if (title.contains("Goods") || title.contains("Stock")) {
            bottomColor = Color.decode("#28A745");
        }

        card.setBottomBorderColor(bottomColor);

        // Add shadow border + custom padding (no more MatteBorder, so clip stays rounded)
        card.setBorder(BorderFactory.createCompoundBorder(
            new ShadowBorder(3, new Color(0, 0, 0, 30)),
            new EmptyBorder(20, 20, 20, 20)
        ));
        
        // ⭐ Load icon image based on title
        String dividerIconFileName = "";
        String fallbackEmoji = "";
        
        if (title.contains("Families")) {
            dividerIconFileName = "Total Families Helped.png";
            fallbackEmoji = "👨‍👩‍👧‍👦";
        } else if (title.contains("Users")) {
            dividerIconFileName = "Active Users.png";
            fallbackEmoji = "👥";
        } else if (title.contains("Goods") || title.contains("Stock")) {
            dividerIconFileName = "Goods in Stock.png";
            fallbackEmoji = "📦";
        }
        
        // Icon label (left side)
        JLabel iconLabel = new JLabel();
        ImageIcon iconImg = UIHelper.loadImageIcon(getClass(), "/com/barangay/assets/" + dividerIconFileName, 50, 50);
        
        if (iconImg != null && iconImg.getIconWidth() > 1) {
            iconLabel.setIcon(iconImg);
            System.out.println("✅ Loaded icon: " + dividerIconFileName);
        } else {
            iconLabel.setText(fallbackEmoji);
            iconLabel.setFont(new Font("Arial", Font.PLAIN, 40));
            System.out.println("⚠️ Using emoji fallback for: " + title);
        }
        
        iconLabel.setHorizontalAlignment(SwingConstants.CENTER);
        iconLabel.setVerticalAlignment(SwingConstants.TOP);
        
        // Content panel (right side)
        JPanel contentPanel = new JPanel();
        contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));
        contentPanel.setBackground(Color.WHITE);
        contentPanel.setOpaque(false);

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 14));
        titleLabel.setForeground(Color.BLACK);

        valueLabel.setFont(new Font("Arial", Font.BOLD, 32));
        valueLabel.setForeground(Color.BLACK);

        subtitleLabel.setFont(new Font("Arial", Font.PLAIN, 12));
        subtitleLabel.setForeground(new Color(100, 100, 100)); // Default gray
        
        contentPanel.add(titleLabel);
        contentPanel.add(Box.createVerticalStrut(5));
        contentPanel.add(valueLabel);
        contentPanel.add(Box.createVerticalStrut(5));
        contentPanel.add(subtitleLabel);
        
        card.add(iconLabel, BorderLayout.WEST);
        card.add(contentPanel, BorderLayout.CENTER);

        return card;
    }

    private void loadDashboardStats() {
        new Thread(() -> {
            SupabaseClient client = SupabaseClient.getInstance();
            System.out.println("📊 Refreshing Dashboard Stats...");
            
            // 1. Families Helped: Total Transactions
            int totalFamilies = 0;
            String momText = "No data yet";
            Color momColor = new Color(100, 100, 100);
            
            try {
                JsonArray transactions = client.select("relief_transactions", "date_claimed", null);
                totalFamilies = transactions.size();
                
                int thisMonth = 0;
                int lastMonth = 0;
                LocalDate now = LocalDate.now();
                LocalDate startOfThisMonth = now.withDayOfMonth(1);
                LocalDate startOfLastMonth = startOfThisMonth.minusMonths(1);

                for (JsonElement e : transactions) {
                    JsonObject obj = e.getAsJsonObject();
                    if (!obj.has("date_claimed") || obj.get("date_claimed").isJsonNull()) continue;
                    
                    try {
                        String dateStr = obj.get("date_claimed").getAsString().split("T")[0];
                        LocalDate d = LocalDate.parse(dateStr);
                        if (!d.isBefore(startOfThisMonth)) thisMonth++;
                        else if (!d.isBefore(startOfLastMonth)) lastMonth++;
                    } catch (Exception ex) {}
                }

                if (lastMonth == 0) {
                    momText = totalFamilies > 0 ? "+" + totalFamilies + " total families" : "No data yet";
                    momColor = totalFamilies > 0 ? Color.decode("#28A745") : new Color(100, 100, 100);
                } else {
                    double growth = ((double) (thisMonth - lastMonth) / lastMonth) * 100;
                    momText = String.format("%s%.1f%% from last month", growth >= 0 ? "+" : "", growth);
                    momColor = growth >= 0 ? Color.decode("#28A745") : Color.decode("#C41A1A");
                }
            } catch (Exception e) {
                System.err.println("⚠️ Error loading families helped: " + e.getMessage());
            }

            // 2. Active Users (Last 7 Days)
            int active7d = 0;
            String wowText = "No data yet";
            Color wowColor = new Color(100, 100, 100);
            
            try {
                // Try to find ANY field we can use for login/creation
                JsonArray profileData = client.select("profiles", "created_at", null);
                active7d = profileData.size(); // Default to total users if login tracking fails
                
                int recent = 0;
                int prev = 0;
                LocalDate now = LocalDate.now();
                LocalDate sevenDaysAgo = now.minusDays(7);
                LocalDate fourteenDaysAgo = now.minusDays(14);

                for (JsonElement e : profileData) {
                    JsonObject obj = e.getAsJsonObject();
                    // Try last_sign_in_at first, then created_at
                    String dField = obj.has("last_sign_in_at") && !obj.get("last_sign_in_at").isJsonNull() ? "last_sign_in_at" : "created_at";
                    
                    if (obj.has(dField) && !obj.get(dField).isJsonNull()) {
                        try {
                            String dateStr = obj.get(dField).getAsString().split("T")[0];
                            LocalDate d = LocalDate.parse(dateStr);
                            if (!d.isBefore(sevenDaysAgo)) recent++;
                            else if (!d.isBefore(fourteenDaysAgo)) prev++;
                        } catch (Exception ex) {}
                    }
                }
                
                active7d = recent;
                if (prev == 0) {
                    wowText = recent > 0 ? "+" + recent + " new this week" : "No data yet";
                    wowColor = recent > 0 ? Color.decode("#28A745") : new Color(100, 100, 100);
                } else {
                    double growth = ((double) (recent - prev) / prev) * 100;
                    wowText = String.format("%s%.1f%% this week", growth >= 0 ? "+" : "", growth);
                    wowColor = growth >= 0 ? Color.decode("#28A745") : Color.decode("#C41A1A");
                }
            } catch (Exception e) {
                System.err.println("⚠️ Error loading active users: " + e.getMessage());
            }

            // 3. Goods in Stock
            int totalStock = 0;
            String lowText = "No data yet";
            Color lowColor = new Color(100, 100, 100);
            
            try {
                JsonArray inventory = client.select("inventory", "quantity_on_hand, critical_level", "status=eq.Approved");
                int lowItemsCount = 0;

                for (JsonElement e : inventory) {
                    JsonObject obj = e.getAsJsonObject();
                    int qty = obj.has("quantity_on_hand") && !obj.get("quantity_on_hand").isJsonNull() ? obj.get("quantity_on_hand").getAsInt() : 0;
                    int critical = obj.has("critical_level") && !obj.get("critical_level").isJsonNull() ? obj.get("critical_level").getAsInt() : 10;
                    
                    totalStock += qty;
                    if (qty > 0 && qty < critical) lowItemsCount++;
                    else if (qty == 0) lowItemsCount++;
                }

                if (inventory.size() > 0) {
                    lowText = lowItemsCount + " items low/out";
                    lowColor = lowItemsCount > 0 ? Color.decode("#EEB20B") : Color.decode("#28A745");
                }
            } catch (Exception e) {
                System.err.println("⚠️ Error loading inventory: " + e.getMessage());
            }

            // Final Update UI
            final int fFamilies = totalFamilies;
            final String fMomText = momText;
            final Color fMomColor = momColor;
            
            final int fActive = active7d;
            final String fWowText = wowText;
            final Color fWowColor = wowColor;
            
            final int fStock = totalStock;
            final String fLowText = lowText;
            final Color fLowColor = lowColor;

            SwingUtilities.invokeLater(() -> {
                if (familiesHelpedLabel != null) familiesHelpedLabel.setText(String.format("%,d", fFamilies));
                if (familiesHelpedSubLabel != null) {
                    familiesHelpedSubLabel.setText(fMomText);
                    familiesHelpedSubLabel.setForeground(fMomColor);
                }
                
                if (activeUsersLabel != null) activeUsersLabel.setText(String.format("%,d", fActive));
                if (activeUsersSubLabel != null) {
                    activeUsersSubLabel.setText(fWowText);
                    activeUsersSubLabel.setForeground(fWowColor);
                }
                
                if (goodsInStockLabel != null) goodsInStockLabel.setText(String.format("%,d", fStock));
                if (goodsInStockSubLabel != null) {
                    goodsInStockSubLabel.setText(fLowText);
                    goodsInStockSubLabel.setForeground(fLowColor);
                }
            });

            // Load secondary data
            try { loadRecentDonations(); } catch (Exception e) {}
            try { loadAffectedHouseholdsData(null); } catch (Exception e) {}
            
        }).start();
    }
    
    // ⭐ Dynamic Resident Suggestion card for the dashboard
    private JPanel createResidentSuggestionCard() {
        RoundedPanel card = new RoundedPanel(20);
        card.setLayout(new BorderLayout());
        card.setBackground(Color.WHITE);
        card.putClientProperty(FlatClientProperties.STYLE, "arc: 20;");
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Color.decode("#e0e0e0"), 1, true),
            new EmptyBorder(15, 15, 15, 15)
        ));

        // Title
        JLabel titleLabel = new JLabel("Resident Suggestions");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 16));
        titleLabel.setForeground(Color.BLACK);
        titleLabel.setBorder(new EmptyBorder(0, 0, 10, 0));
        card.add(titleLabel, BorderLayout.NORTH);

        // List of suggestions
        JPanel listPanel = new JPanel();
        listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.Y_AXIS));
        listPanel.setOpaque(false);
        listPanel.setBackground(Color.WHITE);
        card.add(listPanel, BorderLayout.CENTER);

        // FETCH RECENT SUGGESTIONS
        new Thread(() -> {
            try {
                JsonArray recent = SuggestionService.getInstance().getRecentSuggestions(4);
                SwingUtilities.invokeLater(() -> {
                    listPanel.removeAll();
                    if (recent.size() == 0) {
                        JLabel empty = new JLabel("No suggestions yet.");
                        empty.setFont(new Font("Arial", Font.ITALIC, 12));
                        listPanel.add(empty);
                    } else {
                        for (JsonElement el : recent) {
                            JsonObject suggestion = el.getAsJsonObject();
                            String message = suggestion.has("message") ? suggestion.get("message").getAsString() : "";
                            // Truncate message for dashboard list
                            if (message.length() > 30) message = message.substring(0, 27) + "...";
                            
                            JPanel rowPanel = createSuggestionRow(message, suggestion);
                            listPanel.add(rowPanel);
                            listPanel.add(Box.createVerticalStrut(8));
                        }
                    }
                    listPanel.revalidate();
                    listPanel.repaint();
                });
            } catch (Exception e) {
                System.err.println("Error loading recent suggestions: " + e.getMessage());
            }
        }).start();

        // "See more" link at bottom
        JLabel seeMoreLabel = new JLabel("<html><u>See more ></u></html>");
        seeMoreLabel.setFont(new Font("Arial", Font.PLAIN, 12));
        seeMoreLabel.setForeground(new Color(47, 138, 159)); // Teal color
        seeMoreLabel.setCursor(new Cursor(Cursor.HAND_CURSOR));
        seeMoreLabel.setHorizontalAlignment(SwingConstants.CENTER);
        seeMoreLabel.setBorder(new EmptyBorder(10, 0, 0, 0));
        seeMoreLabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                showResidentSuggestionsPage();
            }
        });
        card.add(seeMoreLabel, BorderLayout.SOUTH);

        return card;
    }

    // ⭐ Updated helper method to use real suggestion data
    private JPanel createSuggestionRow(String suggestionText, JsonObject suggestionData) {
        JPanel rowPanel = new JPanel(new BorderLayout(15, 0));
        rowPanel.setOpaque(false);
        rowPanel.setBackground(Color.WHITE);
        rowPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));

        // Resident Icon
        JLabel iconLabel = new JLabel();
        iconLabel.setIcon(UIHelper.loadImageIcon(getClass(), "/com/barangay/assets/residentIcon.png", 46, 46));
        iconLabel.setPreferredSize(new Dimension(46, 46));
        rowPanel.add(iconLabel, BorderLayout.WEST);

        // Suggestion text
        JLabel textLabel = new JLabel(suggestionText);
        textLabel.setFont(new Font("Arial", Font.BOLD, 12)); // ⭐ Bold text
        textLabel.setForeground(Color.BLACK);
        rowPanel.add(textLabel, BorderLayout.CENTER);

        // View button (Custom Rounded Paint)
        JButton viewButton = new JButton("View") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                super.paintComponent(g);
                g2.dispose();
            }
        };
        viewButton.setContentAreaFilled(false);
        viewButton.setBackground(new Color(47, 138, 159)); // Teal
        viewButton.setForeground(Color.WHITE);
        viewButton.setFont(new Font("Arial", Font.BOLD, 11));
        viewButton.setFocusPainted(false);
        viewButton.setBorderPainted(false);
        viewButton.setPreferredSize(new Dimension(60, 24)); // Reduced height
        viewButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        viewButton.addActionListener(e -> {
            String residentName = "Unknown Resident";
            if (suggestionData.has("profiles") && !suggestionData.get("profiles").isJsonNull()) {
                residentName = suggestionData.getAsJsonObject("profiles").get("full_name").getAsString();
            }
            String date = "Unknown Date";
            if (suggestionData.has("created_at") && !suggestionData.get("created_at").isJsonNull()) {
                date = suggestionData.get("created_at").getAsString();
            }
            String fullMessage = suggestionData.has("message") ? suggestionData.get("message").getAsString() : "";
            
            showSuggestionDetailModal(residentName, date, fullMessage);
        });

        // Use a wrapper to prevent the button from stretching vertically in BorderLayout.EAST
        JPanel btnWrapper = new JPanel(new GridBagLayout());
        btnWrapper.setOpaque(false);
        
        btnWrapper.add(viewButton);
        rowPanel.add(btnWrapper, BorderLayout.EAST);

        return rowPanel;
    }

    private void initDefaultDataset(DefaultCategoryDataset dataset, String seriesName) {
        LocalDate now = LocalDate.now();
        DateTimeFormatter monthFormatter = DateTimeFormatter.ofPattern("MMM");
        
        // Demo/Presentation Data
        int[] demoValues;
        if (seriesName.equalsIgnoreCase("Residents")) {
            demoValues = new int[]{45, 62, 85, 120, 145, 182}; // Growing growth
        } else {
            demoValues = new int[]{12, 25, 18, 42, 35, 50}; // Varied trends
        }
        
        for (int i = 5; i >= 0; i--) {
            String month = now.minusMonths(i).format(monthFormatter);
            dataset.addValue(demoValues[5-i], seriesName, month);
        }
    }

    private JPanel createChartPanel(String title, JFreeChart chart, Runnable onClick) {
        RoundedPanel panel = new RoundedPanel(20);
        panel.setLayout(new BorderLayout());
        panel.setBackground(Color.WHITE);
        panel.setBorder(new EmptyBorder(15, 15, 15, 15));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 16));
        panel.add(titleLabel, BorderLayout.NORTH);

        ChartPanel chartPanel = new ChartPanel(chart);
        chartPanel.setPreferredSize(new Dimension(300, 350)); // ⭐ Height increased to 350
        chartPanel.setOpaque(false);
        chartPanel.setBackground(Color.WHITE);
        
        // Disable scaling to keep fonts crisp and fixed size
        chartPanel.setMinimumDrawHeight(0);
        chartPanel.setMinimumDrawWidth(0);
        chartPanel.setMaximumDrawHeight(2000);
        chartPanel.setMaximumDrawWidth(2000);

        if (onClick != null) {
            chartPanel.setCursor(new Cursor(Cursor.HAND_CURSOR));
            chartPanel.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    onClick.run();
                }
            });
        }

        panel.add(chartPanel, BorderLayout.CENTER);
        return panel;
    }

    private JFreeChart createLineChart(DefaultCategoryDataset dataset, String seriesName) {
        JFreeChart chart = ChartFactory.createLineChart(
                null, "Month", "Count", dataset,
                org.jfree.chart.plot.PlotOrientation.VERTICAL,
                false, true, false
        );

        chart.setBackgroundPaint(Color.WHITE);
        // chart.setPadding(new org.jfree.ui.RectangleInsets(10, 10, 10, 10)); // Removed to avoid unresolved type error

        var plot = (org.jfree.chart.plot.CategoryPlot) chart.getPlot();
        plot.setBackgroundPaint(Color.WHITE);
        plot.setOutlineVisible(false);
        
        // Renderer setup
        var renderer = new org.jfree.chart.renderer.category.LineAndShapeRenderer(true, true);
        renderer.setSeriesPaint(0, new Color(47, 138, 159)); // Teal
        renderer.setSeriesStroke(0, new BasicStroke(3.0f));
        renderer.setSeriesShapesVisible(0, true);
        renderer.setSeriesShapesFilled(0, true);
        plot.setRenderer(renderer);

        // Y-Axis (Range)
        var rangeAxis = (org.jfree.chart.axis.NumberAxis) plot.getRangeAxis();
        rangeAxis.setStandardTickUnits(org.jfree.chart.axis.NumberAxis.createIntegerTickUnits());
        rangeAxis.setTickLabelPaint(Color.BLACK);
        rangeAxis.setTickLabelFont(new Font("Arial", Font.BOLD, 12));
        rangeAxis.setAutoRangeIncludesZero(true);
        rangeAxis.setUpperMargin(0.2);
        rangeAxis.setAutoRangeMinimumSize(5.0);

        // X-Axis (Domain)
        var domainAxis = plot.getDomainAxis();
        domainAxis.setTickLabelPaint(Color.BLACK);
        domainAxis.setTickLabelFont(new Font("Arial", Font.BOLD, 11));
        domainAxis.setCategoryLabelPositions(org.jfree.chart.axis.CategoryLabelPositions.UP_45);
        domainAxis.setLowerMargin(0.05);
        domainAxis.setUpperMargin(0.05);

        return chart;
    }



    private JPanel createTablePanel(String title) {
        RoundedPanel panel = new RoundedPanel(20);
        panel.setLayout(new BorderLayout());
        panel.setBackground(Color.WHITE);
        
        // Use rounded teal border
        panel.setBorder(new RoundedBorder(Color.decode("#2F8A9F"), 2, 15));


        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 16));
        titleLabel.setBorder(new EmptyBorder(15, 15, 10, 15));
        panel.add(titleLabel, BorderLayout.NORTH);

        String[] columns = {"Donor Name", "Item", "PCS", "Date", "Status"};
        recentDonationsModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        
        // Initial empty state
        recentDonationsModel.addRow(new Object[]{"Loading...", "", "", "", ""});

        JTable table = new JTable(recentDonationsModel);
        table.setRowHeight(30);
        table.setFont(new Font("Arial", Font.PLAIN, 12));

        styleTable(table);

        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(new EmptyBorder(10, 10, 10, 10));
        
        // Make panel clickable to show extended table modal
        table.setCursor(new Cursor(Cursor.HAND_CURSOR));
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                showExtendedRecentDonationsModal();
            }
        });
        panel.setCursor(new Cursor(Cursor.HAND_CURSOR));
        panel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                showExtendedRecentDonationsModal();
            }
        });

        panel.add(sp, BorderLayout.CENTER);

        return panel;
    }

    private void loadTrendData() {
        new Thread(() -> {
            try {
                com.barangay.utils.SupabaseClient client = com.barangay.utils.SupabaseClient.getInstance();
                
                // 1. Family Registration Growth (profiles created_at) - Cumulative
                JsonArray profiles = client.select("profiles", "created_at", null);
                if (profiles != null) {
                    updateDatasetWithMonthlyCounts(registrationDataset, profiles, "created_at", "Residents", true, 6);
                }
                
                // 2. Donation Trends (donations created_at) - Individual counts per month
                JsonArray donations = client.select("donations", "created_at", null);
                if (donations != null) {
                    updateDatasetWithMonthlyCounts(donationDataset, donations, "created_at", "Donations", false, 6);
                }
                
            } catch (Exception e) {
                System.err.println("⚠️ Error loading trend data: " + e.getMessage());
            }
        }).start();
    }

    private void updateDatasetWithMonthlyCounts(DefaultCategoryDataset dataset, JsonArray data, String dateColumn, String seriesName, boolean cumulative, int numMonths) {
        if (dataset == null) {
            System.err.println("⚠️ Dataset for " + seriesName + " is null!");
            return;
        }

        // Map of "Year-MonthKey" to Count to ensure we track unique months
        Map<String, Integer> aggregationMap = new LinkedHashMap<>();
        
        LocalDate now = LocalDate.now();
        DateTimeFormatter displayFormatter = DateTimeFormatter.ofPattern("MMM");
        DateTimeFormatter internalKey = DateTimeFormatter.ofPattern("yyyy-MM");
        
        // Initialize last X months
        List<String> displayLabels = new ArrayList<>();
        List<String> keys = new ArrayList<>();
        
        LocalDate startOfTargetMonthsBack = now.minusMonths(numMonths - 1).withDayOfMonth(1);

        for (int i = numMonths - 1; i >= 0; i--) {
            LocalDate d = now.minusMonths(i);
            String label = d.format(displayFormatter);
            String key = d.format(internalKey);
            aggregationMap.put(key, 0);
            displayLabels.add(label);
            keys.add(key);
        }

        int countBeforeTargetMonths = 0;
        
        // Aggregate
        if (data != null) {
            for (int i = 0; i < data.size(); i++) {
                JsonObject obj = data.get(i).getAsJsonObject();
                if (obj.has(dateColumn) && !obj.get(dateColumn).isJsonNull()) {
                    try {
                        String dateStr = obj.get(dateColumn).getAsString();
                        LocalDate d = LocalDate.parse(dateStr.substring(0, 10));
                        String key = d.format(internalKey);
                        if (aggregationMap.containsKey(key)) {
                            aggregationMap.put(key, aggregationMap.get(key) + 1);
                        } else if (cumulative && d.isBefore(startOfTargetMonthsBack)) {
                            countBeforeTargetMonths++;
                        }
                    } catch (Exception e) {}
                }
            }
        }
        
        // Update UI
        int finalCountBefore = countBeforeTargetMonths;
        SwingUtilities.invokeLater(() -> {
            dataset.clear();
            System.out.println("📊 Updating " + seriesName + " with " + keys.size() + " months...");
            int cumulativeSum = finalCountBefore;
            for (int i = 0; i < keys.size(); i++) {
                String key = keys.get(i);
                String label = displayLabels.get(i);
                int value = aggregationMap.get(key);
                if (cumulative) {
                    cumulativeSum += value;
                    dataset.addValue(cumulativeSum, seriesName, label);
                    System.out.println("   - " + label + ": " + cumulativeSum);
                } else {
                    dataset.addValue(value, seriesName, label);
                    System.out.println("   - " + label + ": " + value);
                }
            }
            System.out.println("✅ Updated chart dataset: " + seriesName);
        });
    }

    private void showExtendedChartModal(String title, String seriesName, String tableName, String dateColumn, boolean cumulative) {
        Window parentWindow = SwingUtilities.getWindowAncestor(this);
        JDialog modal = new JDialog((Frame) parentWindow, "", true);
        modal.setUndecorated(true);
        modal.setSize(800, 500);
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
        mainWrapper.setBorder(new EmptyBorder(25, 35, 25, 35));
        
        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(0, 0, 20, 0));
        
        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 22));
        
        JButton closeBtn = new JButton();
        closeBtn.setIcon(UIHelper.loadImageIcon(getClass(), "/com/barangay/assets/xx.png", 15, 15));
        closeBtn.setBorderPainted(false);
        closeBtn.setContentAreaFilled(false);
        closeBtn.setFocusPainted(false);
        closeBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        closeBtn.addActionListener(e -> modal.dispose());
        
        header.add(titleLabel, BorderLayout.WEST);
        header.add(closeBtn, BorderLayout.EAST);
        mainWrapper.add(header, BorderLayout.NORTH);
        
        // Chart Area
        DefaultCategoryDataset extendedDataset = new DefaultCategoryDataset();
        JFreeChart extendedChart = createLineChart(extendedDataset, seriesName);
        ChartPanel chartPanel = new ChartPanel(extendedChart);
        chartPanel.setOpaque(false);
        chartPanel.setBackground(Color.WHITE);
        
        mainWrapper.add(chartPanel, BorderLayout.CENTER);
        
        // Fetch extended data
        new Thread(() -> {
            try {
                com.barangay.utils.SupabaseClient client = com.barangay.utils.SupabaseClient.getInstance();
                JsonArray data = client.select(tableName, dateColumn, null);
                if (data != null) {
                    // Show 12 months for extended modal
                    updateDatasetWithMonthlyCounts(extendedDataset, data, dateColumn, seriesName, cumulative, 12);
                }
            } catch (Exception e) {
                System.err.println("⚠️ Error loading extended data for modal: " + e.getMessage());
            }
        }).start();

        modal.add(mainWrapper);
        modal.setVisible(true);
    }

    private void showExtendedRecentDonationsModal() {
        Window parentWindow = SwingUtilities.getWindowAncestor(this);
        JDialog modal = new JDialog((Frame) parentWindow, "", true);
        modal.setUndecorated(true);
        modal.setSize(800, 500);
        modal.setLocationRelativeTo(parentWindow);
        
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
        mainWrapper.setBorder(new EmptyBorder(25, 35, 25, 35));
        
        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(0, 0, 20, 0));
        
        JLabel titleLabel = new JLabel("Recent Donations (Extended)");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 22));
        
        JButton closeBtn = new JButton();
        closeBtn.setIcon(UIHelper.loadImageIcon(getClass(), "/com/barangay/assets/xx.png", 15, 15));
        closeBtn.setBorderPainted(false);
        closeBtn.setContentAreaFilled(false);
        closeBtn.setFocusPainted(false);
        closeBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        closeBtn.addActionListener(e -> modal.dispose());
        
        header.add(titleLabel, BorderLayout.WEST);
        header.add(closeBtn, BorderLayout.EAST);
        mainWrapper.add(header, BorderLayout.NORTH);

        // Extended Table
        String[] columns = {"Donor Name", "Item", "PCS", "Date", "Status"};
        DefaultTableModel extendedModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        extendedModel.addRow(new Object[]{"Loading extended data...", "", "", "", ""});

        JTable extendedTable = new JTable(extendedModel);
        extendedTable.setRowHeight(35);
        extendedTable.setFont(new Font("Arial", Font.PLAIN, 13));
        styleTable(extendedTable);

        JScrollPane sp = new JScrollPane(extendedTable);
        sp.setBorder(new EmptyBorder(10, 10, 10, 10));
        sp.getViewport().setBackground(Color.WHITE);
        mainWrapper.add(sp, BorderLayout.CENTER);

        // Fetch larger dataset
        new Thread(() -> {
            try {
                JsonArray recentItems = DonationService.getInstance().getRecentDonationItems(50); // Fetch up to 50 instead of 5
                SwingUtilities.invokeLater(() -> {
                    extendedModel.setRowCount(0);
                    if (recentItems.size() == 0) {
                        extendedModel.addRow(new Object[]{"No donations found.", "", "", "", ""});
                    } else {
                        for (JsonElement el : recentItems) {
                            JsonObject item = el.getAsJsonObject();
                            JsonObject donation = item.getAsJsonObject("donations");
                            String donorName = "Anonymous";
                            if (donation != null && donation.has("profiles") && !donation.get("profiles").isJsonNull()) {
                                donorName = donation.getAsJsonObject("profiles").get("full_name").getAsString();
                            }
                            String itemName = item.has("item_name") ? item.get("item_name").getAsString() : "Unknown";
                            String qty = item.has("quantity") ? item.get("quantity").getAsString() : "0";
                            String date = "";
                            if (donation != null && donation.has("created_at")) {
                                date = donation.get("created_at").getAsString().split("T")[0];
                            }
                            String status = donation != null && donation.has("status") ? donation.get("status").getAsString() : "Pending";
                            extendedModel.addRow(new Object[]{donorName, itemName, qty, date, status});
                        }
                    }
                });
            } catch (Exception e) {
                SwingUtilities.invokeLater(() -> {
                    extendedModel.setRowCount(0);
                    extendedModel.addRow(new Object[]{"Error loading data.", "", "", "", ""});
                });
            }
        }).start();

        modal.add(mainWrapper);
        modal.setVisible(true);
    }

    private void showExtendedPieChartModal() {
        if (affectedHouseholdsChart == null) return;
        
        Window parentWindow = SwingUtilities.getWindowAncestor(this);
        JDialog modal = new JDialog((Frame) parentWindow, "", true);
        modal.setUndecorated(true);
        modal.setSize(700, 600);
        modal.setLocationRelativeTo(parentWindow);
        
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
        mainWrapper.setBorder(new EmptyBorder(25, 35, 25, 35));
        
        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(0, 0, 20, 0));
        
        JLabel titleLabel = new JLabel("Number of Affected Households");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 22));
        
        JButton closeBtn = new JButton();
        closeBtn.setIcon(UIHelper.loadImageIcon(getClass(), "/com/barangay/assets/xx.png", 15, 15));
        closeBtn.setBorderPainted(false);
        closeBtn.setContentAreaFilled(false);
        closeBtn.setFocusPainted(false);
        closeBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        closeBtn.addActionListener(e -> modal.dispose());
        
        header.add(titleLabel, BorderLayout.WEST);
        header.add(closeBtn, BorderLayout.EAST);
        mainWrapper.add(header, BorderLayout.NORTH);

        // Chart Area - Use a copy of the DonutChart
        DonutChart extendedPieChart = new DonutChart();
        // Set an arbitrary bigger preferred size
        extendedPieChart.setPreferredSize(new Dimension(500, 500));
        extendedPieChart.setData(affectedHouseholdsChart.data, affectedHouseholdsChart.centerIconAsset);
        
        mainWrapper.add(extendedPieChart, BorderLayout.CENTER);

        modal.add(mainWrapper);
        modal.setVisible(true);
    }

    private void loadRecentDonations() {
        if (recentDonationsModel == null) return;
        
        new Thread(() -> {
            try {
                JsonArray recentItems = DonationService.getInstance().getRecentDonationItems(5);
                
                SwingUtilities.invokeLater(() -> {
                    recentDonationsModel.setRowCount(0);
                    
                    if (recentItems.size() == 0) {
                        recentDonationsModel.addRow(new Object[]{"No recent donations", "", "", "", ""});
                    } else {
                        for (JsonElement el : recentItems) {
                            JsonObject item = el.getAsJsonObject();
                            JsonObject donation = item.getAsJsonObject("donations");
                            
                            String donorName = "Anonymous";
                            if (donation != null && donation.has("profiles") && !donation.get("profiles").isJsonNull()) {
                                donorName = donation.getAsJsonObject("profiles").get("full_name").getAsString();
                            }
                            
                            String itemName = item.has("item_name") ? item.get("item_name").getAsString() : "Unknown";
                            String qty = item.has("quantity") ? item.get("quantity").getAsString() : "0";
                            
                            String date = "";
                            if (donation != null && donation.has("created_at")) {
                                date = donation.get("created_at").getAsString().split("T")[0];
                            }
                            
                            String status = donation != null && donation.has("status") ? donation.get("status").getAsString() : "Pending";
                            
                            recentDonationsModel.addRow(new Object[]{donorName, itemName, qty, date, status});
                        }
                    }
                });
            } catch (Exception e) {
                System.err.println("❌ Error loading recent donations: " + e.getMessage());
                SwingUtilities.invokeLater(() -> {
                    recentDonationsModel.setRowCount(0);
                    recentDonationsModel.addRow(new Object[]{"Error loading data", "", "", "", ""});
                });
            }
        }).start();
    }

    private void loadAffectedHouseholdsData(String forcedType) {
        if (affectedHouseholdsChart == null) return;
        
        new Thread(() -> {
            try {
                JsonArray announcements = AnnouncementService.getInstance().getAllAnnouncements();
                
                // Group by street for the disaster
                Map<String, Integer> streetData = new LinkedHashMap<>();
                String disasterType = "Flood"; 
                String latestDateStr = "";

                // 1. Determine disaster type and date
                if (forcedType != null) {
                    disasterType = forcedType;
                    // Find latest date for this specific type
                    for (JsonElement el : announcements) {
                        JsonObject ann = el.getAsJsonObject();
                        String type = ann.has("type") ? ann.get("type").getAsString().toLowerCase() : "";
                        String status = ann.has("status") ? ann.get("status").getAsString() : "Pending";

                        // Check if it matches the forced type (Flood/Fire/Earthquake)
                        boolean match = false;
                        String ft = forcedType.toLowerCase();
                        if (type.contains(ft)) match = true;
                        else if (ft.equals("flood") && type.contains("typhoon")) match = true;

                        if (status.equalsIgnoreCase("Approved") && match) {
                            if (ann.has("created_at")) {
                                latestDateStr = ann.get("created_at").getAsString().split("T")[0];
                                break;
                            }
                        }
                    }
                } else {
                    // Default logic: Find the latest announcement that looks like any disaster
                    for (JsonElement el : announcements) {
                        JsonObject ann = el.getAsJsonObject();
                        String type = ann.has("type") ? ann.get("type").getAsString().toLowerCase() : "";
                        String status = ann.has("status") ? ann.get("status").getAsString() : "Pending";
                        
                        // Only consider Approved/Active reports for the latest date
                        if (status.equalsIgnoreCase("Approved") && 
                           (type.contains("flood") || type.contains("fire") || type.contains("earthquake") || type.contains("typhoon"))) {
                            
                            if (type.contains("fire")) disasterType = "Fire";
                            else if (type.contains("earthquake")) disasterType = "Earthquake";
                            else disasterType = "Flood"; // Includes typhoon
                            
                            if (ann.has("created_at")) {
                                latestDateStr = ann.get("created_at").getAsString().split("T")[0];
                            }
                            break;
                        }
                    }
                }

                for (JsonElement el : announcements) {
                    JsonObject ann = el.getAsJsonObject();
                    String annType = ann.has("type") ? ann.get("type").getAsString().toLowerCase() : "";
                    String status = ann.has("status") ? ann.get("status").getAsString() : "Pending";

                    // Robust matching for Flood/Typhoon, Fire, and Earthquake
                    boolean isCorrectCategory = false;
                    String dt = disasterType.toLowerCase();
                    if (annType.contains(dt)) {
                        isCorrectCategory = true;
                    } else if (dt.contains("flood") && (annType.contains("flood") || annType.contains("typhoon"))) {
                        isCorrectCategory = true;
                    } else if (dt.contains("fire") && annType.contains("fire")) {
                        isCorrectCategory = true;
                    } else if (dt.contains("earthquake") && annType.contains("earthquake")) {
                        isCorrectCategory = true;
                    }

                    // Only count Approved reports and exclude Resolved/Deleted/Rejected
                    if (status.equalsIgnoreCase("Approved") && isCorrectCategory) {
                        String street = ann.has("affected_street") && !ann.get("affected_street").isJsonNull() 
                                        ? ann.get("affected_street").getAsString() : "";
                        
                        int families = 0;
                        if (ann.has("families_affected") && !ann.get("families_affected").isJsonNull()) {
                            JsonElement fElem = ann.get("families_affected");
                            try {
                                if (fElem.isJsonPrimitive()) {
                                    families = fElem.getAsInt();
                                }
                            } catch (Exception ex) {
                                // Fallback for string-stored numbers
                                try { families = Integer.parseInt(fElem.getAsString()); } catch (Exception e2) {}
                            }
                        }
                        
                        if (!street.isEmpty() && families > 0) {
                            streetData.put(street, streetData.getOrDefault(street, 0) + families);
                        }
                    }
                }

                final String finalType = disasterType;
                final String finalDate = latestDateStr;
                
                SwingUtilities.invokeLater(() -> {
                    if (!finalDate.isEmpty()) {
                        try {
                            LocalDate d = LocalDate.parse(finalDate);
                            affectedDateLabel.setText("Date: " + d.format(DateTimeFormatter.ofPattern("MMMM dd, yyyy")));
                        } catch (Exception ex) {
                            affectedDateLabel.setText("Date: " + finalDate);
                        }
                    } else {
                        affectedDateLabel.setText("No recent " + finalType.toLowerCase() + " events recorded.");
                    }
                    
                    String iconAsset = "floodd.png";
                    if (finalType.equals("Fire")) iconAsset = "fired.png";
                    else if (finalType.equals("Earthquake")) iconAsset = "earthquaked.png";
                    
                    affectedHouseholdsChart.setData(streetData, iconAsset);
                });

            } catch (Exception e) {
                System.err.println("❌ Error loading affected households: " + e.getMessage());
            }
        }).start();
    }

    // ============================
    // UNIVERSAL TABLE STYLING
    // ============================
 private void styleTable(JTable table) {
     table.setShowGrid(false);
     table.setIntercellSpacing(new Dimension(0, 0));
     table.setBorder(BorderFactory.createEmptyBorder());

     JTableHeader header = table.getTableHeader();
     header.setBackground(new Color(47, 138, 159)); // ⭐ Teal color #2F8A9F
     header.setForeground(Color.WHITE);
     header.setFont(new Font("Arial", Font.BOLD, 13));
     header.setOpaque(true);
     header.setBorder(BorderFactory.createEmptyBorder());

     DefaultTableCellRenderer renderer = new DefaultTableCellRenderer() {
         Color hoverColor = new Color(240, 240, 240);
         int hoveredRow = -1;

         {
             table.addMouseMotionListener(new MouseAdapter() {
                 @Override
                 public void mouseMoved(MouseEvent e) {
                     hoveredRow = table.rowAtPoint(e.getPoint());
                     table.repaint();
                 }
             });
             table.addMouseListener(new MouseAdapter() {
                 @Override
                 public void mouseExited(MouseEvent e) {
                     hoveredRow = -1;
                     table.repaint();
                 }
             });
         }

         @Override
         public Component getTableCellRendererComponent(JTable tbl, Object value,
                                                        boolean isSelected, boolean hasFocus,
                                                        int row, int col) {

             Component c = super.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, col);
             
             // ⭐ MAKE ALL DATA BOLD
             c.setFont(c.getFont().deriveFont(Font.BOLD));

             // Padding
             setBorder(new EmptyBorder(8, 12, 8, 12));
             
             // Handle Status column colors (col 4 in donation table)
             if (tbl.getColumnName(col).equalsIgnoreCase("Status")) {
                 String status = value != null ? value.toString() : "";
                 if (status.equalsIgnoreCase("Approved")) {
                     c.setForeground(new Color(40, 167, 69)); // Green
                 } else if (status.equalsIgnoreCase("Pending")) {
                     c.setForeground(new Color(238, 178, 11)); // Orange/Yellow
                 } else if (status.equalsIgnoreCase("Rejected")) {
                     c.setForeground(new Color(196, 26, 26)); // Red
                 } else {
                     c.setForeground(new Color(50, 50, 50)); // Strong Black
                 }
             } else {
                 c.setForeground(new Color(50, 50, 50)); // Strong Black
             }

             // ⭐ CENTER ALL TEXT
             setHorizontalAlignment(SwingConstants.CENTER);
             setVerticalAlignment(SwingConstants.CENTER);

             // Hover effect
             c.setBackground(row == hoveredRow ? hoverColor : Color.WHITE);

             return c;
         }
     };

     // Apply renderer to all columns
     for (int i = 0; i < table.getColumnCount(); i++) {
         table.getColumnModel().getColumn(i).setCellRenderer(renderer);
     }
 }
 

    // These two methods are no longer used for the scroll-to-focus feature,
    // but they remain here just to avoid introducing compilation errors
    // if other parts of your code still reference them (which they shouldn't).
    /*
    private void showAffectedAreaDetailsModal(String area, String families, String date) {
        // ... (Modal logic removed for scrolling focus feature)
    }

    private JLabel createDetailLabel(String label, String value) {
        // ... (Helper logic removed for scrolling focus feature)
        return new JLabel();
    }
    */
    
    // ⭐ Show Resident Suggestions Page (replaces standard dashboard layout)
    private void showResidentSuggestionsPage() {
        
        // Main panel
        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBackground(new Color(248, 252, 253)); // Very light blue background
        
        // Header Panel (Standard style)
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(new Color(248, 252, 253));
        headerPanel.setBorder(new EmptyBorder(25, 30, 15, 60)); // Move filter icon inward by increasing right padding
        
        // Left side: Title + Back button
        JPanel leftHeader = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 0));
        leftHeader.setOpaque(false);
        
        // Back Button with image
        JLabel backButton = new JLabel();
        backButton.setPreferredSize(new Dimension(35, 35));
        backButton.setHorizontalAlignment(SwingConstants.CENTER);
        try {
            ImageIcon backIcon = new ImageIcon(getClass().getResource("/com/barangay/assets/backb.png"));
            Image img = backIcon.getImage().getScaledInstance(24, 24, Image.SCALE_SMOOTH);
            backButton.setIcon(new ImageIcon(img));
        } catch (Exception e) {
            backButton.setText("〈");
            backButton.setFont(new Font("Arial", Font.BOLD, 22));
            backButton.setForeground(Color.decode("#2F8A9F"));
        }
        backButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        backButton.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                DashboardPage.this.removeAll();
                DashboardPage.this.add(mainScrollPane, BorderLayout.CENTER);
                DashboardPage.this.revalidate();
                DashboardPage.this.repaint();
            }
        });
        
        JLabel titleLabel = new JLabel("Resident Suggestions");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 22));
        titleLabel.setForeground(Color.BLACK);
        
        leftHeader.add(backButton);
        leftHeader.add(titleLabel);
        
        // Right side: Filter icon with image
        JLabel filterIcon = new JLabel();
        filterIcon.setPreferredSize(new Dimension(35, 35));
        filterIcon.setHorizontalAlignment(SwingConstants.CENTER);
        try {
            ImageIcon fIcon = new ImageIcon(getClass().getResource("/com/barangay/assets/filter.png"));
            Image img = fIcon.getImage().getScaledInstance(24, 24, Image.SCALE_SMOOTH);
            filterIcon.setIcon(new ImageIcon(img));
        } catch (Exception e) {
            filterIcon.setText("⊶");
            filterIcon.setFont(new Font("Arial", Font.BOLD, 22));
            filterIcon.setForeground(Color.decode("#2F8A9F"));
        }
        
        // Add Filter Popup Menu logic
        final boolean[] isNewestFirst = {true};
        final String[] filterDate = {null};
        final JsonArray[] allSuggestions = {new JsonArray()};
        
        filterIcon.setCursor(new Cursor(Cursor.HAND_CURSOR));
        filterIcon.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                JPopupMenu popup = new JPopupMenu();
                JMenuItem newest = new JMenuItem("Newest First");
                JMenuItem oldest = new JMenuItem("Oldest First");
                JMenuItem byDate = new JMenuItem("Filter by Date");
                JMenuItem clearFilter = new JMenuItem("Clear Date Filter");
                
                newest.addActionListener(ev -> {
                    isNewestFirst[0] = true;
                    // Trigger a re-render
                    filterIcon.firePropertyChange("resort", false, true);
                });
                
                oldest.addActionListener(ev -> {
                    isNewestFirst[0] = false;
                    // Trigger a re-render
                    filterIcon.firePropertyChange("resort", false, true);
                });
                
                byDate.addActionListener(ev -> {
                    com.barangay.components.DatePicker picker = new com.barangay.components.DatePicker(SwingUtilities.getWindowAncestor(DashboardPage.this));
                    picker.setVisible(true);
                    String selected = picker.getSelectedDate();
                    if (selected != null) {
                        filterDate[0] = selected; // YYYY-MM-DD format based on DatePicker output
                        filterIcon.firePropertyChange("resort", false, true);
                    }
                });

                clearFilter.addActionListener(ev -> {
                    filterDate[0] = null;
                    filterIcon.firePropertyChange("resort", false, true);
                });
                
                popup.add(newest);
                popup.add(oldest);
                popup.addSeparator();
                popup.add(byDate);
                if (filterDate[0] != null) {
                    popup.add(clearFilter);
                }
                
                popup.show(filterIcon, 0, filterIcon.getHeight());
            }
        });
        
        headerPanel.add(leftHeader, BorderLayout.WEST);
        headerPanel.add(filterIcon, BorderLayout.EAST);
        mainPanel.add(headerPanel, BorderLayout.NORTH);
        
        // Container for cards
        JPanel cardsContainer = new JPanel();
        cardsContainer.setLayout(new BoxLayout(cardsContainer, BoxLayout.Y_AXIS));
        cardsContainer.setBackground(new Color(248, 252, 253));
        cardsContainer.setBorder(new EmptyBorder(0, 30, 30, 30));
        
        // Scroll pane for cards
        JScrollPane scrollPane = new JScrollPane(cardsContainer);
        scrollPane.setBorder(null);
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        
        // Custom scrollbar styling (Optional, but makes it look premium)
        scrollPane.getVerticalScrollBar().setUI(new javax.swing.plaf.basic.BasicScrollBarUI() {
            @Override
            protected void configureScrollBarColors() {
                this.thumbColor = Color.decode("#2F8A9F");
                this.trackColor = new Color(230, 230, 230);
            }
            @Override
            protected JButton createDecreaseButton(int orientation) { return createZeroButton(); }
            @Override
            protected JButton createIncreaseButton(int orientation) { return createZeroButton(); }
            private JButton createZeroButton() {
                JButton b = new JButton();
                b.setPreferredSize(new Dimension(0,0));
                return b;
            }
        });
        
        mainPanel.add(scrollPane, BorderLayout.CENTER);
        
        // LOADING STATE
        JLabel loadingLabel = new JLabel("Loading suggestions...", SwingConstants.CENTER);
        loadingLabel.setFont(new Font("Arial", Font.ITALIC, 14));
        loadingLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        cardsContainer.add(Box.createVerticalGlue());
        cardsContainer.add(loadingLabel);
        cardsContainer.add(Box.createVerticalGlue());
        
        // UI Renderer for suggestions
        Runnable renderUi = () -> {
            cardsContainer.removeAll();
            
            if (allSuggestions[0].size() == 0) {
                JLabel emptyLabel = new JLabel("No suggestions found.", SwingConstants.CENTER);
                emptyLabel.setFont(new Font("Arial", Font.PLAIN, 14));
                emptyLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
                cardsContainer.add(Box.createVerticalGlue());
                cardsContainer.add(emptyLabel);
                cardsContainer.add(Box.createVerticalGlue());
            } else {
                List<JsonElement> list = new ArrayList<>();
                for (JsonElement el : allSuggestions[0]) {
                    // Filter logic by date
                    if (filterDate[0] != null) {
                        JsonObject suggestion = el.getAsJsonObject();
                        if (suggestion.has("created_at") && !suggestion.get("created_at").isJsonNull()) {
                            String createdAt = suggestion.get("created_at").getAsString();
                            // createdAt format is often ISO like "2026-03-12T10:00:00"
                            if (!createdAt.startsWith(filterDate[0])) {
                                continue;
                            }
                        } else {
                            // If we filter by date, skip entries without a date
                            continue;
                        }
                    }
                    list.add(el);
                }
                
                // Sort Logic
                if (!isNewestFirst[0]) {
                    java.util.Collections.reverse(list);
                }
                
                if (list.isEmpty()) {
                    JLabel emptyLabel = new JLabel("No suggestions found for selected filter.", SwingConstants.CENTER);
                    emptyLabel.setFont(new Font("Arial", Font.PLAIN, 14));
                    emptyLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
                    cardsContainer.add(Box.createVerticalGlue());
                    cardsContainer.add(emptyLabel);
                    cardsContainer.add(Box.createVerticalGlue());
                } else {
                    for (JsonElement element : list) {
                        JsonObject suggestion = element.getAsJsonObject();
                        cardsContainer.add(createModernSuggestionCard(suggestion));
                        cardsContainer.add(Box.createVerticalStrut(20));
                    }
                }
            }
            
            cardsContainer.revalidate();
            cardsContainer.repaint();
        };

        // Bind filter event to re-render
        filterIcon.addPropertyChangeListener("resort", evt -> {
            SwingUtilities.invokeLater(renderUi);
        });
        
        // FETCH DATA IN BACKGROUND
        new Thread(() -> {
            try {
                JsonArray suggestions = SuggestionService.getInstance().getAllSuggestions();
                allSuggestions[0] = suggestions;
                SwingUtilities.invokeLater(renderUi);
            } catch (Exception e) {
                e.printStackTrace();
                SwingUtilities.invokeLater(() -> {
                    loadingLabel.setText("Error loading suggestions: " + e.getMessage());
                });
            }
        }).start();
        
        DashboardPage.this.removeAll();
        DashboardPage.this.add(mainPanel, BorderLayout.CENTER);
        DashboardPage.this.revalidate();
        DashboardPage.this.repaint();
    }
    // ⭐ Create Modern Suggestion Card (Matching the requested UI)
    private JPanel createModernSuggestionCard(JsonObject suggestion) {
        String residentName = "Unknown Resident";
        if (suggestion.has("profiles") && !suggestion.get("profiles").isJsonNull()) {
            JsonObject profile = suggestion.getAsJsonObject("profiles");
            residentName = profile.has("full_name") ? profile.get("full_name").getAsString() : "Unknown Resident";
        }
        
        String dateText = "N/A";
        if (suggestion.has("created_at") && !suggestion.get("created_at").isJsonNull()) {
            String rawDate = suggestion.get("created_at").getAsString();
            // Format: 2024-01-15T10:30:00 -> Month Day, Year
            try {
                java.time.OffsetDateTime dateTime = java.time.OffsetDateTime.parse(rawDate);
                dateText = dateTime.format(java.time.format.DateTimeFormatter.ofPattern("MMMM d, yyyy"));
            } catch (Exception e) {
                dateText = rawDate;
            }
        }
        
        String message = suggestion.has("message") ? suggestion.get("message").getAsString() : "";
        
        // Card Panel (Rounded with light blue background)
        ReleasingPage.RoundedPanel card = new ReleasingPage.RoundedPanel(15, new Color(231, 243, 246));
        card.setLayout(new BorderLayout(0, 15));
        card.setBorder(new EmptyBorder(25, 25, 25, 25));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 250)); // Adjusted to fit content
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        // Header Section (Avatar + Name + Date)
        JPanel headerPanel = new JPanel(new BorderLayout(15, 0));
        headerPanel.setOpaque(false);
        
        // Avatar (Resident Icon)
        JLabel avatarLabel = new JLabel();
        avatarLabel.setIcon(UIHelper.loadImageIcon(getClass(), "/com/barangay/assets/residentIcon.png", 50, 50));
        avatarLabel.setPreferredSize(new Dimension(50, 50));
        headerPanel.add(avatarLabel, BorderLayout.WEST);
        
        // Name and Date
        JPanel nameDatePanel = new JPanel();
        nameDatePanel.setLayout(new BoxLayout(nameDatePanel, BoxLayout.Y_AXIS));
        nameDatePanel.setOpaque(false); // ⭐ Matches the card background
        
        JLabel nameLabel = new JLabel(residentName);
        nameLabel.setFont(new Font("Arial", Font.BOLD, 16));
        nameLabel.setForeground(Color.BLACK);
        nameLabel.setAlignmentX(Component.LEFT_ALIGNMENT); // ⭐ Left Align
        
        JLabel dateLabel = new JLabel(dateText);
        dateLabel.setFont(new Font("Arial", Font.BOLD, 12));
        dateLabel.setForeground(new Color(130, 130, 130));
        dateLabel.setAlignmentX(Component.LEFT_ALIGNMENT); // ⭐ Left Align
        
        nameDatePanel.add(nameLabel);
        nameDatePanel.add(Box.createVerticalStrut(2));
        nameDatePanel.add(dateLabel);
        
        headerPanel.add(nameDatePanel, BorderLayout.CENTER);
        card.add(headerPanel, BorderLayout.NORTH);
        
        // Message Area
        JTextArea messageArea = new JTextArea(message);
        messageArea.setFont(new Font("Arial", Font.BOLD, 14)); // ⭐ Bold message
        messageArea.setForeground(new Color(60, 60, 60));
        messageArea.setLineWrap(true);
        messageArea.setWrapStyleWord(true);
        messageArea.setEditable(false);
        messageArea.setOpaque(false);
        messageArea.setBackground(new Color(0,0,0,0));
        
        card.add(messageArea, BorderLayout.CENTER);
        
        return card;
    }

    // ⭐ Show detailed suggestion modal
    private void showSuggestionDetailModal(String residentName, String date, String suggestion) {
        Window parentWindow = SwingUtilities.getWindowAncestor(this);
        JDialog detailModal = new JDialog(parentWindow, "Suggestion Details", Dialog.ModalityType.APPLICATION_MODAL);
        detailModal.setUndecorated(true); 
        detailModal.setSize(600, 420);
        detailModal.setLocationRelativeTo(parentWindow);
        
        // Main panel with the light blue background and a thin teal border
        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBackground(new Color(231, 243, 246));
        mainPanel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(47, 138, 159), 1),
            new EmptyBorder(30, 40, 40, 40)
        ));
        
        // Top section: Profile + Close button
        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.setOpaque(false);
        
        // Profile Info (Avatar + Name/Date)
        JPanel profileInfo = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 0));
        profileInfo.setOpaque(false);
        
        // Avatar (Resident Icon)
        JLabel avatar = new JLabel();
        avatar.setIcon(UIHelper.loadImageIcon(getClass(), "/com/barangay/assets/residentIcon.png", 45, 45));
        avatar.setPreferredSize(new Dimension(45, 45));
        
        // Name and Date labels
        JPanel nameDatePanel = new JPanel();
        nameDatePanel.setLayout(new BoxLayout(nameDatePanel, BoxLayout.Y_AXIS));
        nameDatePanel.setOpaque(false);
        
        JLabel nameLabel = new JLabel(residentName);
        nameLabel.setFont(new Font("Arial", Font.BOLD, 16));
        nameLabel.setForeground(Color.BLACK);
        
        // Format date (e.g., 2026-01-12T... -> January 12, 2026)
        String formattedDate = date;
        try {
            if (date.contains("T")) {
                java.time.OffsetDateTime odt = java.time.OffsetDateTime.parse(date);
                java.time.format.DateTimeFormatter formatter = java.time.format.DateTimeFormatter.ofPattern("MMMM dd, yyyy");
                formattedDate = odt.format(formatter);
            }
        } catch (Exception e) {
            // Keep original if parsing fails
        }
        
        JLabel dateLabel = new JLabel(formattedDate);
        dateLabel.setFont(new Font("Arial", Font.BOLD, 12)); // ⭐ Bold Date
        dateLabel.setForeground(new Color(110, 110, 110)); 
        
        nameDatePanel.add(nameLabel);
        nameDatePanel.add(Box.createVerticalStrut(2));
        nameDatePanel.add(dateLabel);
        
        profileInfo.add(avatar);
        profileInfo.add(nameDatePanel);
        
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
        closeBtn.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                detailModal.dispose();
            }
        });
        
        topPanel.add(profileInfo, BorderLayout.WEST);
        topPanel.add(closeBtn, BorderLayout.EAST);
        
        // Message Content Area
        JTextArea messageArea = new JTextArea(suggestion);
        messageArea.setFont(new Font("Arial", Font.BOLD, 15)); // ⭐ Bold Message
        messageArea.setLineWrap(true);
        messageArea.setWrapStyleWord(true);
        messageArea.setEditable(false);
        messageArea.setOpaque(false);
        messageArea.setBackground(new Color(0,0,0,0));
        messageArea.setForeground(new Color(60, 60, 60));
        messageArea.setMargin(new Insets(25, 0, 0, 0));
        
        JScrollPane scrollPane = new JScrollPane(messageArea);
        scrollPane.setBorder(null);
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        
        // Premium scrollbar for the detail view
        scrollPane.getVerticalScrollBar().setUI(new javax.swing.plaf.basic.BasicScrollBarUI() {
            @Override
            protected void configureScrollBarColors() {
                this.thumbColor = new Color(47, 138, 159, 120);
                this.trackColor = new Color(231, 243, 246);
            }
            @Override
            protected JButton createDecreaseButton(int orientation) { return createZeroButton(); }
            @Override
            protected JButton createIncreaseButton(int orientation) { return createZeroButton(); }
            private JButton createZeroButton() {
                JButton b = new JButton();
                b.setPreferredSize(new Dimension(0,0));
                return b;
            }
        });

        mainPanel.add(topPanel, BorderLayout.NORTH);
        mainPanel.add(scrollPane, BorderLayout.CENTER);
        
        // Enable dragging for this undecorated window
        final Point[] dragPoint = new Point[1];
        mainPanel.addMouseListener(new MouseAdapter() {
            public void mousePressed(MouseEvent e) {
                dragPoint[0] = e.getPoint();
            }
        });
        mainPanel.addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseDragged(MouseEvent e) {
                Point curr = e.getLocationOnScreen();
                detailModal.setLocation(curr.x - dragPoint[0].x, curr.y - dragPoint[0].y);
            }
        });

        detailModal.add(mainPanel);
        detailModal.setVisible(true);
    }

    // ⭐ Custom Donut Chart Component
    private static class DonutChart extends JComponent {
        private Map<String, Integer> data = new LinkedHashMap<>();
        private String centerIconAsset = "floodd.png";
        private final List<Color> colors = Arrays.asList(
            Color.decode("#278294"), // Mockup Teal
            Color.decode("#F4B41A"), // Mockup Orange/Yellow
            Color.decode("#76C124"), // Mockup Green
            Color.decode("#E67E22"), // Carrot
            Color.decode("#9B59B6"), // Amethyst
            Color.decode("#3498DB"), // Peter River
            Color.decode("#1ABC9C"), // Turquoise
            Color.decode("#E74C3C"), // Red
            Color.decode("#34495E"), // Midnight Blue
            Color.decode("#D35400"), // Pumpkin
            Color.decode("#2980B9"), // Blue
            Color.decode("#8E44AD"), // Purple
            Color.decode("#27AE60"), // Emerald
            Color.decode("#F1C40F")  // Yellow
        );

        public void setData(Map<String, Integer> data, String iconAsset) {
            this.data = data;
            this.centerIconAsset = iconAsset;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            
            // 🍩 Reduced diameter further to 35% to ensure labels don't clip at edges
            int size = Math.min(w, h);
            int diameter = (int)(size * 0.35); 
            if (diameter < 80) diameter = 80;
            
            int x = (w - diameter) / 2;
            int y = (h - diameter) / 2;

            if (data == null || data.isEmpty()) {
                g2.setColor(new Color(245, 245, 245));
                g2.setStroke(new BasicStroke(20));
                g2.drawOval(x, y, diameter, diameter);
                g2.dispose();
                return;
            }

            // 🍩 Calculate total from ALL available streets to handle up to 14+
            double total = data.values().stream()
                               .mapToDouble(Integer::doubleValue)
                               .sum();
                               
            double startAngle = 90;
            List<Rectangle> labelBounds = new ArrayList<>();

            // 1. Draw Arcs (The Donut segments)
            int i = 0;
            int strokeWidth = (int)(diameter * 0.4); 
            for (Map.Entry<String, Integer> entry : data.entrySet()) {
                double val = entry.getValue();
                double arcAngle = (val / total) * 360;
                
                g2.setColor(colors.get(i % colors.size()));
                g2.setStroke(new BasicStroke(strokeWidth, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
                g2.drawArc(x, y, diameter, diameter, (int)startAngle, (int)-Math.ceil(arcAngle));
                
                startAngle -= arcAngle;
                i++;
            }

            // 2. Clear and styling for the Center Hole
            int holeDiameter = (int)(diameter - strokeWidth);
            int hx = (w - holeDiameter) / 2;
            int hy = (h - holeDiameter) / 2;
            g2.setColor(Color.WHITE);
            g2.fillOval(hx, hy, holeDiameter, holeDiameter);
            
            // Center subtle border
            g2.setColor(new Color(235, 245, 248));
            g2.setStroke(new BasicStroke(2));
            g2.drawOval(hx, hy, holeDiameter, holeDiameter);

            // Center Icon Image
            try {
                String assetPath = "/com/barangay/assets/" + centerIconAsset;
                java.net.URL imgURL = getClass().getResource(assetPath);
                if (imgURL != null) {
                    ImageIcon imgIcon = new ImageIcon(imgURL);
                    int iconW = 40;
                    int iconH = 40;
                    g2.drawImage(imgIcon.getImage(), w/2 - iconW/2, h/2 - iconH/2, iconW, iconH, null);
                }
            } catch (Exception ex) {
                // Fallback or ignore
            }

            // 3. Draw Labels (Positioned outside the segments)
            startAngle = 90;
            i = 0;
            for (Map.Entry<String, Integer> entry : data.entrySet()) {
                double val = entry.getValue();
                double arcAngle = (val / total) * 360;
                double midAngle = Math.toRadians(startAngle - arcAngle / 2);
                
                // 🍩 Zig-Zag Radial Distribution: Alternating distance to avoid overlap
                double baseRadius = (diameter / 2.0) + (diameter * 0.45);
                double labelRadius = baseRadius + (i % 2 == 0 ? 30 : 5);
                
                int lx = (int) (w/2 + Math.cos(midAngle) * labelRadius);
                int ly = (int) (h/2 - Math.sin(midAngle) * labelRadius);

                // Dynamic Scaling: Shrink text if we have many streets
                float scaleFactor = (data.size() > 8) ? 0.70f : 1.0f;
                int valFontSize = (int)((diameter * 0.16) * scaleFactor);
                int streetFontSize = (int)(12 * scaleFactor);
                if (streetFontSize < 9) streetFontSize = 9;

                String valStr = String.format("%,d", entry.getValue());
                String streetStr = entry.getKey();
                
                Font valFont = new Font("Arial", Font.BOLD, valFontSize);
                Font streetFont = new Font("Arial", Font.PLAIN, streetFontSize);
                
                FontMetrics fmVal = g2.getFontMetrics(valFont);
                FontMetrics fmStreet = g2.getFontMetrics(streetFont);
                
                int valW = fmVal.stringWidth(valStr);
                int streetW = fmStreet.stringWidth(streetStr);
                int maxW = Math.max(valW, streetW);
                int totalH = (int)(40 * scaleFactor);

                // Smart alignment: push text horizontally based on current side
                int drawX = lx;
                double cos = Math.cos(midAngle);
                double sin = Math.sin(midAngle);
                
                if (cos > 0.1) drawX += 5;       // Right
                else if (cos < -0.1) drawX -= maxW + 5; // Left
                else drawX -= maxW / 2;          // Vertical

                // 🛑 ADVANCED COLLISION: Scan more aggressively and shift further
                Rectangle currentRect = new Rectangle(drawX, ly - (totalH/2), maxW, totalH);
                boolean collision = true;
                int safety = 0;
                while(collision && safety < 10) {
                    collision = false;
                    for(Rectangle r : labelBounds) {
                        if(r.intersects(currentRect)) {
                            collision = true;
                            // Push away from vertical center
                            if (sin > 0) currentRect.y -= 15;
                            else currentRect.y += 15;
                        }
                    }
                    safety++;
                }
                labelBounds.add(currentRect);
                int finalY = currentRect.y + (totalH / 2);

                // Value Label
                g2.setFont(valFont);
                g2.setColor(colors.get(i % colors.size()));
                g2.drawString(valStr, currentRect.x + (maxW - valW)/2, finalY - 4);

                // Street Label
                g2.setFont(streetFont);
                g2.setColor(new Color(40, 40, 40));
                g2.drawString(streetStr, currentRect.x + (maxW - streetW)/2, finalY + (int)(14 * scaleFactor));

                startAngle -= arcAngle;
                i++;
            }

            g2.dispose();
        }
    }
}

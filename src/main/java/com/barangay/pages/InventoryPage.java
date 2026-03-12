package com.barangay.pages;

import com.barangay.utils.GradientPanel;
import com.barangay.utils.UIHelper;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.VerticalAlignment;
import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.io.font.constants.StandardFonts;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.barangay.components.DatePicker;
import com.barangay.services.ReliefService;
import com.barangay.services.InventoryService;
import com.barangay.services.DonationService;
import com.barangay.models.InventoryItem;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.time.LocalDateTime;

public class InventoryPage extends GradientPanel {
	private static final long serialVersionUID = 1L;
	
	private static final Color CUSTOM_TEAL = Color.decode("#27869B");
	private static final Color LIGHT_BLUE_BG = new Color(230, 240, 245);
	private static final Color EXPIRED_COLOR = new Color(139, 0, 0); // Dark Red
	
	private final InventoryService inventoryService;
	private JPanel statsPanel;
	
	// Summary Label fields for updates
	private JLabel skuLabel, totalUnitsLabel, lowCriticalLabel, lastUpdatedLabel;
	private DefaultTableModel breakdownTableModel, activityTableModel;
	private JTable breakdownTable;
	
	// Activity Tab Filter Components
	private JComboBox<String> actCategoryCombo, actStatusCombo, actTypeCombo, actDateCombo;
	private JTextField actSearchField;
	private String actPlaceholder = "Search Items";

	// Filter States
	private String selectedCategory = null;
	private boolean showIndividual = false;
	private boolean filterLowCritical = false;
	private JLabel pageTitle;
	
	// Category card components
	private Map<String, JPanel> categoryCards = new HashMap<>();
	private Map<String, JPanel> statCards = new HashMap<>();
	private Map<String, JLabel> categoryValueLabels = new HashMap<>();
	private Map<String, JLabel> categoryStatusLabels = new HashMap<>();
	
	private List<InventoryItem> fullApprovedItems = new ArrayList<>();
	
	// Pagination variables
	private int currentActPage = 1;
	private final int rowsPerActPage = 10;
	private List<Object[]> allSortedActivities = new java.util.ArrayList<>();
	private JPanel activityPaginationPanel;
	
	private int currentBreakPage = 1;
	private final int rowsPerBreakPage = 10;
	private List<Object[]> allBreakdownRows = new java.util.ArrayList<>();
	private JPanel breakdownPaginationPanel;

    // ⭐ Fields for Real-time Repack/Unpack Updates
    private JPanel repackItemsListPanel;
    private java.util.List<ItemSelectionRow> repackSelectionRows = new ArrayList<>();
    private JComboBox<String> unpackPackCombo;
    private java.util.Map<String, Long> unpackPackMap = new HashMap<>();
    private java.util.Map<String, String> unpackDescMap = new HashMap<>();
    private java.util.Map<String, Integer> unpackStockMap = new HashMap<>();

    public InventoryPage() {
        this.inventoryService = InventoryService.getInstance();
		setLayout(new BorderLayout());
		
		JPanel wrapper = new JPanel(new BorderLayout());
		wrapper.setOpaque(false);
		wrapper.setBorder(new EmptyBorder(20, 20, 20, 20));

		// Page Title
		pageTitle = new JLabel("INVENTORY DASHBOARD");
		pageTitle.setFont(new Font("Arial", Font.BOLD, 24));
		pageTitle.setBorder(new EmptyBorder(0, 0, 20, 0));
		wrapper.add(pageTitle, BorderLayout.NORTH);

		// Create rounded container for tabbed interface
		RoundedPanel tabbedContainer = new RoundedPanel(20);
		tabbedContainer.setLayout(new BorderLayout());
		tabbedContainer.setBackground(LIGHT_BLUE_BG);
		tabbedContainer.setBorder(new EmptyBorder(20, 20, 20, 20));

		// Create Tabbed Pane
		JTabbedPane tabbedPane = new JTabbedPane();
		tabbedPane.setFont(new Font("Arial", Font.BOLD, 14));
		tabbedPane.setBackground(LIGHT_BLUE_BG);
		tabbedPane.setForeground(CUSTOM_TEAL);
		tabbedPane.setBorder(null);
		tabbedPane.setOpaque(true);
		
		// Customize tab appearance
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
				// g2d.fillRect(x, y, w, h); // Removed to eliminate background box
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
				g.setColor(Color.BLACK); // Keep text black for all tabs
				g.drawString(title, textRect.x, textRect.y + metrics.getAscent());
			}
			
			@Override
			protected void paintContentBorder(Graphics g, int tabPlacement, int selectedIndex) {
				// Don't paint content border
			}
		});

		// Add tabs
		tabbedPane.addTab("Item Details", createItemDetailsPanel());
		tabbedPane.addTab("Relief Pack", createRepackUnpackPanel());
		tabbedPane.addTab("Inventory Activity", createInventoryActivityPanel());

		tabbedContainer.add(tabbedPane, BorderLayout.CENTER);
		wrapper.add(tabbedContainer, BorderLayout.CENTER);

		JScrollPane scrollPane = new JScrollPane(wrapper);
		scrollPane.setBorder(null);
		scrollPane.setOpaque(false);
		scrollPane.getViewport().setOpaque(false);
		scrollPane.getVerticalScrollBar().setUnitIncrement(16);

		add(scrollPane, BorderLayout.CENTER);

		// Initial data load
		SwingUtilities.invokeLater(() -> loadInventoryData(true));

		// ⭐ Real-time listener: Refresh when notified by other services
		inventoryService.addChangeListener(this::loadInventoryData);

		// ⭐ Real-time poll: Refresh every 10 seconds for background updates
		javax.swing.Timer refreshTimer = new javax.swing.Timer(10000, e -> loadInventoryData());
		refreshTimer.start();
	}

	private void loadInventoryData() {
		loadInventoryData(false);
	}

	private void loadInventoryData(boolean resetPagination) {
		new Thread(() -> { // ⭐ Run in background to avoid UI lag
			try {
				// 1. Fetch data from Supabase (the slow part)
				JsonArray items = inventoryService.getApprovedItems();
				
				// 2. Update the UI on the Event Dispatch Thread (the fast part)
				SwingUtilities.invokeLater(() -> {
					// Cache for modal lookup
					fullApprovedItems.clear();
					for(int i=0; i<items.size(); i++) {
						fullApprovedItems.add(InventoryItem.fromJson(items.get(i).getAsJsonObject()));
					}
					
					// Update summary stats
					updateSummaryStats(items);
					
					// Filter logic: Aggregate first if needed, then filter
					JsonArray resultItems = new JsonArray();
					String subTitlePrefix = "";
					
					if (!showIndividual) {
						java.util.Map<String, JsonObject> aggregates = new java.util.LinkedHashMap<>();
						for (int i = 0; i < items.size(); i++) {
							JsonObject obj = items.get(i).getAsJsonObject();
							String key = obj.get("item_name").getAsString().trim().toLowerCase() + "|" + 
										 (obj.has("unit") && !obj.get("unit").isJsonNull() ? obj.get("unit").getAsString().trim().toLowerCase() : "");
							
							if (aggregates.containsKey(key)) {
								JsonObject existing = aggregates.get(key);
								int qty = existing.get("quantity_on_hand").getAsInt() + obj.get("quantity_on_hand").getAsInt();
								existing.addProperty("quantity_on_hand", qty);
								if (obj.has("critical_level") && !obj.get("critical_level").isJsonNull()) {
									if (obj.get("critical_level").getAsInt() > existing.get("critical_level").getAsInt()) {
										existing.addProperty("critical_level", obj.get("critical_level").getAsInt());
									}
								}
							} else {
								aggregates.put(key, obj.deepCopy());
							}
						}
						
						for (JsonObject obj : aggregates.values()) {
							InventoryItem item = InventoryItem.fromJson(obj);
							boolean matches = true;
							if (selectedCategory != null && !getCategoryForItem(item.getItemName()).equals(selectedCategory)) matches = false;
							if (filterLowCritical && !item.isCritical() && !item.isLowStock()) matches = false;
							if (matches) resultItems.add(obj);
						}
						if (filterLowCritical) subTitlePrefix = " - Low/Critical Stock";
						if (selectedCategory != null) subTitlePrefix = " - " + selectedCategory;
					} else {
						for (int i = 0; i < items.size(); i++) {
							JsonObject obj = items.get(i).getAsJsonObject();
							InventoryItem item = InventoryItem.fromJson(obj);
							boolean matches = true;
							if (selectedCategory != null && !getCategoryForItem(item.getItemName()).equals(selectedCategory)) matches = false;
							if (filterLowCritical && !item.isCritical() && !item.isLowStock()) matches = false;
							if (matches) resultItems.add(obj);
						}
						subTitlePrefix = " - Individual Items (" + resultItems.size() + ")";
						if (filterLowCritical) subTitlePrefix = " - Low/Critical Stock (Individual)";
					}
					
					pageTitle.setText("INVENTORY DASHBOARD" + subTitlePrefix);
					populateBreakdownTable(resultItems, !showIndividual, resetPagination);
					populateActivityTable(items, resetPagination);
					
					refreshRepackList();
					refreshUnpackCombo();
					updateCategoryCardStyles(); // ⭐ Highlight selected category
				});
			} catch (IOException e) {
				e.printStackTrace();
				SwingUtilities.invokeLater(() -> {
					JOptionPane.showMessageDialog(SwingUtilities.getWindowAncestor(this), "Error loading inventory data: " + e.getMessage(), "Database Error", JOptionPane.ERROR_MESSAGE);
				});
			}
		}).start();
	}

	private void updateSummaryStats(JsonArray items) {
		Map<String, InventoryItem> aggregated = new HashMap<>();
		int totalUnits = 0;
		String lastUpdate = "N/A";
		LocalDateTime latestDate = null;
		
		// Category counters
		Map<String, Integer> categoryTotals = new HashMap<>();
		categoryTotals.put("HYGIENE KITS", 0);
		categoryTotals.put("MEDICINE", 0);
		categoryTotals.put("RELIEF PACKS", 0);
		categoryTotals.put("FOOD", 0);
		
		Map<String, Boolean> categoryHasCritical = new HashMap<>();
		Map<String, Integer> categoryThresholds = new HashMap<>();
		categoryThresholds.put("HYGIENE KITS", 0);
		categoryThresholds.put("MEDICINE", 0);
		categoryThresholds.put("RELIEF PACKS", 0);
		categoryThresholds.put("FOOD", 0);

		for (int i = 0; i < items.size(); i++) {
			JsonObject obj = items.get(i).getAsJsonObject();
			InventoryItem item = InventoryItem.fromJson(obj);
			
			// Normalize key for SKU counting
			String key = item.getItemName().trim().toLowerCase();
			totalUnits += item.getQuantityOnHand();
			
			// Categorization
			String cat = getCategoryForItem(item.getItemName());
			categoryTotals.put(cat, categoryTotals.getOrDefault(cat, 0) + item.getQuantityOnHand());
			categoryThresholds.put(cat, categoryThresholds.getOrDefault(cat, 0) + item.getCriticalLevel());
			
			if (item.isCritical()) {
				categoryHasCritical.put(cat, true);
			}
			
			if (aggregated.containsKey(key)) {
				InventoryItem existing = aggregated.get(key);
				existing.setQuantityOnHand(existing.getQuantityOnHand() + item.getQuantityOnHand());
				if (item.getCriticalLevel() > existing.getCriticalLevel()) {
					existing.setCriticalLevel(item.getCriticalLevel());
				}
			} else {
				aggregated.put(key, InventoryItem.fromJson(obj));
			}

			if (item.getLastUpdated() != null) {
				if (latestDate == null || item.getLastUpdated().isAfter(latestDate)) {
					latestDate = item.getLastUpdated();
					lastUpdate = latestDate.toLocalDate().toString();
				}
			}
		}

		List<String> lowCriticalItems = new ArrayList<>();
		for (InventoryItem item : aggregated.values()) {
			if (item.isCritical() || item.isLowStock()) {
				lowCriticalItems.add(item.getItemName());
			}
		}

		if (skuLabel != null) skuLabel.setText(String.valueOf(aggregated.size()));
		if (totalUnitsLabel != null) totalUnitsLabel.setText(String.valueOf(totalUnits));
		if (lowCriticalLabel != null) {
			String names = String.join(", ", lowCriticalItems);
			if (names.length() > 25) names = names.substring(0, 22) + "...";
			lowCriticalLabel.setText(names.isEmpty() ? "None" : names);
		}
		if (lastUpdatedLabel != null) lastUpdatedLabel.setText(lastUpdate);
		
		// Update Category Cards
		for (String cat : categoryTotals.keySet()) {
			JLabel valLab = categoryValueLabels.get(cat);
			if (valLab != null) valLab.setText(String.valueOf(categoryTotals.get(cat)));
			
			JLabel statLab = categoryStatusLabels.get(cat);
			if (statLab != null) {
				int total = categoryTotals.get(cat);
				int threshold = categoryThresholds.getOrDefault(cat, 10);
				boolean hasItemCritical = categoryHasCritical.getOrDefault(cat, false);
				
				// New Balanced Logic:
				// - 0 is Empty (Red)
				// - Less than 10 total units is Critical (Red)
				// - Below the summed threshold is Low Stock (Orange)
				if (total == 0) {
					statLab.setText("<html><font color='black'>Status: </font><font color='#C41A1A'>Empty</font></html>");
				} else if (total < 10) {
					statLab.setText("<html><font color='black'>Status: </font><font color='#C41A1A'>Critical</font></html>");
				} else if (hasItemCritical || total < threshold) {
					statLab.setText("<html><font color='black'>Status: </font><font color='#EEB20B'>Low</font></html>");
				} else {
					statLab.setText("<html><font color='black'>Status: </font><font color='#28A745'>Stable</font></html>");
				}
			}
		}
	}

	private void updateCategoryCardStyles() {
		// 1. Handle Category Cards (at the top)
		for (Map.Entry<String, JPanel> entry : categoryCards.entrySet()) {
			String cat = entry.getKey();
			JPanel card = entry.getValue();
			
			if (cat.equals(selectedCategory)) {
				// ⭐ TEAL HIGHLIGHT + LIGHT BLUE BACKGROUND
				card.setBorder(BorderFactory.createCompoundBorder(
					new RoundedBorder(10, Color.decode("#99C9D6")),
					new EmptyBorder(15, 15, 15, 15)
				));
				card.setBackground(Color.decode("#E9F9FD")); // ⭐ New active background color
			} else {
				card.setBorder(BorderFactory.createCompoundBorder(
					new RoundedBorder(10, new Color(220, 220, 220)),
					new EmptyBorder(15, 15, 15, 15)
				));
				card.setBackground(Color.WHITE);
			}
		}

		// 2. Handle Stat Cards (Grouped, Units, Low, Updated)
		for (Map.Entry<String, JPanel> entry : statCards.entrySet()) {
			String key = entry.getKey();
			JPanel card = entry.getValue();
			
			boolean isSelected = false;
			if (key.equals("SKU")) isSelected = (selectedCategory == null && !showIndividual && !filterLowCritical);
			else if (key.equals("UNITS")) isSelected = (selectedCategory == null && showIndividual && !filterLowCritical);
			else if (key.equals("LOW")) isSelected = (filterLowCritical);
			
			if (isSelected) {
				// ⭐ TEAL BORDER ONLY, PRESERVE BG
				card.setBorder(BorderFactory.createCompoundBorder(
					new RoundedBorder(10, Color.decode("#99C9D6")),
					new EmptyBorder(15, 15, 15, 15)
				));
			} else {
				card.setBorder(BorderFactory.createCompoundBorder(
					new RoundedBorder(10, new Color(200, 200, 200)),
					new EmptyBorder(15, 15, 15, 15)
				));
			}
		}
	}

	private String getCategoryForItem(String itemName) {
		if (itemName == null) return "FOOD";
		String name = itemName.toUpperCase();
		
		// 1. Check Medicine First (to catch items like First Aid Kits)
		if (name.contains("MEDICINE") || name.contains("VITAMIN") || name.contains("TABLET") || 
			name.contains("PARACETAMOL") || name.contains("BIOFLU") || name.contains("BIOGESIC") || 
			name.contains("NEOZEP") || name.contains("DECOLGEN") || name.contains("CAPSULE") || 
			name.contains("PAIN RELIEVER") || name.contains("ANALGESIC") || name.contains("MED") || 
			name.contains("SYRUP") || name.contains("COUGH") || name.contains("COLD") || 
			name.contains("FEVER") || name.contains("PILL") || name.contains("FIRST AID") ||
			name.contains("BANDAGE") || name.contains("BETADINE")) {
			return "MEDICINE";
		}

		if (name.contains("HYGIENE") || name.contains("SOAP") || name.contains("ALCOHOL") || 
			name.contains("TOOTH") || name.contains("SHAMPOO") || name.contains("SANITARY") || 
			name.contains("KIT") || name.contains("BODY CARE") || name.contains("LAUNDRY") || 
			name.contains("SANITATION") || name.contains("PROTECTION") || name.contains("CLEANING") || 
			name.contains("DETERGENT") || name.contains("TOWEL") || name.contains("DIAPER") || 
			name.contains("MASK") || name.contains("GLOVES") || name.contains("CARE") || 
			name.contains("PERSONAL") || name.contains("BEAUTY")) {
			return "HYGIENE KITS";
		}

		if (name.contains("RELIEF") || name.contains("PACK") || name.contains("BUNDLE")) {
			return "RELIEF PACKS";
		}
		// Default to FOOD for items like Rice, Noodles, Canned Goods
		return "FOOD";
	}

	private void populateBreakdownTable(JsonArray items, boolean shouldAggregate, boolean resetPagination) {
		if (breakdownTableModel == null) return;
		allBreakdownRows.clear();
		
		if (shouldAggregate) {
			// Group items by name and unit for aggregated view
			Map<String, InventoryItem> aggregated = new LinkedHashMap<>();
			
			for (int i = 0; i < items.size(); i++) {
				JsonObject obj = items.get(i).getAsJsonObject();
				InventoryItem item = InventoryItem.fromJson(obj);
				
				String nameKey = item.getItemName().trim().toLowerCase();
				String unitKey = item.getUnit() != null ? item.getUnit().trim().toLowerCase() : "";
				String key = nameKey + "|" + unitKey;
				
				if (aggregated.containsKey(key)) {
					InventoryItem existing = aggregated.get(key);
					existing.setQuantityOnHand(existing.getQuantityOnHand() + item.getQuantityOnHand());
					
					// Keep earliest expiry date for the aggregate
					if (item.getExpiryDate() != null) {
						if (existing.getExpiryDate() == null || item.getExpiryDate().isBefore(existing.getExpiryDate())) {
							existing.setExpiryDate(item.getExpiryDate());
						}
					}

					if (item.getLastUpdated() != null && 
						(existing.getLastUpdated() == null || item.getLastUpdated().isAfter(existing.getLastUpdated()))) {
						existing.setLastUpdated(item.getLastUpdated());
					}
				} else {
					aggregated.put(key, item);
				}
			}
			
			for (InventoryItem item : aggregated.values()) {
				addBreakdownRow(item);
			}
		} else {
			// Show individual items
			for (int i = 0; i < items.size(); i++) {
				InventoryItem item = InventoryItem.fromJson(items.get(i).getAsJsonObject());
				addBreakdownRow(item);
			}
		}
		
		if (resetPagination) {
			currentBreakPage = 1;
		} else {
			// Sanity check for current page
			int totalPages = (int) Math.ceil((double) allBreakdownRows.size() / rowsPerBreakPage);
			if (totalPages <= 0) totalPages = 1;
			if (currentBreakPage > totalPages) currentBreakPage = totalPages;
		}
		refreshBreakdownTableDisplay();
	}
	private void addBreakdownRow(InventoryItem item) {
		if (item.getQuantityOnHand() <= 0) return;
		
		String displayName = item.getItemName();
		if (showIndividual && item.getDonationReferenceId() != null) {
			displayName += " [Ref #" + item.getDonationReferenceId() + "]";
		}
		
		String unit = (item.getUnit() == null || item.getUnit().trim().isEmpty()) ? "pcs" : item.getUnit();
		
		if (showIndividual) {
			String expiryDisplay = item.getExpiryDate() != null ? item.getExpiryDate().toLocalDate().toString() : "Not Set";
			allBreakdownRows.add(new Object[]{
				displayName,
				item.getQuantityOnHand() + " " + unit,
				item.getCriticalLevel(),
				item.getAutoStatus(),
				expiryDisplay,
				"show"
			});
		} else {
			allBreakdownRows.add(new Object[]{
				displayName,
				item.getQuantityOnHand() + " " + unit,
				item.getCriticalLevel(),
				item.getAutoStatus(),
				"show"
			});
		}
	}

	private void populateActivityTable(JsonArray items, boolean resetPagination) {
		if (activityTableModel == null) return;
		activityTableModel.setRowCount(0);

		// Get current filters from Activity Tab UI
		String filterCat = actCategoryCombo != null ? actCategoryCombo.getSelectedItem().toString().replace("Category: ", "") : "All";
		String filterAction = actStatusCombo != null ? actStatusCombo.getSelectedItem().toString().replace("Action: ", "") : "All";
		String filterType = actTypeCombo != null ? actTypeCombo.getSelectedItem().toString().replace("Stock Type: ", "").toUpperCase() : "ALL";
		String filterDate = actDateCombo != null ? actDateCombo.getSelectedItem().toString().replace("Date: ", "") : "mm/dd/yy";
		String searchTxt = (actSearchField != null && !actSearchField.getText().equals(actPlaceholder)) ? actSearchField.getText().toLowerCase().trim() : "";

		// 1. Fetch Donors for 'IN' mapping
		Map<Long, String> donorMap = new java.util.HashMap<>();
		try {
			JsonArray donations = DonationService.getInstance().getAllDonations();
			for (int d = 0; d < donations.size(); d++) {
				JsonObject don = donations.get(d).getAsJsonObject();
				if (don.has("donation_id")) {
					long id = don.get("donation_id").getAsLong();
					String donor = "Private Donor";
					// Prefer name if joined, or donor_id as fallback
					if (don.has("donor_name")) {
						donor = don.get("donor_name").getAsString();
					} else if (don.has("profiles") && don.get("profiles").isJsonObject()) {
						donor = don.get("profiles").getAsJsonObject().get("full_name").getAsString();
					}
					donorMap.put(id, donor);
				}
			}
		} catch (Exception e) { /* Fallback to defaults */ }

		List<Object[]> allActivities = new java.util.ArrayList<>();
		
		// 2. Add 'IN' Transactions (Donations)
		for (int i = 0; i < items.size(); i++) {
			JsonObject obj = items.get(i).getAsJsonObject();
			InventoryItem item = InventoryItem.fromJson(obj);
			String name = item.getItemName().toLowerCase().trim();
			String category = getCategoryForItem(item.getItemName());
			
			// Apply Activity Filters
			if (!filterType.equals("ALL") && !filterType.equals("IN")) continue;
			if (!filterCat.equals("All") && !category.equalsIgnoreCase(filterCat)) continue;
			if (!filterAction.equals("All") && !"Received".equalsIgnoreCase(filterAction)) continue;
			if (!searchTxt.isEmpty() && !name.toLowerCase().contains(searchTxt)) continue;

			// ⭐ Date Filter logic for IN
			String rawTimestamp = obj.has("last_updated") && !obj.get("last_updated").isJsonNull() 
								  ? obj.get("last_updated").getAsString() : "0000-00-00T00:00:00";
			
			if (!filterDate.equals("mm/dd/yy")) {
				java.time.Instant inst = parseToInstant(rawTimestamp);
				if (inst != java.time.Instant.MIN) {
					java.time.LocalDate itemDate = java.time.OffsetDateTime.ofInstant(inst, java.time.ZoneId.systemDefault()).toLocalDate();
					java.time.LocalDate today = java.time.LocalDate.now();
					if (filterDate.equals("Today") && !itemDate.equals(today)) continue;
					if (filterDate.equals("Last 7 Days") && itemDate.isBefore(today.minusDays(7))) continue;
				} else continue;
			}

			// Format display timestamp: YYYY-MM-DD HH:mm
			String displayTime = "N/A";
			if (item.getLastUpdated() != null) {
				displayTime = item.getLastUpdated().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
			}

			// Get donor from map
			String donorSrc = "Staff Internal Add";
			if (item.getDonationReferenceId() != null) {
				donorSrc = donorMap.getOrDefault(item.getDonationReferenceId(), "Private Donor");
			}

			allActivities.add(new Object[]{
				item.getItemName(),
				category, 
				"+" + item.getQuantityOnHand() + " " + (item.getUnit()!=null?item.getUnit():"pcs"),
				"Received",
				"IN",
				displayTime,
				"From: " + donorSrc,
				rawTimestamp // Store full timestamp at index 7 for sorting
			});
		}

		// 3. Add 'OUT' Transactions (Releases)
		try {
			ReliefService reliefService = ReliefService.getInstance();
			JsonArray distributions = reliefService.getRecentTransactions();
			for (int j = 0; j < distributions.size(); j++) {
				JsonObject trans = distributions.get(j).getAsJsonObject();
				String itemsReceived = trans.has("items_received") ? trans.get("items_received").getAsString() : "Items";
				String recipient = "Resident";
				if (trans.has("profiles") && !trans.get("profiles").isJsonNull()) {
					recipient = trans.get("profiles").getAsJsonObject().get("full_name").getAsString();
				}
				
				// Display Date (YYYY-MM-DD)
				String dateStr = trans.has("date_claimed") && !trans.get("date_claimed").isJsonNull() 
								 ? trans.get("date_claimed").getAsString().split("T")[0] : "N/A";
				
				// ⭐ Sort Timestamp (Full ISO string)
				String rawTime = trans.has("date_claimed") && !trans.get("date_claimed").isJsonNull() 
								 ? trans.get("date_claimed").getAsString() : "0000-00-00T00:00:00";
				
				// Apply Activity Filters
				if (!filterType.equals("ALL") && !filterType.equals("OUT")) continue;
				if (!searchTxt.isEmpty() && !itemsReceived.toLowerCase().contains(searchTxt)) continue;
				if (!filterCat.equals("All") && !filterCat.equalsIgnoreCase("Relief Packs") && !filterCat.equalsIgnoreCase("Relief Bundle")) continue;
				if (!filterAction.equals("All") && !"Released".equalsIgnoreCase(filterAction)) continue;

				// ⭐ Date Filter logic for OUT
				if (!filterDate.equals("mm/dd/yy")) {
					java.time.Instant inst = parseToInstant(rawTime);
					if (inst != java.time.Instant.MIN) {
						java.time.LocalDate transDate = java.time.OffsetDateTime.ofInstant(inst, java.time.ZoneId.systemDefault()).toLocalDate();
						java.time.LocalDate today = java.time.LocalDate.now();
						if (filterDate.equals("Today") && !transDate.equals(today)) continue;
						if (filterDate.equals("Last 7 Days") && transDate.isBefore(today.minusDays(7))) continue;
					} else continue;
				}

				// Display Timestamp: YYYY-MM-DD HH:mm
				String displayTime = "N/A";
				if (rawTime.length() >= 16) {
					try {
						// Extract parts to avoid complex parsing errors in row display
						String d = rawTime.substring(0, 10);
						String t = rawTime.substring(11, 16);
						displayTime = d + " " + t;
					} catch(Exception e) { displayTime = dateStr; }
				} else {
					displayTime = dateStr;
				}

				allActivities.add(new Object[]{
					itemsReceived,
					"Relief Bundle",
					"-1 set",
					"Released",
					"OUT",
					displayTime,
					"To: " + recipient,
					rawTime // Store full timestamp at index 7 for sorting
				});
			}
		} catch (Exception e) {
			System.err.println("Error populating activity OUT entries: " + e.getMessage());
		}

		// 4. Sort by Full Timestamp Descending (Newest Action First)
		allActivities.sort((a, b) -> {
			String s1 = (String) a[7];
			String s2 = (String) b[7];
			
			try {
				// We use a flexible parser attempt: Try Offset first (Supabase), then Local (our Java manual updates)
				java.time.Instant i1 = parseToInstant(s1);
				java.time.Instant i2 = parseToInstant(s2);
				return i2.compareTo(i1); // Descending (latest first)
			} catch (Exception e) {
				return s2.compareTo(s1); // Fallback to string sort
			}
		});

		// 5. Store for Pagination and Refresh
		allSortedActivities = allActivities;
		
		if (resetPagination) {
			currentActPage = 1;
		} else {
			int totalPages = (int) Math.ceil((double) allSortedActivities.size() / rowsPerActPage);
			if (totalPages <= 0) totalPages = 1;
			if (currentActPage > totalPages) currentActPage = totalPages;
		}
		refreshActivityTableDisplay();
	}

	private void refreshActivityTableDisplay() {
		if (activityTableModel == null) return;
		activityTableModel.setRowCount(0);

		int start = (currentActPage - 1) * rowsPerActPage;
		int end = Math.min(start + rowsPerActPage, allSortedActivities.size());

		for (int i = start; i < end; i++) {
			Object[] row = allSortedActivities.get(i);
			Object[] displayRow = new Object[7];
			System.arraycopy(row, 0, displayRow, 0, 7);
			activityTableModel.addRow(displayRow);
		}
		
		updatePaginationControls();
	}

	private void updatePaginationControls() {
		if (activityPaginationPanel == null) return;
		activityPaginationPanel.removeAll();

		int totalPages = (int) Math.ceil((double) allSortedActivities.size() / rowsPerActPage);
		if (totalPages <= 0) totalPages = 1;

		// Prev Button
		JLabel prev = new JLabel("<");
		prev.setFont(new Font("Arial", Font.BOLD, 16));
		prev.setForeground(CUSTOM_TEAL);
		prev.setCursor(new Cursor(Cursor.HAND_CURSOR));
		prev.addMouseListener(new java.awt.event.MouseAdapter() {
			@Override public void mouseClicked(java.awt.event.MouseEvent e) {
				if (currentActPage > 1) {
					currentActPage--;
					refreshActivityTableDisplay();
				}
			}
		});
		activityPaginationPanel.add(prev);
		activityPaginationPanel.add(Box.createHorizontalStrut(10));

		// Page Numbers
		for (int i = 1; i <= totalPages; i++) {
			final int pgNum = i;
			JLabel pg = new JLabel(String.valueOf(i));
			pg.setFont(new Font("Arial", Font.BOLD, 13));
			pg.setPreferredSize(new Dimension(30, 30));
			pg.setHorizontalAlignment(SwingConstants.CENTER);
			pg.setCursor(new Cursor(Cursor.HAND_CURSOR));

			if (i == currentActPage) {
				pg.setOpaque(true);
				pg.setBackground(CUSTOM_TEAL);
				pg.setForeground(Color.WHITE);
			} else {
				pg.setForeground(CUSTOM_TEAL);
			}

			pg.addMouseListener(new java.awt.event.MouseAdapter() {
				@Override public void mouseClicked(java.awt.event.MouseEvent e) {
					currentActPage = pgNum;
					refreshActivityTableDisplay();
				}
			});
			activityPaginationPanel.add(pg);
			activityPaginationPanel.add(Box.createHorizontalStrut(5));
		}

		// Next Button
		activityPaginationPanel.add(Box.createHorizontalStrut(5));
		JLabel next = new JLabel(">");
		next.setFont(new Font("Arial", Font.BOLD, 16));
		next.setForeground(CUSTOM_TEAL);
		next.setCursor(new Cursor(Cursor.HAND_CURSOR));
		next.addMouseListener(new java.awt.event.MouseAdapter() {
			@Override public void mouseClicked(java.awt.event.MouseEvent e) {
				if (currentActPage < (int) Math.ceil((double) allSortedActivities.size() / rowsPerActPage)) {
					currentActPage++;
					refreshActivityTableDisplay();
				}
			}
		});
		activityPaginationPanel.add(next);

		activityPaginationPanel.revalidate();
		activityPaginationPanel.repaint();
	}

	// ======================================================
	// ROUNDED PANEL HELPER
	// ======================================================
	static class RoundedPanel extends JPanel {
		private static final long serialVersionUID = 1L;
		private final int radius;
		private Color bgColor;
		private Color borderColor;

		public RoundedPanel(int radius) {
			this.radius = radius;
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

			if (bgColor != null) {
				g2.setColor(bgColor);
			} else {
				g2.setColor(getBackground());
			}
			g2.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);

			if (borderColor != null) {
				g2.setColor(borderColor);
				g2.setStroke(new BasicStroke(1.5f));
				g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
			}

			g2.dispose();
			super.paintComponent(g);
		}
	}

	// ======================================================
	// ROUNDED BORDER HELPER
	// ======================================================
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
	// ITEM DETAILS TAB
	// ======================================================
	private JPanel createItemDetailsPanel() {
		JPanel panel = new JPanel(new BorderLayout(0, 20));
		panel.setBackground(LIGHT_BLUE_BG);
		panel.setBorder(new EmptyBorder(20, 20, 20, 20));

		// Category Cards Panel
		JPanel cardsPanel = new JPanel(new GridLayout(1, 4, 15, 0));
		cardsPanel.setBackground(LIGHT_BLUE_BG);
		
		String[] categories = {"HYGIENE KITS", "MEDICINE", "RELIEF PACKS", "FOOD"};
		for (String category : categories) {
			JPanel card = createCategoryCard(category, "0", "Checking...", Color.GRAY);
			categoryCards.put(category, card); // ⭐ Store for styling updates
			categoryValueLabels.put(category, findLabelInCard(card, "ValueLabel"));
			categoryStatusLabels.put(category, findLabelInCard(card, "StatusLabel"));
			cardsPanel.add(card);
		}
		
		panel.add(cardsPanel, BorderLayout.NORTH);

		// Stats Cards Panel
		statsPanel = new JPanel(new GridLayout(1, 4, 15, 0));
		statsPanel.setBackground(LIGHT_BLUE_BG);
		
		JPanel skuCard = createStatCard("SKU (Stock Keeping Unit)", "0", new Color(255, 250, 230));
		statCards.put("SKU", skuCard);
		skuLabel = findLabelInCard(skuCard, "ValueLabel");
		skuCard.setCursor(new Cursor(Cursor.HAND_CURSOR));
		skuCard.setToolTipText("Click to see grouped items (SKUs)");
		java.awt.event.MouseAdapter skuListener = new java.awt.event.MouseAdapter() {
			@Override
			public void mouseClicked(java.awt.event.MouseEvent e) {
				selectedCategory = null;
				showIndividual = false;
				filterLowCritical = false;
				loadInventoryData(true);
			}
		};
		addRecursiveMouseListener(skuCard, skuListener);
		statsPanel.add(skuCard);

		JPanel unitsCard = createStatCard("Total Available Units", "0", new Color(230, 255, 230));
		statCards.put("UNITS", unitsCard);
		totalUnitsLabel = findLabelInCard(unitsCard, "ValueLabel");
		unitsCard.setCursor(new Cursor(Cursor.HAND_CURSOR));
		unitsCard.setToolTipText("Click to see individual donation entries");
		java.awt.event.MouseAdapter unitsListener = new java.awt.event.MouseAdapter() {
			@Override
			public void mouseClicked(java.awt.event.MouseEvent e) {
				showIndividual = true;
				selectedCategory = null;
				filterLowCritical = false;
				loadInventoryData(true);
			}
		};
		addRecursiveMouseListener(unitsCard, unitsListener);
		statsPanel.add(unitsCard);

		JPanel lowStockCard = createStatCard("Low/Critical Stock", "None", new Color(255, 235, 235));
		statCards.put("LOW", lowStockCard);
		lowCriticalLabel = findLabelInCard(lowStockCard, "ValueLabel");
		lowStockCard.setCursor(new Cursor(Cursor.HAND_CURSOR));
		lowStockCard.setToolTipText("Click to filter low and critical items");
		java.awt.event.MouseAdapter lowStockListener = new java.awt.event.MouseAdapter() {
			@Override
			public void mouseClicked(java.awt.event.MouseEvent e) {
				filterLowCritical = true;
				selectedCategory = null;
				showIndividual = false;
				loadInventoryData(true);
			}
		};
		addRecursiveMouseListener(lowStockCard, lowStockListener);
		statsPanel.add(lowStockCard);

		JPanel updatedCard = createStatCard("Last Updated", "N/A", new Color(230, 245, 255));
		statCards.put("UPDATED", updatedCard);
		lastUpdatedLabel = findLabelInCard(updatedCard, "ValueLabel");
		statsPanel.add(updatedCard);
		
		panel.add(statsPanel, BorderLayout.CENTER);

		// Item Breakdown Table
		JPanel tablePanel = createItemBreakdownTable();
		panel.add(tablePanel, BorderLayout.SOUTH);

		return panel;
	}

	private JPanel createCategoryCard(String title, String value, String status, Color statusColor) {
		JPanel card = new JPanel();
		card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
		card.setBackground(Color.WHITE);
		card.setBorder(BorderFactory.createCompoundBorder(
			new RoundedBorder(10, new Color(220, 220, 220)),
			new EmptyBorder(15, 15, 15, 15)
		));
		card.setCursor(new Cursor(Cursor.HAND_CURSOR));
		card.setToolTipText("Filter by " + title);
		
		java.awt.event.MouseAdapter cardListener = new java.awt.event.MouseAdapter() {
			@Override
			public void mouseClicked(java.awt.event.MouseEvent e) {
				selectedCategory = title;
				showIndividual = true;
				filterLowCritical = false;
				loadInventoryData(true);
			}
			@Override
			public void mouseEntered(java.awt.event.MouseEvent e) {
				card.setBackground(new Color(245, 250, 255));
			}
			@Override
			public void mouseExited(java.awt.event.MouseEvent e) {
				if (!title.equals(selectedCategory)) {
					card.setBackground(Color.WHITE);
				}
			}
		};
		addRecursiveMouseListener(card, cardListener);

		JLabel titleLabel = new JLabel(title);
		titleLabel.setFont(new Font("Arial", Font.BOLD, 12));
		titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
		card.add(titleLabel);

		card.add(Box.createVerticalStrut(5));

		JLabel totalLabel = new JLabel("Total Stocks");
		totalLabel.setFont(new Font("Arial", Font.PLAIN, 10));
		totalLabel.setForeground(Color.GRAY);
		totalLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
		card.add(totalLabel);

		JLabel valueLabel = new JLabel(value);
		valueLabel.setFont(new Font("Arial", Font.BOLD, 32));
		valueLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
		valueLabel.setName("ValueLabel");
		card.add(valueLabel);

		card.add(Box.createVerticalStrut(10));

		JLabel statusLabel = new JLabel("<html><font color='black'>Status: </font>" + status + "</html>");
		statusLabel.setFont(new Font("Arial", Font.BOLD, 11));
		statusLabel.setForeground(statusColor);
		statusLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
		statusLabel.setName("StatusLabel");
		card.add(statusLabel);

		return card;
	}

	private JPanel createStatCard(String title, String value, Color bgColor) {
		JPanel card = new JPanel(new BorderLayout());
		card.setBackground(bgColor);
		card.setBorder(BorderFactory.createCompoundBorder(
			new RoundedBorder(10, new Color(200, 200, 200)),
			new EmptyBorder(15, 15, 15, 15)
		));

		JLabel titleLabel = new JLabel(title);
		titleLabel.setFont(new Font("Arial", Font.PLAIN, 11));
		titleLabel.setForeground(Color.DARK_GRAY);
		card.add(titleLabel, BorderLayout.NORTH);

		JLabel valueLabel = new JLabel(value);
		valueLabel.setFont(new Font("Arial", Font.BOLD, 16));
		valueLabel.setBorder(new EmptyBorder(5, 0, 0, 0));
		valueLabel.setName("ValueLabel"); // Set name to find it later
		card.add(valueLabel, BorderLayout.CENTER);

		return card;
	}

	private JLabel findLabelInCard(JPanel card, String name) {
		for (Component c : card.getComponents()) {
			if (c instanceof JLabel && name.equals(c.getName())) {
				return (JLabel) c;
			}
		}
		return null;
	}

	private void addRecursiveMouseListener(Container container, java.awt.event.MouseListener listener) {
		container.addMouseListener(listener);
		for (Component c : container.getComponents()) {
			if (c instanceof Container) {
				addRecursiveMouseListener((Container) c, listener);
			} else {
				c.addMouseListener(listener);
			}
		}
	}

	private JPanel createItemBreakdownTable() {
		JPanel panel = new JPanel(new BorderLayout());
		panel.setBackground(Color.WHITE);
		panel.setBorder(BorderFactory.createCompoundBorder(
			new RoundedBorder(10, new Color(220, 220, 220)),
			new EmptyBorder(15, 15, 15, 15)
		));

		JLabel title = new JLabel("Item Breakdown");
		title.setFont(new Font("Arial", Font.BOLD, 16));
		title.setBorder(new EmptyBorder(0, 0, 15, 0));
		panel.add(title, BorderLayout.NORTH);

		String[] columns = {"Item Name", "Current Stock", "Threshold", "Status", "Expiry Date", "Action"};
		breakdownTableModel = new DefaultTableModel(null, columns) {
			@Override
			public boolean isCellEditable(int row, int col) {
				return false;
			}
		};

		breakdownTable = new JTable(breakdownTableModel);
		breakdownTable.setRowHeight(40);
		breakdownTable.setFont(new Font("Arial", Font.PLAIN, 13));
		breakdownTable.setShowGrid(false);

		JTableHeader header = breakdownTable.getTableHeader();
		header.setBackground(CUSTOM_TEAL);
		header.setForeground(Color.WHITE);
		header.setFont(new Font("Arial", Font.BOLD, 13));
		header.setPreferredSize(new Dimension(header.getPreferredSize().width, 40));

		// Center align and bold all cells
		BoldCenterRenderer boldRenderer = new BoldCenterRenderer();
		for (int i = 0; i < breakdownTable.getColumnCount(); i++) {
			breakdownTable.getColumnModel().getColumn(i).setCellRenderer(boldRenderer);
		}

		// Custom renderer for Status column
		breakdownTable.getColumnModel().getColumn(3).setCellRenderer(new StatusCellRenderer());

		// ⭐ Custom renderer for Action column (Eye Icon)
		breakdownTable.getColumnModel().getColumn(5).setCellRenderer(new IconCellRenderer("/com/barangay/assets/eyeshow.png"));

		// ⭐ Click listener for the Action column
		breakdownTable.addMouseListener(new java.awt.event.MouseAdapter() {
			@Override
			public void mouseClicked(java.awt.event.MouseEvent e) {
				int column = breakdownTable.columnAtPoint(e.getPoint());
				int row = breakdownTable.rowAtPoint(e.getPoint());
				int lastCol = breakdownTable.getColumnCount() - 1;
				if (column == lastCol && row != -1) {
					showItemDetail(row);
				}
			}
		});

		JScrollPane scrollPane = new JScrollPane(breakdownTable);
		scrollPane.setBorder(null);
		panel.add(scrollPane, BorderLayout.CENTER);

		// ⭐ Breakdown Pagination Panel
		breakdownPaginationPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 0));
		breakdownPaginationPanel.setOpaque(false);
		breakdownPaginationPanel.setBorder(new EmptyBorder(10, 0, 0, 0));
		panel.add(breakdownPaginationPanel, BorderLayout.SOUTH);

		return panel;
	}

	private void refreshBreakdownTableDisplay() {
		if (breakdownTableModel == null) return;
		
		updateBreakdownTableColumns(); // Ensure columns match showIndividual state
		breakdownTableModel.setRowCount(0);

		int start = (currentBreakPage - 1) * rowsPerBreakPage;
		int end = Math.min(start + rowsPerBreakPage, allBreakdownRows.size());

		for (int i = start; i < end; i++) {
			breakdownTableModel.addRow(allBreakdownRows.get(i));
		}
		
		updateBreakdownPaginationControls();
	}

	private void updateBreakdownTableColumns() {
		if (breakdownTable == null || breakdownTableModel == null) return;
		
		String[] columns;
		if (showIndividual) {
			columns = new String[]{"Item Name", "Current Stock", "Threshold", "Status", "Expiry Date", "Action"};
		} else {
			columns = new String[]{"Item Name", "Current Stock", "Threshold", "Status", "Action"};
		}
		
		breakdownTableModel.setColumnIdentifiers(columns);
		
		// Re-apply renderers since model structure changed
		BoldCenterRenderer boldRenderer = new BoldCenterRenderer();
		for (int i = 0; i < breakdownTable.getColumnCount(); i++) {
			breakdownTable.getColumnModel().getColumn(i).setCellRenderer(boldRenderer);
		}
		
		// Status is always at index 3
		breakdownTable.getColumnModel().getColumn(3).setCellRenderer(new StatusCellRenderer());
		
		// Action is always at the last index
		int lastIdx = breakdownTable.getColumnCount() - 1;
		breakdownTable.getColumnModel().getColumn(lastIdx).setCellRenderer(new IconCellRenderer("/com/barangay/assets/eyeshow.png"));
		
		// Adjust column widths
		breakdownTable.getColumnModel().getColumn(0).setPreferredWidth(200);
	}

	private void updateBreakdownPaginationControls() {
		if (breakdownPaginationPanel == null) return;
		breakdownPaginationPanel.removeAll();

		int totalPages = (int) Math.ceil((double) allBreakdownRows.size() / rowsPerBreakPage);
		if (totalPages <= 0) totalPages = 1;

		// Prev Button
		JLabel prev = new JLabel("<");
		prev.setFont(new Font("Arial", Font.BOLD, 16));
		prev.setForeground(CUSTOM_TEAL);
		prev.setCursor(new Cursor(Cursor.HAND_CURSOR));
		prev.addMouseListener(new java.awt.event.MouseAdapter() {
			@Override public void mouseClicked(java.awt.event.MouseEvent e) {
				if (currentBreakPage > 1) {
					currentBreakPage--;
					refreshBreakdownTableDisplay();
				}
			}
		});
		breakdownPaginationPanel.add(prev);
		breakdownPaginationPanel.add(Box.createHorizontalStrut(10));

		// Page Numbers
		for (int i = 1; i <= totalPages; i++) {
			final int pgNum = i;
			JLabel pg = new JLabel(String.valueOf(i));
			pg.setFont(new Font("Arial", Font.BOLD, 13));
			pg.setPreferredSize(new Dimension(30, 30));
			pg.setHorizontalAlignment(SwingConstants.CENTER);
			pg.setCursor(new Cursor(Cursor.HAND_CURSOR));

			if (i == currentBreakPage) {
				pg.setOpaque(true);
				pg.setBackground(CUSTOM_TEAL);
				pg.setForeground(Color.WHITE);
			} else {
				pg.setForeground(CUSTOM_TEAL);
			}

			pg.addMouseListener(new java.awt.event.MouseAdapter() {
				@Override public void mouseClicked(java.awt.event.MouseEvent e) {
					currentBreakPage = pgNum;
					refreshBreakdownTableDisplay();
				}
			});
			breakdownPaginationPanel.add(pg);
			breakdownPaginationPanel.add(Box.createHorizontalStrut(5));
		}

		// Next Button
		breakdownPaginationPanel.add(Box.createHorizontalStrut(5));
		JLabel next = new JLabel(">");
		next.setFont(new Font("Arial", Font.BOLD, 16));
		next.setForeground(CUSTOM_TEAL);
		next.setCursor(new Cursor(Cursor.HAND_CURSOR));
		next.addMouseListener(new java.awt.event.MouseAdapter() {
			@Override public void mouseClicked(java.awt.event.MouseEvent e) {
				if (currentBreakPage < (int) Math.ceil((double) allBreakdownRows.size() / rowsPerBreakPage)) {
					currentBreakPage++;
					refreshBreakdownTableDisplay();
				}
			}
		});
		breakdownPaginationPanel.add(next);

		breakdownPaginationPanel.revalidate();
		breakdownPaginationPanel.repaint();
	}

	private void showItemDetail(int row) {
		String displayName = (String) breakdownTableModel.getValueAt(row, 0);
		String baseName = displayName;
		Long refId = null;

		// Extract base name and reference ID if in [Ref #...] format
		if (displayName.contains(" [Ref #")) {
			try {
				baseName = displayName.substring(0, displayName.indexOf(" [Ref #")).trim();
				String idStr = displayName.substring(displayName.indexOf("#") + 1, displayName.indexOf("]"));
				refId = Long.parseLong(idStr);
			} catch (Exception e) {
				baseName = displayName;
			}
		}
		
		InventoryItem displayItem = null;
		for (InventoryItem item : fullApprovedItems) {
			if (refId != null) {
				// Exact match by reference ID
				if (item.getItemName().equals(baseName) && item.getDonationReferenceId() != null && item.getDonationReferenceId().equals(refId)) {
					displayItem = item;
					break;
				}
			} else {
				// Match by name (Aggregate mode)
				if (item.getItemName().equals(baseName)) {
					displayItem = item;
					break;
				}
			}
		}

		if (displayItem != null) {
			showItemDetailModal(displayItem);
		}
	}

    private void showItemDetailModal(InventoryItem item) {
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), item.getItemName() + " Details", true);
        dialog.setLayout(new BorderLayout());
        dialog.setUndecorated(true);
        dialog.setSize(550, 750); // Increased height to fit composition
        dialog.setLocationRelativeTo(this);
        
        // Rounded content panel
        RoundedPanel content = new RoundedPanel(20);
        content.setLayout(new BorderLayout());
        content.setBackground(Color.WHITE);
        content.setBorder(BorderFactory.createLineBorder(new Color(230, 230, 230), 1));
        
        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(20, 25, 10, 25));
        
        JLabel titleLabel = new JLabel(item.getItemName());
        titleLabel.setFont(new Font("Arial", Font.BOLD, 18));
        header.add(titleLabel, BorderLayout.WEST);
        
        JButton closeBtn = new JButton("✕");
        closeBtn.setBorderPainted(false);
        closeBtn.setContentAreaFilled(false);
        closeBtn.setFocusPainted(false);
        closeBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        closeBtn.addActionListener(e -> dialog.dispose());
        header.add(closeBtn, BorderLayout.EAST);
        
        content.add(header, BorderLayout.NORTH);
        
        // Main content
        JPanel mainScrollBody = new JPanel();
        mainScrollBody.setLayout(new BoxLayout(mainScrollBody, BoxLayout.Y_AXIS));
        mainScrollBody.setOpaque(false);
        mainScrollBody.setBorder(new EmptyBorder(10, 25, 20, 25));

        // INFO SECTION
        mainScrollBody.add(new JSeparator(JSeparator.HORIZONTAL));
        mainScrollBody.add(Box.createVerticalStrut(15));
        
        mainScrollBody.add(createInfoRow("Category", getCategoryForItem(item.getItemName()), Color.BLACK));
        mainScrollBody.add(Box.createVerticalStrut(10));
        
        // Check if it's a pack to show composition
        String nameUpper = item.getItemName().toUpperCase();
        if (nameUpper.contains("PACK") || nameUpper.contains("BUNDLE")) {
            String composition = "No details recorded.";
            // Map lookup
            for (Map.Entry<String, String> entry : unpackDescMap.entrySet()) {
                if (unpackPackMap.get(entry.getKey()) != null && unpackPackMap.get(entry.getKey()).equals(item.getItemId())) {
                    composition = entry.getValue();
                    break;
                }
            }
            
            JLabel compLbl = new JLabel("Pack Composition:");
            compLbl.setFont(new Font("Arial", Font.BOLD, 13));
            compLbl.setForeground(Color.DARK_GRAY);
            mainScrollBody.add(compLbl);
            mainScrollBody.add(Box.createVerticalStrut(5));
            
            JTextArea compText = new JTextArea(composition);
            compText.setFont(new Font("Arial", Font.ITALIC, 13));
            compText.setLineWrap(true);
            compText.setWrapStyleWord(true);
            compText.setEditable(false);
            compText.setBackground(new Color(248, 250, 252));
            compText.setBorder(new EmptyBorder(8, 8, 8, 8));
            mainScrollBody.add(compText);
            mainScrollBody.add(Box.createVerticalStrut(15));
        }

        // For stock, we show the aggregated total for this item name
        int totalQty = 0;
        for (InventoryItem i : fullApprovedItems) {
            if (i.getItemName().equals(item.getItemName())) {
                totalQty += i.getQuantityOnHand();
            }
        }
        mainScrollBody.add(createInfoRow("Total Stock", totalQty + " " + item.getUnit(), Color.BLACK));
        mainScrollBody.add(Box.createVerticalStrut(10));
		
		mainScrollBody.add(createInfoRow("Low Stock Threshold", String.valueOf(item.getCriticalLevel()), Color.BLACK));
		mainScrollBody.add(Box.createVerticalStrut(10));
		
		String status = item.getAutoStatus();
		Color statusCol = status.equals("Stable") ? Color.decode("#28A745") : 
						 status.equals("Expired") ? EXPIRED_COLOR :
						 status.equals("Low") ? Color.decode("#EEB20B") : Color.decode("#C41A1A");
		mainScrollBody.add(createInfoRow("Status", status, statusCol));
		
		mainScrollBody.add(Box.createVerticalStrut(15));
		mainScrollBody.add(new JSeparator(JSeparator.HORIZONTAL));
		mainScrollBody.add(Box.createVerticalStrut(15));
		
		if (showIndividual) {
			// EXPIRATION SETTER - Only shown in Individual/Per Donator mode
			JLabel expLabel = new JLabel("Manage Expiration Date (YYYY-MM-DD):");
			expLabel.setFont(new Font("Arial", Font.BOLD, 13));
			expLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
			mainScrollBody.add(expLabel);
			mainScrollBody.add(Box.createVerticalStrut(8));
			
			JPanel expControl = new JPanel(new BorderLayout(10, 0));
			expControl.setOpaque(false);
			expControl.setMaximumSize(new Dimension(Integer.MAX_VALUE, 35));
			
			String currentExpiry = item.getExpiryDate() != null ? item.getExpiryDate().toLocalDate().toString() : "";
			JTextField expField = new JTextField(currentExpiry);
			expField.setFont(new Font("Arial", Font.PLAIN, 13));
			expField.setEditable(false);
			expField.setCursor(new Cursor(Cursor.HAND_CURSOR));
			expField.setToolTipText("Click to select date");
			
			// Add calendar icon to the field
			JLabel calLabel = new JLabel("📅 ");
			expField.setLayout(new BorderLayout());
			expField.add(calLabel, BorderLayout.EAST);

			expField.addMouseListener(new java.awt.event.MouseAdapter() {
				@Override
				public void mouseClicked(java.awt.event.MouseEvent e) {
					DatePicker picker = new DatePicker(dialog);
					picker.setVisible(true);
					String selected = picker.getSelectedDate();
					if (selected != null) {
						expField.setText(selected);
					}
				}
			});
			expControl.add(expField, BorderLayout.CENTER);
			
			JButton saveBtn = new JButton("SAVE DATE");
			saveBtn.setBackground(CUSTOM_TEAL);
			saveBtn.setForeground(Color.WHITE);
			saveBtn.setFocusPainted(false);
			saveBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
			saveBtn.addActionListener(e -> {
				String newExpiry = expField.getText().trim();
				if (!newExpiry.isEmpty() && !newExpiry.matches("\\d{4}-\\d{2}-\\d{2}")) {
					JOptionPane.showMessageDialog(dialog, "Please use YYYY-MM-DD format (e.g. 2026-12-31)");
					return;
				}
				
				new Thread(() -> {
					try {
						inventoryService.updateExpiryDate(item.getItemId(), newExpiry);
						SwingUtilities.invokeLater(() -> {
							JOptionPane.showMessageDialog(dialog, "Expiration date updated!");
							loadInventoryData();
						});
					} catch (Exception ex) {
						SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(dialog, "Error: " + ex.getMessage()));
					}
				}).start();
			});
			expControl.add(saveBtn, BorderLayout.EAST);
			expControl.setAlignmentX(Component.LEFT_ALIGNMENT);
			mainScrollBody.add(expControl);

			mainScrollBody.add(Box.createVerticalStrut(20));
			mainScrollBody.add(new JSeparator(JSeparator.HORIZONTAL));
		} else {
			// Note for Combined/SKU mode
			JLabel hintLabel = new JLabel("<html><i>Note: To manage specific batch expiration dates,<br>click 'Total Available Units' or a Category card.</i></html>");
			hintLabel.setFont(new Font("Arial", Font.PLAIN, 12));
			hintLabel.setForeground(Color.GRAY);
			hintLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
			mainScrollBody.add(hintLabel);
			mainScrollBody.add(Box.createVerticalStrut(15));
			mainScrollBody.add(new JSeparator(JSeparator.HORIZONTAL));
		}
		mainScrollBody.add(Box.createVerticalStrut(15));
		
		// RECENT ACTIVITY
		JLabel activityTitle = new JLabel("Recent Activity (Batch & Distribution)");
		activityTitle.setFont(new Font("Arial", Font.BOLD, 14));
		activityTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
		mainScrollBody.add(activityTitle);
		mainScrollBody.add(Box.createVerticalStrut(10));
		
		String[] cols = {"Date", "Type", "Qty", "Ref"};
		DefaultTableModel actModel = new DefaultTableModel(null, cols) {
			@Override public boolean isCellEditable(int row, int col) { return false; }
		};
		
		for (InventoryItem i : fullApprovedItems) {
			if (i.getItemName().equals(item.getItemName())) {
				actModel.addRow(new Object[]{
					i.getLastUpdated() != null ? i.getLastUpdated().toLocalDate().toString() : "N/A",
					"IN",
					i.getQuantityOnHand() + " " + i.getUnit(),
					"Ref #" + (i.getDonationReferenceId() != null ? i.getDonationReferenceId() : "Internal")
				});
			}
		}

		try {
			JsonArray distributions = ReliefService.getInstance().getRecentTransactions();
			String searchName = item.getItemName().toLowerCase().trim();
			for (int j = 0; j < distributions.size(); j++) {
				JsonObject trans = distributions.get(j).getAsJsonObject();
				String itemsReceived = trans.has("items_received") ? trans.get("items_received").getAsString() : "";
				if (itemsReceived.toLowerCase().contains(searchName)) {
					String recipient = trans.has("profiles") ? trans.getAsJsonObject("profiles").get("full_name").getAsString() : "Resident";
					String rawDate = trans.has("date_claimed") ? trans.get("date_claimed").getAsString() : "N/A";
					actModel.addRow(new Object[]{
						rawDate.length() >= 10 ? rawDate.substring(0, 10) : rawDate,
						"OUT",
						"1 Unit",
						"Released to: " + recipient
					});
				}
			}
		} catch (Exception e) {}
		
		JTable actTable = new JTable(actModel);
		actTable.setRowHeight(30);
		actTable.setShowGrid(false);
		actTable.getTableHeader().setBackground(Color.WHITE);
		actTable.getTableHeader().setFont(new Font("Arial", Font.BOLD, 12));
		actTable.getColumnModel().getColumn(1).setCellRenderer(new DefaultTableCellRenderer() {
			@Override public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
				JLabel l = (JLabel) super.getTableCellRendererComponent(t,v,s,f,r,c);
				l.setForeground("OUT".equals(v) ? Color.decode("#C41A1A") : Color.decode("#28A745"));
				l.setHorizontalAlignment(SwingConstants.CENTER);
				return l;
			}
		});
		
		JScrollPane scroll = new JScrollPane(actTable);
		scroll.setPreferredSize(new Dimension(480, 200));
		scroll.setBorder(BorderFactory.createLineBorder(new Color(230, 230, 230)));
		mainScrollBody.add(scroll);
		
		content.add(mainScrollBody, BorderLayout.CENTER);
		dialog.add(content);
		dialog.setVisible(true);
	}

	private JPanel createInfoRow(String label, String value, Color valueColor) {
		JPanel row = new JPanel(new BorderLayout());
		row.setOpaque(false);
		row.setMaximumSize(new Dimension(1000, 30));
		
		JLabel lbl = new JLabel(label);
		lbl.setFont(new Font("Arial", Font.PLAIN, 13));
		lbl.setForeground(Color.DARK_GRAY);
		row.add(lbl, BorderLayout.WEST);
		
		JLabel val = new JLabel(value);
		val.setFont(new Font("Arial", Font.BOLD, 13));
		val.setForeground(valueColor);
		row.add(val, BorderLayout.EAST);
		
		return row;
	}

	// ======================================================
	// INVENTORY ACTIVITY TAB
	// ======================================================
	private JPanel createInventoryActivityPanel() {
		JPanel mainWrapper = new JPanel(new BorderLayout());
		mainWrapper.setBackground(LIGHT_BLUE_BG);
		mainWrapper.setBorder(new EmptyBorder(10, 10, 10, 10));

		// Main Rounded Container
		RoundedPanel container = new RoundedPanel(15);
		container.setLayout(new BorderLayout(0, 15));
		container.setBackground(new Color(235, 245, 248)); // Light bluish container
		container.setBorder(new EmptyBorder(25, 25, 25, 25));

		// Top Controls Panel (Two Rows)
		JPanel controlsPanel = new JPanel();
		controlsPanel.setLayout(new BoxLayout(controlsPanel, BoxLayout.Y_AXIS));
		controlsPanel.setOpaque(false);

		// ROW 1: Search Bar
		JPanel searchRow = new JPanel(new BorderLayout());
		searchRow.setOpaque(false);
		searchRow.setBorder(new EmptyBorder(0, 0, 15, 0));

		// Refactored Search Bar with separate icon and field to prevent overlap
		RoundedPanel searchContainer = new RoundedPanel(20, Color.WHITE, new Color(180, 210, 215));
		searchContainer.setLayout(new BorderLayout());
		searchContainer.setPreferredSize(new Dimension(350, 40));
		searchContainer.setMaximumSize(new Dimension(350, 40));
		
		JLabel searchIcon = new JLabel(" 🔍 ");
		searchIcon.setForeground(Color.GRAY);
		searchIcon.setBorder(new EmptyBorder(0, 10, 0, 5));
		
		actSearchField = new JTextField();
		actSearchField.setFont(new Font("Arial", Font.PLAIN, 13));
		actSearchField.setOpaque(false);
		actSearchField.setBorder(new EmptyBorder(0, 10, 0, 10)); // Add internal padding for text
		
		searchContainer.add(searchIcon, BorderLayout.WEST);
		searchContainer.add(actSearchField, BorderLayout.CENTER);
		
		searchRow.add(searchContainer, BorderLayout.WEST);

		actSearchField.setForeground(Color.GRAY);
		actSearchField.setText(actPlaceholder);
		actSearchField.addFocusListener(new FocusAdapter() {
			@Override
			public void focusGained(FocusEvent e) {
				if (actSearchField.getText().equals(actPlaceholder)) {
					actSearchField.setText("");
					actSearchField.setForeground(Color.BLACK);
				}
			}
			@Override
			public void focusLost(FocusEvent e) {
				if (actSearchField.getText().isEmpty()) {
					actSearchField.setForeground(Color.GRAY);
					actSearchField.setText(actPlaceholder);
				}
			}
		});
		
		controlsPanel.add(searchRow);

		// ROW 2: Filters + Buttons
		JPanel filterRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 0));
		filterRow.setOpaque(false);

		actCategoryCombo = createStyledCombo(new String[]{"Category: All", "Food", "Medicine", "Hygiene Kits", "Relief Packs"});
		actStatusCombo = createStyledCombo(new String[]{"Action: All", "Received", "Released"});
		actTypeCombo = createStyledCombo(new String[]{"Stock Type: All", "IN", "OUT"});
		actDateCombo = createStyledCombo(new String[]{"Date: mm/dd/yy", "Today", "Last 7 Days"});

		filterRow.add(actCategoryCombo);
		filterRow.add(actStatusCombo);
		filterRow.add(actTypeCombo);
		filterRow.add(actDateCombo);

		// ⭐ Add Instant Filters
		actCategoryCombo.addActionListener(e -> loadInventoryData(true));
		actStatusCombo.addActionListener(e -> loadInventoryData(true));
		actTypeCombo.addActionListener(e -> loadInventoryData(true));
		actDateCombo.addActionListener(e -> loadInventoryData(true));
		actSearchField.addActionListener(e -> loadInventoryData(true));

		// Buttons Sub-panel
		JPanel btnSubPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
		btnSubPanel.setOpaque(false);

		JButton applyBtn = createStyledButton("Apply", CUSTOM_TEAL, Color.WHITE);
		JButton resetBtn = createStyledButton("Reset", Color.WHITE, CUSTOM_TEAL);
		resetBtn.setBorder(BorderFactory.createLineBorder(CUSTOM_TEAL, 1, true));
		
		JButton downloadBtn = new JButton();
		downloadBtn.setPreferredSize(new Dimension(40, 40));
		downloadBtn.setBackground(Color.WHITE);
		downloadBtn.setBorder(new RoundedBorder(8, new Color(200, 200, 200)));
		downloadBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
		downloadBtn.setFocusPainted(false);
		downloadBtn.setFocusPainted(false);
		ImageIcon dIcon = UIHelper.loadImageIcon(getClass(), "/com/barangay/assets/Download.png", 20, 20);
		downloadBtn.setIcon(dIcon);
		if (dIcon.getIconWidth() <= 1) downloadBtn.setText("⬇");

		btnSubPanel.add(applyBtn);
		btnSubPanel.add(resetBtn);
		btnSubPanel.add(downloadBtn);

		// Use a wrapper to push buttons to far right
		JPanel filterButtonsWrapper = new JPanel(new BorderLayout());
		filterButtonsWrapper.setOpaque(false);
		filterButtonsWrapper.add(filterRow, BorderLayout.WEST);
		filterButtonsWrapper.add(btnSubPanel, BorderLayout.EAST);
		
		controlsPanel.add(filterButtonsWrapper);
		container.add(controlsPanel, BorderLayout.NORTH);

		// Table Section
		String[] cols = {"Item Name", "Category", "Movement", "Action", "Type", "Staff Action Time", "Involved Parties"};
		activityTableModel = new DefaultTableModel(null, cols) {
			@Override public boolean isCellEditable(int row, int col) { return false; }
		};

		JTable table = new JTable(activityTableModel);
		table.setRowHeight(45);
		table.setFont(new Font("Arial", Font.PLAIN, 13));
		table.setShowGrid(false);
		table.setIntercellSpacing(new Dimension(0, 0));
		table.setOpaque(true);
		table.setBackground(Color.WHITE);

		JTableHeader header = table.getTableHeader();
		header.setBackground(CUSTOM_TEAL);
		header.setForeground(Color.WHITE);
		header.setFont(new Font("Arial", Font.BOLD, 13));
		header.setPreferredSize(new Dimension(0, 45));

		// Renderers
		BoldCenterRenderer boldRenderer = new BoldCenterRenderer();
		for (int i = 0; i < table.getColumnCount(); i++) {
			table.getColumnModel().getColumn(i).setCellRenderer(boldRenderer);
		}
		table.getColumnModel().getColumn(2).setCellRenderer(new MovementRenderer());
		table.getColumnModel().getColumn(3).setCellRenderer(new ActionRenderer());
		table.getColumnModel().getColumn(4).setCellRenderer(new StockTypeRenderer());

		JScrollPane scroll = new JScrollPane(table);
		scroll.setBorder(BorderFactory.createLineBorder(new Color(230, 230, 230)));
		scroll.getViewport().setBackground(Color.WHITE);
		container.add(scroll, BorderLayout.CENTER);

		// Pagination Panel
		activityPaginationPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 0));
		activityPaginationPanel.setOpaque(false);
		activityPaginationPanel.setBorder(new EmptyBorder(10, 0, 0, 0));
		container.add(activityPaginationPanel, BorderLayout.SOUTH);

		// Add Actions
		applyBtn.addActionListener(e -> {
			loadInventoryData(true);
		});
		resetBtn.addActionListener(e -> {
			actSearchField.setText(actPlaceholder);
			actSearchField.setForeground(Color.GRAY);
			actCategoryCombo.setSelectedIndex(0);
			actStatusCombo.setSelectedIndex(0);
			actTypeCombo.setSelectedIndex(0);
			loadInventoryData(true);
		});
		downloadBtn.addActionListener(e -> exportInventoryToPDF(table));

		mainWrapper.add(container, BorderLayout.CENTER);
		return mainWrapper;
	}

	private JComboBox<String> createStyledCombo(String[] items) {
		JComboBox<String> combo = new JComboBox<>(items);
		combo.setPreferredSize(new Dimension(140, 40));
		combo.setBackground(Color.WHITE);
		combo.setFont(new Font("Arial", Font.PLAIN, 12));
		combo.setBorder(new RoundedBorder(8, new Color(200, 220, 225)));
		return combo;
	}

	private JButton createStyledButton(String text, Color bg, Color fg) {
		JButton btn = new JButton(text);
		btn.setPreferredSize(new Dimension(90, 40));
		btn.setBackground(bg);
		btn.setForeground(fg);
		btn.setFont(new Font("Arial", Font.BOLD, 13));
		btn.setFocusPainted(false);
		btn.setBorderPainted(false);
		btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
		return btn;
	}

	private class StockTypeRenderer extends DefaultTableCellRenderer {
		@Override
		public Component getTableCellRendererComponent(JTable table, Object value,
				boolean isSelected, boolean hasFocus, int row, int column) {
			JLabel l = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
			l.setHorizontalAlignment(SwingConstants.CENTER);
			String type = value != null ? value.toString() : "";
			if ("IN".equals(type)) {
				l.setForeground(CUSTOM_TEAL);
			} else if ("OUT".equals(type)) {
				l.setForeground(new Color(196, 26, 26));
			} else {
				l.setForeground(Color.BLACK);
			}
			l.setFont(l.getFont().deriveFont(Font.BOLD));
			return l;
		}
	}

	// ======================================================
	// ICON CELL RENDERER
	// ======================================================
	private class IconCellRenderer extends DefaultTableCellRenderer {
		private ImageIcon icon;

		public IconCellRenderer(String iconPath) {
			this.icon = UIHelper.loadImageIcon(getClass(), iconPath, 15, 15);
		}

		@Override
		public Component getTableCellRendererComponent(JTable table, Object value,
				boolean isSelected, boolean hasFocus, int row, int column) {
			super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
			setIcon(icon);
			setText(""); // Remove the text placeholder
			setHorizontalAlignment(SwingConstants.CENTER);
			return this;
		}
	}

	// ======================================================
	// BOLD CENTER CELL RENDERER
	// ======================================================
	private class BoldCenterRenderer extends DefaultTableCellRenderer {
		@Override
		public Component getTableCellRendererComponent(JTable table, Object value,
				boolean isSelected, boolean hasFocus, int row, int column) {
			Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
			if (c instanceof JLabel) {
				JLabel label = (JLabel) c;
				label.setHorizontalAlignment(SwingConstants.CENTER);
				label.setFont(label.getFont().deriveFont(Font.BOLD));
			}
			return c;
		}
	}

	// ======================================================
	// STATUS CELL RENDERER
	// ======================================================
	private class StatusCellRenderer extends DefaultTableCellRenderer {
		private final Color STABLE_COLOR = Color.decode("#28A745");
		private final Color CRITICAL_COLOR = Color.decode("#C41A1A");
		private final Color LOW_COLOR = Color.decode("#EEB20B");

		@Override
		public Component getTableCellRendererComponent(JTable table, Object value,
				boolean isSelected, boolean hasFocus, int row, int column) {
			Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
			
			if (c instanceof JLabel) {
				JLabel l = (JLabel) c;
				l.setHorizontalAlignment(SwingConstants.CENTER);
				l.setFont(l.getFont().deriveFont(Font.BOLD));
			}

			String status = value != null ? value.toString() : "";

			switch (status) {
				case "Stable":
					c.setForeground(STABLE_COLOR);
					break;
				case "Critical":
					c.setForeground(CRITICAL_COLOR);
					break;
				case "Low":
				case "Low Stock":
					c.setForeground(LOW_COLOR);
					break;
				case "Expired":
					c.setForeground(EXPIRED_COLOR);
					break;
				default:
					c.setForeground(Color.BLACK);
					break;
			}
			
			return c;
		}
	}

	// ======================================================
	// PDF EXPORT FUNCTIONALITY
	// ======================================================
	private void exportInventoryToPDF(JTable table) {
		JFileChooser fileChooser = new JFileChooser();
		fileChooser.setDialogTitle("Save Inventory Activity Report as PDF");
		fileChooser.setSelectedFile(new File("inventory_activity_report.pdf"));

		int userSelection = fileChooser.showSaveDialog(this);

		if (userSelection == JFileChooser.APPROVE_OPTION) {
			File fileToSave = fileChooser.getSelectedFile();
			if (!fileToSave.getAbsolutePath().toLowerCase().endsWith(".pdf")) {
				fileToSave = new File(fileToSave.getAbsolutePath() + ".pdf");
			}

			try (FileOutputStream fos = new FileOutputStream(fileToSave)) {
				PdfWriter writer = new PdfWriter(fos);
				PdfDocument pdf = new PdfDocument(writer);
				Document document = new Document(pdf);

				DeviceRgb headerBg = new DeviceRgb(0x27, 0x86, 0x9B);
				DeviceRgb headerFg = new DeviceRgb(255, 255, 255);

				PdfFont boldFont = PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD);
				PdfFont regularFont = PdfFontFactory.createFont(StandardFonts.HELVETICA);

				// Add Logo + Title Header
				try {
					com.itextpdf.layout.element.Image pdfLogo =
						new com.itextpdf.layout.element.Image(
							com.itextpdf.io.image.ImageDataFactory.create(
								getClass().getResource("/com/barangay/assets/logo.png")
							)
						).scaleToFit(60, 60);

					Table headerTable = new Table(new float[]{1, 4, 1});

					Cell logoCell = new Cell().add(pdfLogo);
					logoCell.setBorder(com.itextpdf.layout.borders.Border.NO_BORDER);
					logoCell.setVerticalAlignment(VerticalAlignment.MIDDLE);
					logoCell.setTextAlignment(TextAlignment.CENTER);

					Cell titleCell = new Cell()
						.add(new Paragraph("INVENTORY ACTIVITY REPORT")
							.setFont(boldFont)
							.setFontSize(20)
							.setTextAlignment(TextAlignment.CENTER)
						);
					titleCell.setBorder(com.itextpdf.layout.borders.Border.NO_BORDER);
					titleCell.setVerticalAlignment(VerticalAlignment.MIDDLE);

					Cell spacerCell = new Cell();
					spacerCell.setBorder(com.itextpdf.layout.borders.Border.NO_BORDER);

					headerTable.addCell(logoCell);
					headerTable.addCell(titleCell);
					headerTable.addCell(spacerCell);

					document.add(headerTable);
					document.add(new Paragraph("\n"));

				} catch (Exception ex) {
					ex.printStackTrace();
				}

				// Subtitle
				document.add(new Paragraph("Barangay Sta. Lucia")
					.setFont(boldFont).setFontSize(14).setTextAlignment(TextAlignment.CENTER)
					.setMarginBottom(2));

				document.add(new Paragraph("6 Sta. Lucia, Novaliches, Quezon City, Metro Manila")
					.setFont(regularFont).setFontSize(10).setTextAlignment(TextAlignment.CENTER)
					.setMarginBottom(20));

				// Table Content
				TableModel model = table.getModel();
				Table pdfTable = new Table(model.getColumnCount());
				pdfTable.setWidth(com.itextpdf.layout.properties.UnitValue.createPercentValue(100));

				// Add Headers
				for (int i = 0; i < model.getColumnCount(); i++) {
					pdfTable.addHeaderCell(new Cell()
						.add(new Paragraph(model.getColumnName(i))
							.setFont(boldFont)
							.setFontColor(headerFg)
							.setFontSize(9))
						.setBackgroundColor(headerBg)
						.setTextAlignment(TextAlignment.CENTER)
						.setVerticalAlignment(VerticalAlignment.MIDDLE)
						.setPadding(5));
				}

				// Add Rows
				for (int i = 0; i < model.getRowCount(); i++) {
					for (int j = 0; j < model.getColumnCount(); j++) {
						String cellValue = model.getValueAt(i, j) == null ? "" : model.getValueAt(i, j).toString();

						pdfTable.addCell(new Cell()
							.add(new Paragraph(cellValue)
								.setFont(regularFont)
								.setFontSize(8))
							.setTextAlignment(TextAlignment.CENTER)
							.setVerticalAlignment(VerticalAlignment.MIDDLE)
							.setPadding(4));
					}
				}

				document.add(pdfTable);
				document.close();

				JOptionPane.showMessageDialog(SwingUtilities.getWindowAncestor(this),
					"PDF Report successfully created at:\n" + fileToSave.getAbsolutePath(),
					"Export Complete",
					JOptionPane.INFORMATION_MESSAGE);

			} catch (IOException ex) {
				JOptionPane.showMessageDialog(SwingUtilities.getWindowAncestor(this),
					"PDF Export Failed. IO Error: " + ex.getMessage(),
					"Export Failed",
					JOptionPane.ERROR_MESSAGE);
			} catch (Exception ex) {
				JOptionPane.showMessageDialog(SwingUtilities.getWindowAncestor(this),
					"PDF Export Failed. General Error: " + ex.getMessage(),
					"Export Failed",
					JOptionPane.ERROR_MESSAGE);
			}
		}
	}

	private java.time.Instant parseToInstant(String s) {
		if (s == null || s.isEmpty() || s.startsWith("0000")) return java.time.Instant.MIN;
		try {
			// Try parsing as OffsetDateTime (Supabase format)
			return java.time.OffsetDateTime.parse(s).toInstant();
		} catch (Exception e1) {
			try {
				// Try parsing as LocalDateTime (Our internal Java format)
				return java.time.LocalDateTime.parse(s).atZone(java.time.ZoneId.systemDefault()).toInstant();
			} catch (Exception e2) {
				return java.time.Instant.MIN;
			}
		}
	}

	// ======================================================
	// ACTIVITY SPECIFIC RENDERERS
	// ======================================================
	private class ActionRenderer extends DefaultTableCellRenderer {
		@Override
		public Component getTableCellRendererComponent(JTable table, Object value,
				boolean isSelected, boolean hasFocus, int row, int column) {
			JLabel l = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
			l.setHorizontalAlignment(SwingConstants.CENTER);
			String act = value != null ? value.toString() : "";
			if ("Received".equals(act)) {
				l.setForeground(CUSTOM_TEAL);
			} else if ("Released".equals(act)) {
				l.setForeground(new Color(238, 178, 11)); // Gold
			}
			l.setFont(l.getFont().deriveFont(Font.BOLD));
			return l;
		}
	}

	private class MovementRenderer extends DefaultTableCellRenderer {
		@Override
		public Component getTableCellRendererComponent(JTable table, Object value,
				boolean isSelected, boolean hasFocus, int row, int column) {
			JLabel l = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
			l.setHorizontalAlignment(SwingConstants.CENTER);
			String val = value != null ? value.toString() : "";
			if (val.startsWith("+")) {
				l.setForeground(new Color(40, 167, 69)); // Stable Green
			} else if (val.startsWith("-")) {
				l.setForeground(new Color(196, 26, 26)); // Critical Red
			}
			l.setFont(l.getFont().deriveFont(Font.BOLD));
			return l;
		}
	}

    /**
     * Creates the dedicated tab for Repacking and Unpacking relief packs
     */
    private JPanel createRepackUnpackPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(LIGHT_BLUE_BG);
        panel.setBorder(new EmptyBorder(10, 10, 10, 10));

        // Instructions/Header
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(0, 10, 20, 10));
        
        JLabel title = new JLabel("Relief Pack Management");
        title.setFont(new Font("Arial", Font.BOLD, 22));
        title.setForeground(CUSTOM_TEAL);
        header.add(title, BorderLayout.NORTH);
        
        JLabel desc = new JLabel("Create new packs from stock or breakdown existing ones.");
        desc.setFont(new Font("Arial", Font.PLAIN, 14));
        desc.setForeground(new Color(100, 100, 100));
        header.add(desc, BorderLayout.SOUTH);
        panel.add(header, BorderLayout.NORTH);

        // Sub-tabs for Repack and Unpack
        JTabbedPane internalTabs = new JTabbedPane();
        internalTabs.setFont(new Font("Arial", Font.BOLD, 13));
        internalTabs.setBackground(Color.WHITE);
        
        // Custom UI for internal tabs to be cleaner
        internalTabs.setUI(new javax.swing.plaf.basic.BasicTabbedPaneUI() {
            @Override
            protected void paintTabBackground(Graphics g, int tabPlacement, int tabIndex, int x, int y, int w, int h, boolean isSelected) {
                if (isSelected) {
                    g.setColor(Color.WHITE);
                    g.fillRect(x, y, w, h);
                } else {
                    g.setColor(new Color(245, 248, 250));
                    g.fillRect(x, y, w, h);
                }
            }
            @Override
            protected void paintContentBorder(Graphics g, int tabPlacement, int selectedIndex) {
                 g.setColor(new Color(230, 235, 240));
                 g.drawRect(0, 0, panel.getWidth(), panel.getHeight());
            }
        });
        
        internalTabs.addTab("REPACK (Produce Packs)", createRepackPanel(null));
        internalTabs.addTab("UNPACK (Break Breakdown)", createUnpackPanel(null));
        
        panel.add(internalTabs, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createRepackPanel(Window parentWindow) {
        JPanel mainWrapper = new JPanel(new BorderLayout());
        mainWrapper.setBackground(Color.WHITE);
        mainWrapper.setBorder(new EmptyBorder(25, 25, 25, 25));

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(Color.WHITE);

        // Section 1: Item Selection
        JPanel section1 = new RoundedPanel(15, new Color(248, 252, 253), new Color(220, 235, 238));
        section1.setLayout(new BorderLayout());
        section1.setBorder(new EmptyBorder(15, 15, 15, 15));
        
        JLabel step1Label = new JLabel("1. SELECT ITEMS FOR PACK");
        step1Label.setFont(new Font("Arial", Font.BOLD, 14));
        step1Label.setForeground(CUSTOM_TEAL);
        section1.add(step1Label, BorderLayout.NORTH);

        repackItemsListPanel = new JPanel();
        repackItemsListPanel.setLayout(new BoxLayout(repackItemsListPanel, BoxLayout.Y_AXIS));
        repackItemsListPanel.setBackground(new Color(248, 252, 253));
        
        refreshRepackList();

        JScrollPane scroll = new JScrollPane(repackItemsListPanel);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setPreferredSize(new Dimension(0, 250));
        section1.add(scroll, BorderLayout.CENTER);
        
        content.add(section1);
        content.add(Box.createVerticalStrut(20));

        // Section 2: Configuration
        JPanel section2 = new RoundedPanel(15, new Color(253, 253, 253), new Color(230, 230, 230));
        section2.setLayout(new GridBagLayout());
        section2.setBorder(new EmptyBorder(20, 20, 20, 20));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.weightx = 1.0;

        JLabel step2Label = new JLabel("2. CONFIGURE PRODUCTION");
        step2Label.setFont(new Font("Arial", Font.BOLD, 14));
        step2Label.setForeground(CUSTOM_TEAL);
        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2;
        section2.add(step2Label, gbc);

        gbc.gridy++; gbc.gridwidth = 1; gbc.weightx = 0;
        section2.add(new JLabel("Pack Name:"), gbc);
        gbc.gridx = 1; gbc.weightx = 1.0;
        JTextField packNameField = new JTextField("Relief Pack (Standard)");
        packNameField.setPreferredSize(new Dimension(0, 35));
        section2.add(packNameField, gbc);

        gbc.gridy++; gbc.gridx = 0; gbc.weightx = 0;
        section2.add(new JLabel("Qty to Produce:"), gbc);
        gbc.gridx = 1; gbc.weightx = 1.0;
        JSpinner packQtySpinner = new JSpinner(new SpinnerNumberModel(1, 1, 1000, 1));
        packQtySpinner.setPreferredSize(new Dimension(100, 35));
        section2.add(packQtySpinner, gbc);

        content.add(section2);
        
        mainWrapper.add(new JScrollPane(content), BorderLayout.CENTER);

        JButton confirmBtn = createStyledButton("CONFIRM REPACK", CUSTOM_TEAL, Color.WHITE);
        confirmBtn.setPreferredSize(new Dimension(0, 50));
        confirmBtn.setFont(new Font("Arial", Font.BOLD, 15));
        confirmBtn.addActionListener(e -> {
            try {
                java.util.Map<Long, Integer> sourceItems = new HashMap<>();
                int packsToMake = (Integer)packQtySpinner.getValue();
                for (ItemSelectionRow row : repackSelectionRows) {
                    if (row.isSelected()) {
                        sourceItems.put(row.itemId, row.getQuantity() * packsToMake);
                    }
                }
                if (sourceItems.isEmpty()) {
                    JOptionPane.showMessageDialog(mainWrapper, "Please select at least one item.");
                    return;
                }
                inventoryService.repack(packNameField.getText(), packsToMake, sourceItems);
                JOptionPane.showMessageDialog(mainWrapper, "Success!");
                if (parentWindow != null) parentWindow.dispose();
                loadInventoryData(true);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(mainWrapper, "Error: " + ex.getMessage());
            }
        });
        mainWrapper.add(confirmBtn, BorderLayout.SOUTH);

        return mainWrapper;
    }

    private JPanel createUnpackPanel(Window parentWindow) {
        JPanel mainWrapper = new JPanel(new BorderLayout());
        mainWrapper.setBackground(Color.WHITE);
        mainWrapper.setBorder(new EmptyBorder(25, 25, 25, 25));

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(Color.WHITE);

        // Section 1: Selection
        JPanel section1 = new RoundedPanel(15, new Color(254, 250, 250), new Color(240, 220, 220));
        section1.setLayout(new GridBagLayout());
        section1.setBorder(new EmptyBorder(20, 20, 20, 20));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.weightx = 1.0;

        JLabel step1Label = new JLabel("1. SELECT PACK TO UNPACK");
        step1Label.setFont(new Font("Arial", Font.BOLD, 14));
        step1Label.setForeground(new Color(196, 26, 26));
        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2;
        section1.add(step1Label, gbc);

        gbc.gridy++; gbc.gridwidth = 2;
        unpackPackCombo = new JComboBox<>();
        unpackPackCombo.setPreferredSize(new Dimension(400, 40));
        unpackPackCombo.setMaximumSize(new Dimension(600, 40));
        refreshUnpackCombo();
        section1.add(unpackPackCombo, gbc);

        // View/Autofill Buttons
        gbc.gridy++; gbc.gridwidth = 1; gbc.fill = GridBagConstraints.NONE;
        gbc.anchor = GridBagConstraints.WEST;
        JButton viewDonBtn = new JButton("VIEW DONATION CONTENTS");
        viewDonBtn.setFont(new Font("Arial", Font.BOLD, 13));
        viewDonBtn.setBackground(new Color(47, 138, 159)); // #2F8A9F
        viewDonBtn.setForeground(Color.WHITE);
        viewDonBtn.setPreferredSize(new Dimension(240, 45));
        viewDonBtn.setVisible(false);
        section1.add(viewDonBtn, gbc);

        gbc.gridx = 1;
        JButton autoFillBtn = new JButton("AUTO-FILL FROM DESCRIPTION");
        autoFillBtn.setFont(new Font("Arial", Font.BOLD, 13));
        autoFillBtn.setBackground(new Color(47, 138, 159)); // #2F8A9F
        autoFillBtn.setForeground(Color.WHITE);
        autoFillBtn.setPreferredSize(new Dimension(240, 45));
        autoFillBtn.setVisible(false);
        section1.add(autoFillBtn, gbc);

        gbc.gridy++; gbc.gridx = 0; gbc.gridwidth = 1; gbc.fill = GridBagConstraints.HORIZONTAL;
        section1.add(new JLabel("Qty to Unpack:"), gbc);
        gbc.gridx = 1;
        JSpinner packQtySpinner = new JSpinner(new SpinnerNumberModel(1, 1, 1000, 1));
        packQtySpinner.setPreferredSize(new Dimension(100, 35));
        section1.add(packQtySpinner, gbc);

        content.add(section1);
        content.add(Box.createVerticalStrut(20));

        // Section 2: Decomposition
        JPanel section2 = new RoundedPanel(15, Color.WHITE, new Color(230, 230, 230));
        section2.setLayout(new BorderLayout(0, 10));
        section2.setBorder(new EmptyBorder(15, 15, 15, 15));

        JLabel step2Label = new JLabel("2. ITEMS TO RETURN TO STOCK");
        step2Label.setFont(new Font("Arial", Font.BOLD, 14));
        section2.add(step2Label, BorderLayout.NORTH);

        DefaultTableModel itemsModel = new DefaultTableModel(new String[]{"Item Name", "Qty per Pack", "Unit"}, 0);
        JTable itemsTable = new JTable(itemsModel);
        itemsTable.setRowHeight(30);
        JScrollPane scroll = new JScrollPane(itemsTable);
        scroll.setPreferredSize(new Dimension(0, 150));
        section2.add(scroll, BorderLayout.CENTER);

        JButton addRowBtn = new JButton("+ Add Custom Item");
        addRowBtn.addActionListener(e -> itemsModel.addRow(new Object[]{"", "1", "pcs"}));
        section2.add(addRowBtn, BorderLayout.SOUTH);

        content.add(section2);
        mainWrapper.add(new JScrollPane(content), BorderLayout.CENTER);

        // Logic for buttons
        unpackPackCombo.addActionListener(e -> {
            String selected = (String) unpackPackCombo.getSelectedItem();
            if (selected == null || unpackStockMap == null) return;

            // 1. Force Max Quantity for easy clearing of batches
            Integer maxStock = unpackStockMap.get(selected);
            if (maxStock != null) {
                packQtySpinner.setModel(new SpinnerNumberModel(maxStock.intValue(), 1, maxStock.intValue(), 1));
            }

            // 2. Force Auto-Fill immediately with better parsing
            String desc = unpackDescMap.get(selected);
            if (desc != null && !desc.isEmpty()) {
                doAutoFill(desc, itemsModel);
            } else {
                itemsModel.setRowCount(0);
            }
            
            // Standard UI updates
            boolean hasDesc = (desc != null && !desc.isEmpty());
            viewDonBtn.setVisible(hasDesc);
            autoFillBtn.setVisible(hasDesc);
            section1.revalidate();
            section1.repaint();
        });

        viewDonBtn.addActionListener(e -> {
            String selected = (String) unpackPackCombo.getSelectedItem();
            JOptionPane.showMessageDialog(mainWrapper, "Expected components per pack:\n" + unpackDescMap.get(selected));
        });

        autoFillBtn.addActionListener(e -> {
            doAutoFill(unpackDescMap.get((String)unpackPackCombo.getSelectedItem()), itemsModel);
        });

        JButton addFromInvBtn = createStyledButton("+ ADD FROM INVENTORY", new Color(70, 70, 70), Color.WHITE);
        addFromInvBtn.setPreferredSize(new Dimension(180, 40));
        addFromInvBtn.setFont(new Font("Arial", Font.BOLD, 11));
        addFromInvBtn.addActionListener(e -> {
            showItemSelectionDialog(itemsModel);
        });
        
        JPanel tableFooter = new JPanel(new FlowLayout(FlowLayout.LEFT));
        tableFooter.setOpaque(false);
        tableFooter.add(addFromInvBtn);
        section2.add(tableFooter, BorderLayout.SOUTH);

        JButton confirmBtn = createStyledButton("BREAKDOWN PACK & RETURN ITEMS TO STOCK", new Color(196, 26, 26), Color.WHITE);
        confirmBtn.setPreferredSize(new Dimension(0, 50));
        confirmBtn.addActionListener(e -> {
            try {
                String selectedStr = (String)unpackPackCombo.getSelectedItem();
                if (selectedStr == null) {
                    JOptionPane.showMessageDialog(mainWrapper, "Please select a pack to breakdown.");
                    return;
                }
                
                Long packId = unpackPackMap.get(selectedStr);
                if (packId == null) {
                    JOptionPane.showMessageDialog(mainWrapper, "Error: Item ID not found. Please try picking the item again.");
                    return;
                }

                int unpackQty = (Integer)packQtySpinner.getValue();
                
                java.util.List<JsonObject> targets = new ArrayList<>();
                for (int i=0; i<itemsModel.getRowCount(); i++) {
                    Object nameObj = itemsModel.getValueAt(i, 0);
                    Object qtyObj = itemsModel.getValueAt(i, 1);
                    Object unitObj = itemsModel.getValueAt(i, 2);
                    
                    if (nameObj == null || nameObj.toString().trim().isEmpty()) continue;
                    
                    JsonObject item = new JsonObject();
                    item.addProperty("item_name", nameObj.toString().trim());
                    
                    int perPack = 1;
                    try {
                        perPack = Integer.parseInt(qtyObj.toString());
                    } catch (Exception ex) {}
                    
                    item.addProperty("quantity", perPack * unpackQty);
                    item.addProperty("unit", unitObj != null ? unitObj.toString() : "pcs");
                    targets.add(item);
                }
                
                if (targets.isEmpty()) {
                    JOptionPane.showMessageDialog(mainWrapper, "No items detected in table. \nPlease use 'Auto-Fill' or manually add items to return to stock.");
                    return;
                }

                String confirmMsg = String.format("Confirming Breakdown:\n- Removed: %d Packs\n- Items to stock: %d unique types\n\nProceed?", unpackQty, targets.size());
                int confirm = JOptionPane.showConfirmDialog(mainWrapper, confirmMsg, "Confirm Unpack", JOptionPane.YES_NO_OPTION);
                
                if (confirm == JOptionPane.YES_OPTION) {
                    inventoryService.unpack(packId, unpackQty, targets);
                    JOptionPane.showMessageDialog(mainWrapper, "Success! Packs removed and items returned to stock.");
                    loadInventoryData(true);
                }
            } catch (Exception ex) { 
                ex.printStackTrace();
                JOptionPane.showMessageDialog(mainWrapper, "Unpack Error: " + ex.getMessage()); 
            }
        });
        mainWrapper.add(confirmBtn, BorderLayout.SOUTH);

        return mainWrapper;
    }


    private void refreshRepackList() {
        if (repackItemsListPanel == null) return;
        repackItemsListPanel.removeAll();
        repackSelectionRows.clear();
        try {
            JsonArray items = inventoryService.getApprovedItems();
            for (int i = 0; i < items.size(); i++) {
                JsonObject obj = items.get(i).getAsJsonObject();
                String name = obj.get("item_name").getAsString();
                // Filter out packs themselves to prevent infinite nesting
                if (name.toUpperCase().contains("PACK")) continue; 
                
                long id = obj.get("item_id").getAsLong();
                int available = obj.get("quantity_on_hand").getAsInt();
                if (available <= 0) continue;
                
                ItemSelectionRow row = new ItemSelectionRow(id, name, available);
                repackSelectionRows.add(row);
                repackItemsListPanel.add(row);
                repackItemsListPanel.add(Box.createVerticalStrut(5));
            }
        } catch (IOException e) { e.printStackTrace(); }
        repackItemsListPanel.revalidate();
        repackItemsListPanel.repaint();
    }

    private void refreshUnpackCombo() {
        if (unpackPackCombo == null) return;
        unpackPackCombo.removeAllItems();
        unpackPackMap.clear();
        unpackDescMap.clear();
        try {
            JsonArray items = inventoryService.getApprovedItems();
            for (int i = 0; i < items.size(); i++) {
                JsonObject obj = items.get(i).getAsJsonObject();
                String name = obj.get("item_name").getAsString();
                
                // Filter for Packs/Bundles with stock (case insensitive)
                String upperName = name.toUpperCase();
                if (upperName.contains("PACK") || upperName.contains("BUNDLE")) {
                    int qty = obj.get("quantity_on_hand").getAsInt();
                    if (qty <= 0) continue;

                    StringBuilder labelBuilder = new StringBuilder();
                    if (obj.has("donation_reference_id") && !obj.get("donation_reference_id").isJsonNull()) {
                        labelBuilder.append("[Ref #").append(obj.get("donation_reference_id").getAsLong()).append("] ");
                    }
                    
                    String displayName = name;
                    String desc = null;

                    // 1. Clean up the display label
                    String lower = displayName.toLowerCase();
                    if (lower.contains("contains:")) {
                        displayName = displayName.substring(lower.indexOf("contains:") + 9).trim();
                    } else if (lower.startsWith("manual repack")) {
                        displayName = displayName.substring(13).trim();
                        if (displayName.startsWith(":")) displayName = displayName.substring(1).trim();
                    }
                    
                    // 2. Extract joined Donation info for deeper contents
                    if (obj.has("donations") && !obj.get("donations").isJsonNull()) {
                        JsonObject don = null;
                        if (obj.get("donations").isJsonObject()) don = obj.getAsJsonObject("donations");
                        else if (obj.get("donations").isJsonArray() && obj.getAsJsonArray("donations").size() > 0) {
                            don = obj.getAsJsonArray("donations").get(0).getAsJsonObject();
                        }
                        
                        if (don != null && don.has("item_description") && !don.get("item_description").isJsonNull()) {
                            desc = don.get("item_description").getAsString();
                        }
                    }
                    
                    labelBuilder.append(displayName).append("  (").append(qty).append(" available)");
                    String label = labelBuilder.toString();
                    
                    unpackPackCombo.addItem(label);
                    unpackPackMap.put(label, obj.get("item_id").getAsLong());
                    unpackStockMap.put(label, qty);
                    
                    // Fallback to the record name itself if the description is missing
                    String finalDesc = (desc != null && !desc.isEmpty()) ? desc : name;
                    unpackDescMap.put(label, finalDesc);
                }
            }
            
            // ⭐ Trigger initial selection logic for the first item
            if (unpackPackCombo.getItemCount() > 0) {
                unpackPackCombo.setSelectedIndex(-1);
                unpackPackCombo.setSelectedIndex(0);
            }
        } catch (IOException e) { e.printStackTrace(); }
    }

    private class ItemSelectionRow extends JPanel {
        long itemId;
        JCheckBox checkBox;
        JSpinner qtySpinner;

        public ItemSelectionRow(long id, String name, int available) {
            this.itemId = id;
            setLayout(new BorderLayout());
            setOpaque(true);
            setBackground(Color.WHITE);
            setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(240, 240, 240), 1),
                new EmptyBorder(8, 12, 8, 12)
            ));
            
            JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
            left.setOpaque(false);
		    checkBox = new JCheckBox(name);
            checkBox.setOpaque(false);
            checkBox.setFont(new Font("Arial", Font.BOLD, 13));
		    left.add(checkBox);
            
            JLabel stockLabel = new JLabel("(" + available + " in stock)");
            stockLabel.setFont(new Font("Arial", Font.ITALIC, 11));
            stockLabel.setForeground(Color.GRAY);
            left.add(stockLabel);
            add(left, BorderLayout.WEST);
		    
            JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
            right.setOpaque(false);
		    JLabel perLabel = new JLabel("Qty/Pack:");
            perLabel.setFont(new Font("Arial", Font.PLAIN, 12));
		    right.add(perLabel);
		    
		    qtySpinner = new JSpinner(new SpinnerNumberModel(1, 1, available, 1));
		    qtySpinner.setPreferredSize(new Dimension(70, 28));
		    right.add(qtySpinner);
		    add(right, BorderLayout.EAST);
		}
		public boolean isSelected() { return checkBox.isSelected(); }
		public int getQuantity() { return (Integer)qtySpinner.getValue(); }
    }
    private void showItemSelectionDialog(DefaultTableModel targetModel) {
        JDialog diag = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Select Item from Inventory", true);
        diag.setLayout(new BorderLayout());
        diag.setSize(400, 500);
        diag.setLocationRelativeTo(this);

        DefaultListModel<String> lModel = new DefaultListModel<>();
        JList<String> list = new JList<>(lModel);
        list.setFont(new Font("Arial", Font.PLAIN, 13));
        
        try {
            JsonArray items = inventoryService.getApprovedItems();
            for (int i=0; i<items.size(); i++) {
                JsonObject obj = items.get(i).getAsJsonObject();
                String name = obj.get("item_name").getAsString();
                if (!name.toUpperCase().contains("PACK") && !name.toUpperCase().contains("BUNDLE")) {
                    lModel.addElement(name + " (" + (obj.has("unit") ? obj.get("unit").getAsString() : "pcs") + ")");
                }
            }
        } catch (Exception e) {}

        list.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                if (evt.getClickCount() == 2) {
                    String sel = list.getSelectedValue();
                    if (sel != null) {
                        String n = sel.substring(0, sel.lastIndexOf(" ("));
                        String u = sel.substring(sel.lastIndexOf(" (") + 2, sel.length()-1);
                        targetModel.addRow(new Object[]{n, "1", u});
                        diag.dispose();
                    }
                }
            }
        });

        diag.add(new JScrollPane(list), BorderLayout.CENTER);
        JButton close = new JButton("Close");
        close.addActionListener(a -> diag.dispose());
        diag.add(close, BorderLayout.SOUTH);
        diag.setVisible(true);
    }

    private void doAutoFill(String desc, DefaultTableModel model) {
        if (desc == null || desc.isEmpty()) return;
        model.setRowCount(0);
        
        String cleanDesc = desc;
        // Strip out "Manual Repack contains:" if it's there
        String lowerDesc = cleanDesc.toLowerCase();
        if (lowerDesc.contains("contains:")) {
            cleanDesc = cleanDesc.substring(lowerDesc.indexOf("contains:") + 9).trim();
        } else if (lowerDesc.startsWith("manual repack")) {
            cleanDesc = cleanDesc.substring(13).trim();
            if (cleanDesc.startsWith(":")) cleanDesc = cleanDesc.substring(1).trim();
        }
        
        for (String line : cleanDesc.split("[,;\n]")) {
            line = line.trim();
            if (line.isEmpty()) continue;
            
            // Regex: 1=Quantity, 2=Unit, 3=Name
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("^(\\d+)\\s*([a-zA-Z]*)\\s*(.*)$").matcher(line);
            
            if (m.find()) {
                String qty = m.group(1);
                String unit = m.group(2).trim();
                String name = m.group(3).trim();
                
                // Handling combined strings like "10Rice"
                if (name.isEmpty() && !unit.isEmpty()) {
                    name = unit;
                    unit = "pcs";
                }
                
                if (unit.isEmpty()) unit = "pcs";
                model.addRow(new Object[]{name, qty, unit});
            } else {
                model.addRow(new Object[]{line, "1", "pcs"});
            }
        }
    }
}

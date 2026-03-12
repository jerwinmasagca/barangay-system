package com.barangay.pages;

import com.barangay.utils.GradientPanel;
import com.barangay.utils.UIHelper;
import com.barangay.services.DonationService;
import com.barangay.models.Donation;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.*;
import java.awt.*;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.ArrayList;
import com.barangay.components.DatePicker;

public class DonationsPage extends GradientPanel {
	private static final long serialVersionUID = 1L;
	
	// Define custom colors (same as ApprovalPage)
	private static final Color CUSTOM_BLUE = Color.decode("#2F8A9F");
	
	// ⭐ Table models and components for dynamic updates
	public DefaultTableModel incomingTableModel;
	public DefaultTableModel vettedTableModel;
    public DefaultTableModel moneyConversionTableModel;
	public JTable incomingTable;
	public JTable vettedTable;
    public JTable moneyConversionTable;
	
	public final DonationService donationService;
	public final Map<Integer, Long> incomingRowToIdMap = new HashMap<>();
	public final Map<Integer, Long> vettedRowToIdMap = new HashMap<>();
    public final Map<Integer, Long> moneyRowToIdMap = new HashMap<>();

    // Map to store full donation objects for easy access
    private final Map<Long, Donation> donationCache = new HashMap<>();
	private final Map<String, String> donorNameCache = new HashMap<>();

	// Pagination variables
	private int currentVettedPage = 1;
	private final int rowsPerVettedPage = 10;
    private JComboBox<String> incomingFromDateCombo;
    private JComboBox<String> incomingToDateCombo;
    private JComboBox<String> vettedFromDateCombo;
    private JComboBox<String> vettedToDateCombo;
    private List<Object[]> allIncomingData = new ArrayList<>();
    private List<Object[]> allVettedHistory = new ArrayList<>();
    private List<Object[]> filteredVettedHistory = new ArrayList<>();
	private JPanel vettedPaginationPanel;
    private JTextField vettedSearchField;
    private JTextField incomingSearchField;
    private final String SEARCH_PLACEHOLDER = "Search Items";

	// =======================
	// ROUNDED PANEL HELPER
	// =======================
	public static class RoundedPanel extends JPanel {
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

			// Draw border
			g2.setColor(new Color(224, 224, 224)); // #e0e0e0
			g2.setStroke(new BasicStroke(1));
			g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);

			g2.dispose();
			super.paintComponent(g);
		}
	}

	// =======================
	// ROUNDED SCROLL PANE HELPER
	// =======================
	public static class RoundedScrollPane extends JScrollPane {
		private static final long serialVersionUID = 1L;
		private final int radius;

		public RoundedScrollPane(JTable table, int radius) {
			super(table);
			this.radius = radius;
			setOpaque(false);
			getViewport().setOpaque(false);
			setBorder(new EmptyBorder(15, 15, 15, 15));
		}

		@Override
		protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

			g2.setColor(Color.WHITE);
			g2.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);

			g2.dispose();
			super.paintComponent(g);
		}

		@Override
		protected void paintBorder(Graphics g) {
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

			g2.setColor(new Color(224, 224, 224));
			g2.setStroke(new BasicStroke(1));
			g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);

			g2.dispose();
		}
	}

	// =======================
	// ROUNDED TABLE HEADER RENDERER
	// =======================
	public static class RoundedHeaderRenderer extends DefaultTableCellRenderer {
		private static final long serialVersionUID = 1L;
		private final Color backgroundColor;
		private final int radius;
		private final JPanel renderPanel;
		private final JLabel label;

		public RoundedHeaderRenderer(Color backgroundColor, int radius) {
			this.backgroundColor = backgroundColor;
			this.radius = radius;
			setHorizontalAlignment(JLabel.CENTER);
			
			label = new JLabel();
			label.setOpaque(false);
			label.setForeground(Color.WHITE);
			label.setFont(new Font("Arial", Font.BOLD, 13));
			label.setHorizontalAlignment(JLabel.CENTER);
			
			renderPanel = new JPanel(new BorderLayout()) {
				@Override
				protected void paintComponent(Graphics g) {
					Graphics2D g2 = (Graphics2D) g.create();
					g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
					g2.setColor(backgroundColor);
					
					// Get column index from client property (set in getTableCellRendererComponent)
					Object colObj = getClientProperty("column_index");
					Object countObj = getClientProperty("column_count");
					int column = (colObj instanceof Integer) ? (Integer) colObj : -1;
					int count = (countObj instanceof Integer) ? (Integer) countObj : 0;

					if (column == 0) {
						g2.fillRoundRect(0, 0, getWidth(), getHeight() + radius, radius, radius);
					} else if (column == count - 1) {
						g2.fillRoundRect(0, 0, getWidth(), getHeight() + radius, radius, radius);
					} else {
						g2.fillRect(0, 0, getWidth(), getHeight());
					}
					g2.dispose();
					super.paintComponent(g);
				}
			};
			renderPanel.add(label, BorderLayout.CENTER);
			renderPanel.setOpaque(false);
		}

		@Override
		public Component getTableCellRendererComponent(JTable table, Object value,
				boolean isSelected, boolean hasFocus, int row, int column) {
			
			label.setText(value != null ? value.toString() : "");
			renderPanel.putClientProperty("column_index", column);
			renderPanel.putClientProperty("column_count", table.getColumnCount());
			
			return renderPanel;
		}
	}

	public DonationsPage() {
		setLayout(new BorderLayout());

		JPanel wrapper = new JPanel(new BorderLayout());
		wrapper.setOpaque(false);
		wrapper.setBorder(new EmptyBorder(20, 20, 20, 20));

		JLabel pageTitle = new JLabel("DONATIONS DASHBOARD");
		pageTitle.setFont(new Font("Arial", Font.BOLD, 24));
		pageTitle.setBorder(new EmptyBorder(0, 0, 20, 0));
		wrapper.add(pageTitle, BorderLayout.NORTH);

		// ⭐ Create light blue background container
		JPanel blueContainer = new JPanel(new BorderLayout());
		blueContainer.setBackground(new Color(232, 244, 248)); // #E8F4F8
		blueContainer.setBorder(new EmptyBorder(20, 20, 20, 20));
		
		// ⭐ Create tabbed interface inside the blue container
		JTabbedPane tabbedPane = new JTabbedPane();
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
		
		// Create the three tabs
		JPanel incomingTab = createIncomingDonationsTable();
		JPanel historyTab = createVettedDonationsTable();
        JPanel moneyTab = createMoneyConversionTable();
		
		// Add tabs to the tabbed pane
		tabbedPane.addTab("Incoming Donations", incomingTab);
        tabbedPane.addTab("Money Conversion", moneyTab);
		tabbedPane.addTab("Donation History", historyTab);
		
		// Add tabbed pane to blue container
		blueContainer.add(tabbedPane, BorderLayout.CENTER);
		
		wrapper.add(blueContainer, BorderLayout.CENTER);

		JScrollPane scrollPane = new JScrollPane(wrapper);
		scrollPane.setBorder(null);
		scrollPane.setOpaque(false);
		scrollPane.getViewport().setOpaque(false);
		scrollPane.getVerticalScrollBar().setUnitIncrement(16);

		add(scrollPane, BorderLayout.CENTER);

		this.donationService = DonationService.getInstance();

		// Initial load
		loadDonationData();
		
		// ⭐ Real-time refresh every 20 seconds
		new Timer(20000, e -> {
			// Only refresh if showing AND not already loading
			if (isShowing() && getCursor().getType() != Cursor.WAIT_CURSOR) {
				loadDonationData();
			}
		}).start();
	}

	private boolean isLoading = false;
	public void loadDonationData() {
		if (isLoading) return;
		isLoading = true;

		setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
		
		new SwingWorker<Map<String, Object>, Void>() {
			@Override
			protected Map<String, Object> doInBackground() throws Exception {
				Map<String, Object> results = new HashMap<>();
				
				// 1. Fetch data for Incoming (Pending)
				List<Object[]> incomingRows = new ArrayList<>();
				Map<Integer, Long> incomingMap = new HashMap<>();
				
				// Batch fetch service data
				JsonArray pendingItems = donationService.getDonationItemsByStatus("Pending");
				JsonArray pendingDonations = donationService.getDonationsByStatus("Pending");
				
				List<Object[]> pendingList = new ArrayList<>();
				
				// Add Items
				for (int i = 0; i < pendingItems.size(); i++) {
					JsonObject itemObj = pendingItems.get(i).getAsJsonObject();
					JsonObject dObj = itemObj.getAsJsonObject("donations");
					Donation d = Donation.fromJson(dObj);
					
					// Use pre-fetched donor name from joined profiles
					String donorName = "Anonymous";
					if (!Boolean.TRUE.equals(d.getIsAnonymous())) {
						if (dObj.has("profiles") && !dObj.get("profiles").isJsonNull()) {
							donorName = dObj.getAsJsonObject("profiles").get("full_name").getAsString();
						} else {
							donorName = fetchDonorName(d.getDonorId());
						}
					}
					String dateStr = d.getCreatedAt() != null ? d.getCreatedAt().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd")) : "N/A";
					String itemName = itemObj.has("item_name") && !itemObj.get("item_name").isJsonNull() ? itemObj.get("item_name").getAsString() : "Unknown";
					String qty = itemObj.has("quantity") && !itemObj.get("quantity").isJsonNull() ? itemObj.get("quantity").getAsString() : "0";
					String unit = itemObj.has("unit") && !itemObj.get("unit").isJsonNull() ? itemObj.get("unit").getAsString() : "";
					String qtyDisplay = unit.isEmpty() ? qty : qty + " " + unit;
					
					String sortKey = dObj.has("updated_at") && !dObj.get("updated_at").isJsonNull() ? dObj.get("updated_at").getAsString() : 
								    (dObj.has("last_updated") && !dObj.get("last_updated").isJsonNull() ? dObj.get("last_updated").getAsString() : 
								    (dObj.has("created_at") && !dObj.get("created_at").isJsonNull() ? dObj.get("created_at").getAsString() : 
									String.format("%020d", d.getDonationId())));
									
					pendingList.add(new Object[]{ donorName, itemName, qtyDisplay, dateStr, "ACTIONS", d.getDonationId(), sortKey });
				}
				
				// Add Cash
				for (int i = 0; i < pendingDonations.size(); i++) {
					JsonObject dObj = pendingDonations.get(i).getAsJsonObject();
					long dId = dObj.get("donation_id").getAsLong();
					
					boolean exists = false;
					for (Object[] r : pendingList) { if (r[5].equals(dId)) { exists = true; break; } }
					if (exists) continue;
					
					Donation d = Donation.fromJson(dObj);
					if ("Money".equalsIgnoreCase(d.getType()) || d.getAmount() != null) {
						String donorName = "Anonymous";
						if (!Boolean.TRUE.equals(d.getIsAnonymous())) {
							if (dObj.has("profiles") && !dObj.get("profiles").isJsonNull()) {
								donorName = dObj.getAsJsonObject("profiles").get("full_name").getAsString();
							} else {
								donorName = fetchDonorName(d.getDonorId());
							}
						}
						String dateStr = d.getCreatedAt() != null ? d.getCreatedAt().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd")) : "N/A";
						String amountDisplay = "₱" + String.format("%.2f", d.getAmount() != null ? d.getAmount() : 0.0);
						
						String sortKey = dObj.has("updated_at") && !dObj.get("updated_at").isJsonNull() ? dObj.get("updated_at").getAsString() : 
										(dObj.has("last_updated") && !dObj.get("last_updated").isJsonNull() ? dObj.get("last_updated").getAsString() : 
										(dObj.has("created_at") && !dObj.get("created_at").isJsonNull() ? dObj.get("created_at").getAsString() : 
										String.format("%020d", d.getDonationId())));
										
						pendingList.add(new Object[]{ donorName, "Cash Donation", amountDisplay, dateStr, "ACTIONS", d.getDonationId(), sortKey });
					}
				}
				
				// Sort Pending
				pendingList.sort((a, b) -> ((String)b[6]).compareTo((String)a[6]));
				for (int i = 0; i < pendingList.size(); i++) {
					Object[] row = pendingList.get(i);
					incomingRows.add(row); // KEEP FULL ROW for filtering (it has 7 elements, index 5 is ID)
					incomingMap.put(i, (Long)row[5]);
				}
				results.put("incomingRows", incomingRows);
				results.put("incomingMap", incomingMap);
				
				// 2. Fetch data for Money Conversion
				List<Object[]> moneyRowsResult = new ArrayList<>();
				Map<Integer, Long> moneyMapResult = new HashMap<>();
				JsonArray allApproved = donationService.getDonationsByStatus("Approved");
				
				List<Object[]> moneyList = new ArrayList<>();
				for (int i = 0; i < allApproved.size(); i++) {
					JsonObject dObj = allApproved.get(i).getAsJsonObject();
					Donation d = Donation.fromJson(dObj);
					if (d.getAmount() != null && d.getAmount() > 0) {
						String donorName = "Anonymous";
						if (!Boolean.TRUE.equals(d.getIsAnonymous())) {
							if (dObj.has("profiles") && !dObj.get("profiles").isJsonNull()) {
								donorName = dObj.getAsJsonObject("profiles").get("full_name").getAsString();
							} else {
								donorName = fetchDonorName(d.getDonorId());
							}
						}
						String dateStr = d.getCreatedAt() != null ? d.getCreatedAt().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd")) : "N/A";
						String amountDisplay = "₱" + String.format("%.2f", d.getAmount());
						
						String sortKey = dObj.has("updated_at") && !dObj.get("updated_at").isJsonNull() ? dObj.get("updated_at").getAsString() : 
										(dObj.has("last_updated") && !dObj.get("last_updated").isJsonNull() ? dObj.get("last_updated").getAsString() : 
										(dObj.has("created_at") && !dObj.get("created_at").isJsonNull() ? dObj.get("created_at").getAsString() : 
										String.format("%020d", d.getDonationId())));
										
						moneyList.add(new Object[]{ donorName, amountDisplay, dateStr, "CONVERT", d.getDonationId(), sortKey });
					}
				}
				// Sort Money
				moneyList.sort((a, b) -> ((String)b[5]).compareTo((String)a[5]));
				for (int i = 0; i < moneyList.size(); i++) {
					Object[] row = moneyList.get(i);
					moneyRowsResult.add(row); // Keep full row
					moneyMapResult.put(i, (Long)row[4]);
				}
				results.put("moneyRows", moneyRowsResult);
				results.put("moneyMap", moneyMapResult);
				
				// 3. Fetch data for Vetted History (Approved + Rejected)
				List<Object[]> historyEntries = new ArrayList<>();
				JsonArray appItems = donationService.getDonationItemsByStatus("Approved");
				JsonArray rejItems = donationService.getDonationItemsByStatus("Rejected");
				
				JsonArray approvedHist = allApproved; // Reuse from earlier fetch
				JsonArray rejectedHist = donationService.getDonationsByStatus("Rejected");
				
				JsonArray combinedItems = new JsonArray();
				combinedItems.addAll(appItems);
				combinedItems.addAll(rejItems);
				
				for (int i = 0; i < combinedItems.size(); i++) {
					JsonObject itemObj = combinedItems.get(i).getAsJsonObject();
					JsonObject dObj = itemObj.getAsJsonObject("donations");
					Donation d = Donation.fromJson(dObj);
					
					String donorName = "Anonymous";
					if (!Boolean.TRUE.equals(d.getIsAnonymous())) {
						if (dObj.has("profiles") && !dObj.get("profiles").isJsonNull()) {
							donorName = dObj.getAsJsonObject("profiles").get("full_name").getAsString();
						} else {
							donorName = fetchDonorName(d.getDonorId());
						}
					}
					String dateStr = d.getCreatedAt() != null ? d.getCreatedAt().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd")) : "N/A";
					String itemName = itemObj.has("item_name") && !itemObj.get("item_name").isJsonNull() ? itemObj.get("item_name").getAsString() : "Unknown";
					String qty = itemObj.has("quantity") && !itemObj.get("quantity").isJsonNull() ? itemObj.get("quantity").getAsString() : "0";
					String unit = itemObj.has("unit") && !itemObj.get("unit").isJsonNull() ? itemObj.get("unit").getAsString() : "";
					String qtyDisplay = unit.isEmpty() ? qty : qty + " " + unit;
					
					String rawNotes = d.getAdminNotes() != null ? d.getAdminNotes() : "";
					String actionTime = "";
					String displayNotes = rawNotes;
					if (rawNotes.startsWith("[ACTION_TIME:")) {
						int end = rawNotes.indexOf("]");
						if (end > 13) {
							actionTime = rawNotes.substring(13, end);
							displayNotes = rawNotes.substring(end + 1).trim();
						}
					}

					String sortKey = !actionTime.isEmpty() ? actionTime : 
								    (dObj.has("updated_at") && !dObj.get("updated_at").isJsonNull() ? dObj.get("updated_at").getAsString() : 
								    (dObj.has("last_updated") && !dObj.get("last_updated").isJsonNull() ? dObj.get("last_updated").getAsString() : 
								    (dObj.has("created_at") && !dObj.get("created_at").isJsonNull() ? dObj.get("created_at").getAsString() : 
									String.format("%020d", d.getDonationId()))));

					historyEntries.add(new Object[]{ 
						donorName, itemName, qtyDisplay, dateStr, d.getStatus(), displayNotes,
						d.getDonationId(), sortKey
					});
				}
				
				// Add Cash Donations
				JsonArray allApprovedHist = allApproved;
				JsonArray allRejectedHist = donationService.getDonationsByStatus("Rejected");
				JsonArray processedHist = new JsonArray();
				processedHist.addAll(approvedHist);
				processedHist.addAll(rejectedHist);
				
				for (int i = 0; i < processedHist.size(); i++) {
					JsonObject dObj = processedHist.get(i).getAsJsonObject();
					long dId = dObj.get("donation_id").getAsLong();
					
					boolean alreadyInHistory = false;
					for (Object[] row : historyEntries) { if (row[6].equals(dId)) { alreadyInHistory = true; break; } }
					
					if (!alreadyInHistory) {
						Donation d = Donation.fromJson(dObj);
						String donorName = "Anonymous";
						if (!Boolean.TRUE.equals(d.getIsAnonymous())) {
							if (dObj.has("profiles") && !dObj.get("profiles").isJsonNull()) {
								donorName = dObj.getAsJsonObject("profiles").get("full_name").getAsString();
							} else {
								donorName = fetchDonorName(d.getDonorId());
							}
						}
						String dateStr = d.getCreatedAt() != null ? d.getCreatedAt().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd")) : "N/A";
						String amountDisplay = "₱" + String.format("%.2f", d.getAmount() != null ? d.getAmount() : 0.0);
						
						String rawNotes = d.getAdminNotes() != null ? d.getAdminNotes() : "";
						String actionTime = "";
						String displayNotes = rawNotes;
						if (rawNotes.startsWith("[ACTION_TIME:")) {
							int end = rawNotes.indexOf("]");
							if (end > 13) {
								actionTime = rawNotes.substring(13, end);
								displayNotes = rawNotes.substring(end + 1).trim();
							}
						}

						String sortKey = !actionTime.isEmpty() ? actionTime : 
									    (dObj.has("updated_at") && !dObj.get("updated_at").isJsonNull() ? dObj.get("updated_at").getAsString() : 
									    (dObj.has("last_updated") && !dObj.get("last_updated").isJsonNull() ? dObj.get("last_updated").getAsString() : 
									    (dObj.has("created_at") && !dObj.get("created_at").isJsonNull() ? dObj.get("created_at").getAsString() : 
										String.format("%020d", d.getDonationId()))));

						historyEntries.add(new Object[]{
							donorName, "Cash Donation", amountDisplay, dateStr, d.getStatus(), displayNotes,
							d.getDonationId(), sortKey
						});
					}
				}
				
				// ⭐ FINAL SORT: Sort the entire history by recent actions (sortKey)
				historyEntries.sort((a, b) -> ((String)b[7]).compareTo((String)a[7]));
				
				results.put("historyEntries", historyEntries);
				return results;
			}
			
			@Override
			protected void done() {
				try {
					Map<String, Object> data = get();
					
					// 🚀 Batch UI Updates on EDT
					SwingUtilities.invokeLater(() -> {
						// Update Incoming
						allIncomingData = (List<Object[]>) data.get("incomingRows");
						incomingRowToIdMap.clear();
						Map<Integer, Long> incomingMap = (Map<Integer, Long>) data.get("incomingMap");
						if (incomingMap != null) {
							for (int i = 0; i < allIncomingData.size(); i++) {
								incomingRowToIdMap.put(i, incomingMap.get(i));
							}
						}
						filterIncomingTable(); // Apply current filters
						
						moneyConversionTableModel.setRowCount(0);
						moneyRowToIdMap.clear();
						List<Object[]> moneyRows = (List<Object[]>) data.get("moneyRows");
						Map<Integer, Long> mnyMap = (Map<Integer, Long>) data.get("moneyMap");
						for (int i = 0; i < moneyRows.size(); i++) {
							Object[] row = moneyRows.get(i);
							Object[] displayRow = new Object[4];
							System.arraycopy(row, 0, displayRow, 0, 4);
							moneyConversionTableModel.addRow(displayRow);
							moneyRowToIdMap.put(i, mnyMap.get(i));
						}
						
						allVettedHistory = (List<Object[]>) data.get("historyEntries");
						refreshVettedTableDisplay();
						setCursor(Cursor.getDefaultCursor());
						isLoading = false;
					});
				} catch (Exception e) {
					e.printStackTrace();
					setCursor(Cursor.getDefaultCursor());
					isLoading = false;
				}
			}
		}.execute();
	}
	
	// fetchDonorName is used by fetchDataByStatus
	
	private String fetchDonorName(String donorId) {
		if (donorId == null) return "Unknown";
		if (donorNameCache.containsKey(donorId)) return donorNameCache.get(donorId);
		
		try {
			JsonObject profile = donationService.getDonorInfo(donorId);
			if (profile != null && profile.has("full_name") && !profile.get("full_name").isJsonNull()) {
				String name = profile.get("full_name").getAsString();
				donorNameCache.put(donorId, name);
				return name;
			}
		} catch (Exception e) {
			// ignore
		}
		String fallback = "Donor #" + (donorId.length() > 5 ? donorId.substring(0, 5) : donorId);
		return fallback;
	}
	
	public Long getDonationIdAt(int row, boolean isIncoming) {
		return isIncoming ? incomingRowToIdMap.get(row) : vettedRowToIdMap.get(row);
	}

	// ======================================================
	// HISTORICAL PAGINATION LOGIC
	// ======================================================
	private void refreshVettedTableDisplay() {
		if (vettedTableModel == null) return;
		vettedTableModel.setRowCount(0);
		vettedRowToIdMap.clear();

        // Apply Filters (Search + Date Range)
        String searchText = vettedSearchField.getText().trim();
        String fromDate = (vettedFromDateCombo != null) ? vettedFromDateCombo.getSelectedItem().toString() : "";
        String toDate = (vettedToDateCombo != null) ? vettedToDateCombo.getSelectedItem().toString() : "";

        filteredVettedHistory = new ArrayList<>();
        String lowerSearch = searchText.equals(SEARCH_PLACEHOLDER) ? "" : searchText.toLowerCase();
        
        for (Object[] row : allVettedHistory) {
            // 1. Search Filter
            boolean searchMatch = lowerSearch.isEmpty();
            if (!searchMatch) {
                for (int i = 0; i < 6; i++) {
                    if (row[i] != null && row[i].toString().toLowerCase().contains(lowerSearch)) {
                        searchMatch = true;
                        break;
                    }
                }
            }

            // 2. Date Filter
            boolean dateMatch = true;
            String rowDate = row[3].toString(); // Date column
            if (!rowDate.equals("N/A")) {
                if (!fromDate.equals("From: mm/dd/yy") && rowDate.compareTo(fromDate) < 0) dateMatch = false;
                if (!toDate.equals("To: mm/dd/yy") && rowDate.compareTo(toDate) > 0) dateMatch = false;
            }

            if (searchMatch && dateMatch) {
                filteredVettedHistory.add(row);
            }
        }

		int start = (currentVettedPage - 1) * rowsPerVettedPage;
		int end = Math.min(start + rowsPerVettedPage, filteredVettedHistory.size());

		for (int i = start; i < end; i++) {
			Object[] fullRow = filteredVettedHistory.get(i);
			// Only add first 6 columns to the table model
			Object[] displayRow = new Object[6];
			System.arraycopy(fullRow, 0, displayRow, 0, 6);
			vettedTableModel.addRow(displayRow);
			
			// Map the current visible row index to the ID stored at fullRow[6]
			vettedRowToIdMap.put(vettedTableModel.getRowCount() - 1, (Long)fullRow[6]);
		}
		
		updateVettedPaginationControls();
	}

	private void updateVettedPaginationControls() {
		if (vettedPaginationPanel == null) return;
		vettedPaginationPanel.removeAll();

		int totalPages = (int) Math.ceil((double) filteredVettedHistory.size() / rowsPerVettedPage);
		if (totalPages <= 0) totalPages = 1;

		// Prev Button
		JLabel prev = new JLabel("<");
		prev.setFont(new Font("Arial", Font.BOLD, 16));
		prev.setForeground(CUSTOM_BLUE);
		prev.setCursor(new Cursor(Cursor.HAND_CURSOR));
		prev.addMouseListener(new java.awt.event.MouseAdapter() {
			@Override public void mouseClicked(java.awt.event.MouseEvent e) {
				if (currentVettedPage > 1) {
					currentVettedPage--;
					refreshVettedTableDisplay();
				}
			}
		});
		vettedPaginationPanel.add(prev);
		vettedPaginationPanel.add(Box.createHorizontalStrut(10));

		// Page Numbers
		for (int i = 1; i <= totalPages; i++) {
			final int pgNum = i;
			JLabel pg = new JLabel(String.valueOf(i));
			pg.setFont(new Font("Arial", Font.BOLD, 13));
			pg.setPreferredSize(new Dimension(30, 30));
			pg.setHorizontalAlignment(SwingConstants.CENTER);
			pg.setCursor(new Cursor(Cursor.HAND_CURSOR));

			if (i == currentVettedPage) {
				pg.setOpaque(true);
				pg.setBackground(CUSTOM_BLUE);
				pg.setForeground(Color.WHITE);
			} else {
				pg.setForeground(CUSTOM_BLUE);
			}

			pg.addMouseListener(new java.awt.event.MouseAdapter() {
				@Override public void mouseClicked(java.awt.event.MouseEvent e) {
					currentVettedPage = pgNum;
					refreshVettedTableDisplay();
				}
			});
			vettedPaginationPanel.add(pg);
			vettedPaginationPanel.add(Box.createHorizontalStrut(5));
		}

		// Next Button
		vettedPaginationPanel.add(Box.createHorizontalStrut(5));
		JLabel next = new JLabel(">");
		next.setFont(new Font("Arial", Font.BOLD, 16));
		next.setForeground(CUSTOM_BLUE);
		next.setCursor(new Cursor(Cursor.HAND_CURSOR));
		next.addMouseListener(new java.awt.event.MouseAdapter() {
			@Override public void mouseClicked(java.awt.event.MouseEvent e) {
				if (currentVettedPage < (int) Math.ceil((double) filteredVettedHistory.size() / rowsPerVettedPage)) {
					currentVettedPage++;
					refreshVettedTableDisplay();
				}
			}
		});
		vettedPaginationPanel.add(next);

		vettedPaginationPanel.revalidate();
		vettedPaginationPanel.repaint();
	}
	
	public DonationService getDonationService() {
		return donationService;
	}

	/* ======================================================
	   FIRST TABLE — Incoming Donations Awaiting Vetting
	   ====================================================== */
	private JPanel createIncomingDonationsTable() {
		JPanel panel = new JPanel(new BorderLayout());
		panel.setBackground(new Color(232, 244, 248));
		panel.setBorder(new EmptyBorder(20, 20, 20, 20));

		// Title
		JLabel titleLabel = new JLabel("Incoming Donations Awaiting Vetting");
		titleLabel.setFont(new Font("Arial", Font.BOLD, 16));
		titleLabel.setBorder(new EmptyBorder(0, 0, 15, 0));
		panel.add(titleLabel, BorderLayout.NORTH);

		// Filter Panel (Search + Date filters + Buttons)
		JPanel filterPanel = new JPanel(new BorderLayout(10, 0));
		filterPanel.setBackground(new Color(232, 244, 248));
		filterPanel.setBorder(new EmptyBorder(0, 0, 15, 0));

		// Left: Search field
		JPanel leftPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
		leftPanel.setBackground(new Color(232, 244, 248));
		
        // Refactored Search Bar with separate icon and field
        RoundedPanel searchContainer = new RoundedPanel(20);
        searchContainer.setBackground(Color.WHITE);
        searchContainer.setLayout(new BorderLayout());
        searchContainer.setPreferredSize(new Dimension(300, 40));
        
        JLabel searchIcon = new JLabel(" 🔍 ");
        searchIcon.setForeground(Color.GRAY);
        searchIcon.setBorder(new EmptyBorder(0, 10, 0, 5));
        
        incomingSearchField = new JTextField(SEARCH_PLACEHOLDER);
        incomingSearchField.setFont(new Font("Arial", Font.PLAIN, 13));
        incomingSearchField.setForeground(Color.GRAY);
        incomingSearchField.setOpaque(false);
        incomingSearchField.setBorder(new EmptyBorder(0, 5, 0, 10));
        
        incomingSearchField.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusGained(java.awt.event.FocusEvent e) {
                if (incomingSearchField.getText().equals(SEARCH_PLACEHOLDER)) {
                    incomingSearchField.setText("");
                    incomingSearchField.setForeground(Color.BLACK);
                }
            }
            @Override
            public void focusLost(java.awt.event.FocusEvent e) {
                if (incomingSearchField.getText().isEmpty()) {
                    incomingSearchField.setText(SEARCH_PLACEHOLDER);
                    incomingSearchField.setForeground(Color.GRAY);
                }
            }
        });

        // ⭐ Add search listener
        incomingSearchField.addKeyListener(new java.awt.event.KeyAdapter() {
            @Override
            public void keyReleased(java.awt.event.KeyEvent e) {
                filterIncomingTable();
            }
        });

        searchContainer.add(searchIcon, BorderLayout.WEST);
        searchContainer.add(incomingSearchField, BorderLayout.CENTER);
        leftPanel.add(searchContainer);

		// Right: Date filters + Apply + Reset buttons
		JPanel rightPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
		rightPanel.setBackground(new Color(232, 244, 248));

		// From Date
		incomingFromDateCombo = new JComboBox<>(new String[]{"From: mm/dd/yy"});
		incomingFromDateCombo.setPreferredSize(new Dimension(130, 35));
		incomingFromDateCombo.setBackground(Color.WHITE);
        setupDateCombo(incomingFromDateCombo, "From: mm/dd/yy");
		rightPanel.add(incomingFromDateCombo);
 
		// "to" label
		JLabel toLabel = new JLabel("to");
		toLabel.setFont(new Font("Arial", Font.PLAIN, 12));
		rightPanel.add(toLabel);
 
		// To Date
		incomingToDateCombo = new JComboBox<>(new String[]{"To: mm/dd/yy"});
		incomingToDateCombo.setPreferredSize(new Dimension(130, 35));
		incomingToDateCombo.setBackground(Color.WHITE);
        setupDateCombo(incomingToDateCombo, "To: mm/dd/yy");
		rightPanel.add(incomingToDateCombo);

		// Apply Button
		JButton applyBtn = new JButton("Apply");
		applyBtn.setPreferredSize(new Dimension(80, 35));
		applyBtn.setBackground(CUSTOM_BLUE);
		applyBtn.setForeground(Color.WHITE);
		applyBtn.setFont(new Font("Arial", Font.BOLD, 12));
		applyBtn.setFocusPainted(false);
		applyBtn.setBorderPainted(false);
		applyBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        applyBtn.addActionListener(e -> filterIncomingTable());
		rightPanel.add(applyBtn);

		// Reset Button
		JButton resetBtn = new JButton("Reset");
		resetBtn.setPreferredSize(new Dimension(80, 35));
		resetBtn.setBackground(new Color(220, 220, 220));
		resetBtn.setForeground(Color.BLACK);
		resetBtn.setFont(new Font("Arial", Font.BOLD, 12));
		resetBtn.setFocusPainted(false);
		resetBtn.setBorderPainted(false);
		resetBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        resetBtn.addActionListener(e -> {
            incomingSearchField.setText(SEARCH_PLACEHOLDER);
            incomingSearchField.setForeground(Color.GRAY);
            incomingFromDateCombo.setSelectedItem("From: mm/dd/yy");
            ((JTextField) incomingFromDateCombo.getEditor().getEditorComponent()).setForeground(Color.GRAY);
            incomingToDateCombo.setSelectedItem("To: mm/dd/yy");
            ((JTextField) incomingToDateCombo.getEditor().getEditorComponent()).setForeground(Color.GRAY);
            filterIncomingTable();
        });
		rightPanel.add(resetBtn);

		filterPanel.add(leftPanel, BorderLayout.WEST);
		filterPanel.add(rightPanel, BorderLayout.EAST);

		// Table
		String[] columns = {"Donor", "Item", "Qty", "Date", "Action"};
		incomingTableModel = new DefaultTableModel(null, columns) {
			@Override
			public boolean isCellEditable(int row, int col) {
				return col == 4; // Only Action column is editable
			}
		};

		incomingTable = new JTable(incomingTableModel);
		incomingTable.setRowHeight(45);
		incomingTable.setFont(new Font("Arial", Font.PLAIN, 13));
		incomingTable.setBackground(Color.WHITE);
		incomingTable.getTableHeader().setBackground(CUSTOM_BLUE);
		incomingTable.getTableHeader().setForeground(Color.WHITE);
		incomingTable.getTableHeader().setFont(new Font("Arial", Font.BOLD, 13));
		incomingTable.getTableHeader().setPreferredSize(new Dimension(0, 45));
		
		// ⭐ BOLD CENTER RENDERER
		DefaultTableCellRenderer boldCenterRenderer = new DefaultTableCellRenderer() {
			@Override
			public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
				Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
				c.setFont(c.getFont().deriveFont(Font.BOLD));
				setHorizontalAlignment(JLabel.CENTER);
				return c;
			}
		};

		for (int i = 0; i < incomingTable.getColumnCount() - 1; i++) {
			incomingTable.getColumnModel().getColumn(i).setCellRenderer(boldCenterRenderer);
		}

		// Action buttons renderer/editor
		incomingTable.getColumnModel().getColumn(4).setCellRenderer(new DonationActionRenderer());
		incomingTable.getColumnModel().getColumn(4).setCellEditor(new DonationActionEditor(this));

		incomingTable.setShowGrid(false);
		incomingTable.setIntercellSpacing(new Dimension(0, 0));

		JScrollPane scrollPane = new JScrollPane(incomingTable);
		scrollPane.setBorder(null);
		scrollPane.setBackground(Color.WHITE);

		// Main content panel
		JPanel contentPanel = new JPanel(new BorderLayout());
		contentPanel.setBackground(new Color(232, 244, 248));
		contentPanel.add(filterPanel, BorderLayout.NORTH);
		contentPanel.add(scrollPane, BorderLayout.CENTER);

		panel.add(contentPanel, BorderLayout.CENTER);

		return panel;
	}

	/* ======================================================
	   SECOND TABLE — Vetted Donation History
	   ====================================================== */
	private JPanel createVettedDonationsTable() {
		JPanel panel = new JPanel(new BorderLayout());
		panel.setBackground(new Color(232, 244, 248));
		panel.setBorder(new EmptyBorder(20, 20, 20, 20));

		// Title
		JLabel titleLabel = new JLabel("Vetted Donation History");
		titleLabel.setFont(new Font("Arial", Font.BOLD, 16));
		titleLabel.setBorder(new EmptyBorder(0, 0, 15, 0));
		panel.add(titleLabel, BorderLayout.NORTH);

		// Filter Panel (Search + Multiple filters + Buttons + Export)
		JPanel filterPanel = new JPanel(new BorderLayout(10, 0));
		filterPanel.setBackground(new Color(232, 244, 248));
		filterPanel.setBorder(new EmptyBorder(0, 0, 15, 0));

		// Left: Search field
		JPanel leftPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
		leftPanel.setBackground(new Color(232, 244, 248));
		
        // Refactored Search Bar with separate icon and field
        RoundedPanel searchContainer = new RoundedPanel(20);
        searchContainer.setBackground(Color.WHITE);
        searchContainer.setLayout(new BorderLayout());
        searchContainer.setPreferredSize(new Dimension(300, 40));
        
        JLabel searchIcon = new JLabel(" 🔍 ");
        searchIcon.setForeground(Color.GRAY);
        searchIcon.setBorder(new EmptyBorder(0, 10, 0, 5));
        
        vettedSearchField = new JTextField(SEARCH_PLACEHOLDER);
        vettedSearchField.setFont(new Font("Arial", Font.PLAIN, 13));
        vettedSearchField.setForeground(Color.GRAY);
        vettedSearchField.setOpaque(false);
        vettedSearchField.setBorder(new EmptyBorder(0, 5, 0, 10));
        
        vettedSearchField.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusGained(java.awt.event.FocusEvent e) {
                if (vettedSearchField.getText().equals(SEARCH_PLACEHOLDER)) {
                    vettedSearchField.setText("");
                    vettedSearchField.setForeground(Color.BLACK);
                }
            }
            @Override
            public void focusLost(java.awt.event.FocusEvent e) {
                if (vettedSearchField.getText().isEmpty()) {
                    vettedSearchField.setText(SEARCH_PLACEHOLDER);
                    vettedSearchField.setForeground(Color.GRAY);
                }
            }
        });

        // ⭐ Add search listener
        vettedSearchField.addKeyListener(new java.awt.event.KeyAdapter() {
            @Override
            public void keyReleased(java.awt.event.KeyEvent e) {
                currentVettedPage = 1; // Reset to page 1 on search
                refreshVettedTableDisplay();
            }
        });

        searchContainer.add(searchIcon, BorderLayout.WEST);
        searchContainer.add(vettedSearchField, BorderLayout.CENTER);
        leftPanel.add(searchContainer);

		// Right: Multiple filters + Apply + Reset + Export buttons
		JPanel rightPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
		rightPanel.setBackground(new Color(232, 244, 248));

		// From filter
		vettedFromDateCombo = new JComboBox<>(new String[]{"From: mm/dd/yy"});
		vettedFromDateCombo.setPreferredSize(new Dimension(150, 35));
		vettedFromDateCombo.setBackground(Color.WHITE);
        setupDateCombo(vettedFromDateCombo, "From: mm/dd/yy");
		rightPanel.add(vettedFromDateCombo);
 
		// "to" label
		JLabel toLabel = new JLabel("to");
		toLabel.setFont(new Font("Arial", Font.PLAIN, 12));
		rightPanel.add(toLabel);
 
		// To filter
		vettedToDateCombo = new JComboBox<>(new String[]{"To: mm/dd/yy"});
		vettedToDateCombo.setPreferredSize(new Dimension(150, 35));
		vettedToDateCombo.setBackground(Color.WHITE);
        setupDateCombo(vettedToDateCombo, "To: mm/dd/yy");
		rightPanel.add(vettedToDateCombo);

		// Apply Button
		JButton applyBtn = new JButton("Apply");
		applyBtn.setPreferredSize(new Dimension(80, 35));
		applyBtn.setBackground(CUSTOM_BLUE);
		applyBtn.setForeground(Color.WHITE);
		applyBtn.setFont(new Font("Arial", Font.BOLD, 12));
		applyBtn.setFocusPainted(false);
		applyBtn.setBorderPainted(false);
		applyBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        applyBtn.addActionListener(e -> {
            currentVettedPage = 1;
            refreshVettedTableDisplay();
        });
		rightPanel.add(applyBtn);

		// Reset Button
		JButton resetBtn = new JButton("Reset");
		resetBtn.setPreferredSize(new Dimension(80, 35));
		resetBtn.setBackground(new Color(220, 220, 220));
		resetBtn.setForeground(Color.BLACK);
		resetBtn.setFont(new Font("Arial", Font.BOLD, 12));
		resetBtn.setFocusPainted(false);
		resetBtn.setBorderPainted(false);
		resetBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        resetBtn.addActionListener(e -> {
            vettedSearchField.setText(SEARCH_PLACEHOLDER);
            vettedSearchField.setForeground(Color.GRAY);
            vettedFromDateCombo.setSelectedItem("From: mm/dd/yy");
            vettedToDateCombo.setSelectedItem("To: mm/dd/yy");
            currentVettedPage = 1;
            refreshVettedTableDisplay();
        });
		rightPanel.add(resetBtn);

		// Export Icon Button
		JButton exportBtn = new JButton("⬇");
		exportBtn.setPreferredSize(new Dimension(40, 35));
		exportBtn.setBackground(Color.WHITE);
		exportBtn.setFont(new Font("Arial", Font.BOLD, 16));
		exportBtn.setFocusPainted(false);
		exportBtn.setBorder(BorderFactory.createLineBorder(new Color(200, 200, 200), 1));
		exportBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
		exportBtn.setToolTipText("Export to PDF");
		rightPanel.add(exportBtn);

		filterPanel.add(leftPanel, BorderLayout.WEST);
		filterPanel.add(rightPanel, BorderLayout.EAST);

		// Table
		String[] columns = {"Donor", "Item", "Qty", "Date", "Status", "Reason"};
		vettedTableModel = new DefaultTableModel(null, columns) {
			@Override
			public boolean isCellEditable(int row, int col) {
				return false; // History table is read-only
			}
		};

		vettedTable = new JTable(vettedTableModel);
		vettedTable.setRowHeight(45);
		vettedTable.setFont(new Font("Arial", Font.PLAIN, 13));
		vettedTable.setBackground(Color.WHITE);
		vettedTable.getTableHeader().setBackground(CUSTOM_BLUE);
		vettedTable.getTableHeader().setForeground(Color.WHITE);
		vettedTable.getTableHeader().setFont(new Font("Arial", Font.BOLD, 13));
		vettedTable.getTableHeader().setPreferredSize(new Dimension(0, 45));
		
		// ⭐ BOLD CENTER RENDERER
		DefaultTableCellRenderer boldCenterRenderer = new DefaultTableCellRenderer() {
			@Override
			public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
				Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
				c.setFont(c.getFont().deriveFont(Font.BOLD));
				setHorizontalAlignment(JLabel.CENTER);
				return c;
			}
		};

		for (int i = 0; i < vettedTable.getColumnCount(); i++) {
			vettedTable.getColumnModel().getColumn(i).setCellRenderer(boldCenterRenderer);
		}

		// Custom renderer for Status column
		vettedTable.getColumnModel().getColumn(4).setCellRenderer(new StatusCellRenderer());

		vettedTable.setShowGrid(false);
		vettedTable.setIntercellSpacing(new Dimension(0, 0));

		JScrollPane scrollPane = new JScrollPane(vettedTable);
		scrollPane.setBorder(null);
		scrollPane.setBackground(Color.WHITE);

		// Main content panel
		JPanel contentPanel = new JPanel(new BorderLayout());
		contentPanel.setBackground(new Color(232, 244, 248));
		contentPanel.add(filterPanel, BorderLayout.NORTH);
		contentPanel.add(scrollPane, BorderLayout.CENTER);

		// Pagination panel
		vettedPaginationPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 0));
		vettedPaginationPanel.setOpaque(false);
		vettedPaginationPanel.setBorder(new EmptyBorder(10, 0, 0, 0));
		contentPanel.add(vettedPaginationPanel, BorderLayout.SOUTH);

		panel.add(contentPanel, BorderLayout.CENTER);

		return panel;
	}

    private JPanel createMoneyConversionTable() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(new Color(232, 244, 248));
        panel.setBorder(new EmptyBorder(20, 20, 20, 20));

        JLabel titleLabel = new JLabel("Money Donations Awaiting Conversion");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 16));
        titleLabel.setBorder(new EmptyBorder(0, 0, 15, 0));
        panel.add(titleLabel, BorderLayout.NORTH);

        String[] columns = {"Donor", "Available Amount", "Date", "Action"};
        moneyConversionTableModel = new DefaultTableModel(null, columns) {
            @Override public boolean isCellEditable(int row, int col) { return col == 3; }
        };

        moneyConversionTable = new JTable(moneyConversionTableModel);
        moneyConversionTable.setRowHeight(45);
        moneyConversionTable.setFont(new Font("Arial", Font.PLAIN, 13));
        moneyConversionTable.setBackground(Color.WHITE);
        moneyConversionTable.getTableHeader().setBackground(CUSTOM_BLUE);
        moneyConversionTable.getTableHeader().setForeground(Color.WHITE);
        moneyConversionTable.getTableHeader().setFont(new Font("Arial", Font.BOLD, 13));
        moneyConversionTable.getTableHeader().setPreferredSize(new Dimension(0, 45));

        // ⭐ BOLD CENTER RENDERER
        DefaultTableCellRenderer boldCenterRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                c.setFont(c.getFont().deriveFont(Font.BOLD));
                setHorizontalAlignment(JLabel.CENTER);
                return c;
            }
        };

        for (int i = 0; i < moneyConversionTable.getColumnCount() - 1; i++) {
            moneyConversionTable.getColumnModel().getColumn(i).setCellRenderer(boldCenterRenderer);
        }

        moneyConversionTable.getColumnModel().getColumn(3).setCellRenderer(new MoneyConversionRenderer());
        moneyConversionTable.getColumnModel().getColumn(3).setCellEditor(new MoneyConversionEditor(this));

        moneyConversionTable.setShowGrid(false);
        moneyConversionTable.setIntercellSpacing(new Dimension(0, 0));

        JScrollPane scrollPane = new JScrollPane(moneyConversionTable);
        scrollPane.setBorder(null);
        scrollPane.setBackground(Color.WHITE);

        panel.add(scrollPane, BorderLayout.CENTER);
        return panel;
    }

    public void showConversionDialog(long donationId) {
        try {
            JsonArray results = donationService.getDonationsByStatus("Approved");
            for (int i=0; i<results.size(); i++) {
                JsonObject dObj = results.get(i).getAsJsonObject();
                if (dObj.get("donation_id").getAsLong() == donationId) {
                    showConversionDialog(Donation.fromJson(dObj));
                    break;
                }
            }
        } catch (IOException e) { e.printStackTrace(); }
    }

    public void showConversionDialog(Donation donation) {
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "", true);
        dialog.setUndecorated(true);
        dialog.setSize(550, 600);
        dialog.setLocationRelativeTo(this);
        dialog.getContentPane().setBackground(Color.WHITE);
        ((JComponent) dialog.getContentPane()).setBorder(BorderFactory.createLineBorder(new Color(200, 200, 200), 1));
        dialog.setLayout(new BorderLayout());
        
        // ⭐ Add Top Bar with xx.png
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(Color.WHITE);
        topBar.setBorder(new EmptyBorder(15, 25, 10, 25));
        
        JLabel closeBtnTop = new JLabel();
        try {
            ImageIcon xIcon = new ImageIcon(getClass().getResource("/com/barangay/assets/xx.png"));
            Image img = xIcon.getImage().getScaledInstance(18, 18, Image.SCALE_SMOOTH);
            closeBtnTop.setIcon(new ImageIcon(img));
        } catch (Exception e) {
            closeBtnTop.setText("✕");
            closeBtnTop.setFont(new Font("Arial", Font.BOLD, 22));
            closeBtnTop.setForeground(new Color(80, 80, 80));
        }
        
        closeBtnTop.setCursor(new Cursor(Cursor.HAND_CURSOR));
        closeBtnTop.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                dialog.dispose();
            }
        });
        topBar.add(closeBtnTop, BorderLayout.EAST);
        dialog.add(topBar, BorderLayout.NORTH);

        JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.Y_AXIS));
        mainPanel.setBorder(new EmptyBorder(10, 30, 25, 30)); // match spacing
        mainPanel.setBackground(Color.WHITE);

        // Header Section
        JLabel balanceLabel = new JLabel("Available Funds: ₱" + String.format("%.2f", donation.getAmount()));
        balanceLabel.setFont(new Font("Arial", Font.BOLD, 18));
        balanceLabel.setForeground(CUSTOM_BLUE);
        balanceLabel.setAlignmentX(Component.LEFT_ALIGNMENT); // Left align
        mainPanel.add(balanceLabel);
        mainPanel.add(Box.createVerticalStrut(20));

        // Form Section Header
        JLabel formHeader = new JLabel("Add Bought Items:");
        formHeader.setFont(new Font("Arial", Font.BOLD, 14));
        formHeader.setAlignmentX(Component.LEFT_ALIGNMENT); // Left align
        mainPanel.add(formHeader);
        mainPanel.add(Box.createVerticalStrut(10));

        // Input Form Panel
        JPanel formPanel = new JPanel(new GridLayout(2, 2, 10, 5));
        formPanel.setOpaque(false);
        formPanel.setAlignmentX(Component.LEFT_ALIGNMENT); // Left align
        formPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 80));

        JTextField nameInput = new JTextField();
        nameInput.setBorder(BorderFactory.createTitledBorder("Item Name (e.g. Rice)"));
        
        JTextField qtyInput = new JTextField();
        qtyInput.setBorder(BorderFactory.createTitledBorder("Quantity"));
        
        JComboBox<String> unitInput = new JComboBox<>(new String[]{"pcs", "kg", "sacks", "packs", "boxes", "liters"});
        unitInput.setBorder(BorderFactory.createTitledBorder("Unit"));
        ((JLabel)unitInput.getRenderer()).setHorizontalAlignment(SwingConstants.CENTER);

        JButton addItemBtn = new JButton("+ Add to List");
        addItemBtn.setBackground(CUSTOM_BLUE);
        addItemBtn.setForeground(Color.WHITE);
        addItemBtn.setFont(new Font("Arial", Font.BOLD, 12));

        formPanel.add(nameInput);
        formPanel.add(qtyInput);
        formPanel.add(unitInput);
        formPanel.add(addItemBtn);
        mainPanel.add(formPanel);
        mainPanel.add(Box.createVerticalStrut(20));

        // Summary Table Section
        JLabel listHeader = new JLabel("Items to be Added to Inventory:");
        listHeader.setFont(new Font("Arial", Font.BOLD, 14));
        listHeader.setAlignmentX(Component.LEFT_ALIGNMENT); // Left align
        mainPanel.add(listHeader);
        mainPanel.add(Box.createVerticalStrut(10));

        DefaultTableModel listModel = new DefaultTableModel(new String[]{"Item Name", "Qty", "Unit"}, 0);
        JTable listTable = new JTable(listModel);
        listTable.setRowHeight(30);
        JScrollPane listScroll = new JScrollPane(listTable);
        listScroll.setAlignmentX(Component.LEFT_ALIGNMENT); // Left align
        mainPanel.add(listScroll);

        // Delete Row Helper
        JButton removeBtn = new JButton("Remove Selected Item");
        removeBtn.setFont(new Font("Arial", Font.PLAIN, 11));
        removeBtn.setAlignmentX(Component.LEFT_ALIGNMENT); // Left align
        removeBtn.addActionListener(e -> {
            int row = listTable.getSelectedRow();
            if (row >= 0) listModel.removeRow(row);
        });
        mainPanel.add(Box.createVerticalStrut(5));
        mainPanel.add(removeBtn);

        // Action Logic for Adding Items
        addItemBtn.addActionListener(e -> {
            String name = nameInput.getText().trim();
            String qty = qtyInput.getText().trim();
            if (name.isEmpty() || qty.isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "Please enter both name and quantity.");
                return;
            }
            try {
                Double.parseDouble(qty); // Validate as number
                listModel.addRow(new Object[]{name, qty, unitInput.getSelectedItem()});
                nameInput.setText(""); // Clear for next item
                qtyInput.setText("");
                nameInput.requestFocus();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(dialog, "Quantity must be a number.");
            }
        });

        mainPanel.add(Box.createVerticalStrut(20));

        // Footer Section
        JPanel deductPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        deductPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        deductPanel.setOpaque(false);
        deductPanel.add(new JLabel("Amount to spent from ₱" + String.format("%.2f", donation.getAmount()) + ": ₱"));
        JTextField amountSpentField = new JTextField(String.valueOf(donation.getAmount()), 10);
        deductPanel.add(amountSpentField);
        mainPanel.add(deductPanel);

        dialog.add(mainPanel, BorderLayout.CENTER);

        // Final Confirm Button
        JButton confirmBtn = new JButton("Confirm Conversion & Update Inventory");
        confirmBtn.setBackground(CUSTOM_BLUE);
        confirmBtn.setForeground(Color.WHITE);
        confirmBtn.setFont(new Font("Arial", Font.BOLD, 14));
        confirmBtn.setPreferredSize(new Dimension(0, 50));
        confirmBtn.setHorizontalAlignment(SwingConstants.LEFT); // Left align text inside button
        confirmBtn.setBorder(BorderFactory.createCompoundBorder(
            confirmBtn.getBorder(), 
            BorderFactory.createEmptyBorder(0, 30, 0, 0) // Padding from left
        ));
        confirmBtn.addActionListener(e -> {
            if (listModel.getRowCount() == 0) {
                JOptionPane.showMessageDialog(dialog, "Please add at least one item.");
                return;
            }
            try {
                double amount = Double.parseDouble(amountSpentField.getText());
                JsonArray items = new JsonArray();
                for (int r = 0; r < listModel.getRowCount(); r++) {
                    JsonObject item = new JsonObject();
                    item.addProperty("item_name", (String)listModel.getValueAt(r, 0));
                    item.addProperty("quantity", Double.parseDouble(listModel.getValueAt(r, 1).toString()));
                    item.addProperty("unit", (String)listModel.getValueAt(r, 2));
                    items.add(item);
                }

                donationService.convertMoneyToItems(donation.getDonationId(), amount, items);
                JOptionPane.showMessageDialog(dialog, "Successfully converted! Items are now in inventory.");
                dialog.dispose();
                loadDonationData();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dialog, "Error: " + ex.getMessage());
            }
        });
        dialog.add(confirmBtn, BorderLayout.SOUTH);

        dialog.setVisible(true);
    }

    private void setupDateCombo(JComboBox<String> combo, String placeholder) {
        combo.setEditable(false);
        combo.setFocusable(false);
        // Add a mouse listener to the combo box component itself
        combo.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mousePressed(java.awt.event.MouseEvent e) {
                openDatePicker(combo);
            }
        });
        // Also add to the editor if it was editable, but here it's not.
        // For JComboBox, sometimes you need to add to the components
        for (Component c : combo.getComponents()) {
            c.addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mousePressed(java.awt.event.MouseEvent e) {
                    openDatePicker(combo);
                }
            });
        }
    }

    private void openDatePicker(JComboBox<String> combo) {
        com.barangay.components.DatePicker picker = new com.barangay.components.DatePicker((Window) SwingUtilities.getWindowAncestor(this));
        picker.setVisible(true);
        if (picker.getSelectedDate() != null) {
            combo.removeAllItems();
            combo.addItem(picker.getSelectedDate());
            combo.setSelectedItem(picker.getSelectedDate());
        }
    }

    private void filterIncomingTable() {
        if (incomingTableModel == null) return;
        incomingTableModel.setRowCount(0);
        incomingRowToIdMap.clear();

        String searchText = incomingSearchField.getText().trim();
        String fromDate = (incomingFromDateCombo != null) ? incomingFromDateCombo.getSelectedItem().toString() : "";
        String toDate = (incomingToDateCombo != null) ? incomingToDateCombo.getSelectedItem().toString() : "";

        String lowerSearch = searchText.equals(SEARCH_PLACEHOLDER) ? "" : searchText.toLowerCase();

        for (int i = 0; i < allIncomingData.size(); i++) {
            Object[] row = allIncomingData.get(i);
            
            // 1. Search Filter
            boolean searchMatch = lowerSearch.isEmpty();
            if (!searchMatch) {
                for (int j = 0; j < 4; j++) {
                    if (row[j] != null && row[j].toString().toLowerCase().contains(lowerSearch)) {
                        searchMatch = true;
                        break;
                    }
                }
            }

            // 2. Date Filter
            boolean dateMatch = true;
            String rowDate = row[3].toString(); // Date column
            if (!rowDate.equals("N/A")) {
                if (!fromDate.equals("From: mm/dd/yy") && rowDate.compareTo(fromDate) < 0) dateMatch = false;
                if (!toDate.equals("To: mm/dd/yy") && rowDate.compareTo(toDate) > 0) dateMatch = false;
            }

            if (searchMatch && dateMatch) {
                Object[] displayRow = new Object[5];
                System.arraycopy(row, 0, displayRow, 0, 5);
                incomingTableModel.addRow(displayRow);
                incomingRowToIdMap.put(incomingTableModel.getRowCount() - 1, (Long) row[5]);
            }
        }
    }
}

/* ======================================================
   ACTION BUTTONS RENDERER — for incoming donations
   ====================================================== */
class DonationActionRenderer extends JPanel implements TableCellRenderer {
	private static final long serialVersionUID = 1L;
	private JButton approveBtn;
	private JButton declineBtn;
	private JButton infoBtn;

	public DonationActionRenderer() {
		setLayout(new FlowLayout(FlowLayout.CENTER, 5, 5));
		setOpaque(true);
		setBackground(Color.WHITE);

		// Same design as ApprovalPage
		approveBtn = createRoundButton(UIHelper.loadImageIcon(getClass(), "/com/barangay/assets/check.png", 35, 35), Color.decode("#2F8A9F"));
		if (approveBtn.getIcon() == null || ((ImageIcon)approveBtn.getIcon()).getIconWidth() <= 1) {
			approveBtn.setText("✓");
		}
		
		declineBtn = createRoundButton(UIHelper.loadImageIcon(getClass(), "/com/barangay/assets/ex.png", 35, 35), new Color(196, 26, 26));
		if (declineBtn.getIcon() == null || ((ImageIcon)declineBtn.getIcon()).getIconWidth() <= 1) {
			declineBtn.setText("✕");
		}
		
		infoBtn = createRoundButton(null, Color.decode("#2F8A9F"));
		infoBtn.setText("i");
		
		add(approveBtn);
		add(declineBtn);
		add(infoBtn);
	}

	private JButton createRoundButton(ImageIcon icon, Color bgColor) {
		JButton btn = new JButton(icon) {
			@Override
			protected void paintComponent(Graphics g) {
				if (icon == null && getText() != null && !getText().isEmpty()) {
					Graphics2D g2 = (Graphics2D) g.create();
					g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
					g2.setColor(bgColor);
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
		return btn;
	}

	@Override
	public Component getTableCellRendererComponent(
			JTable table, Object value, boolean isSelected, boolean hasFocus,
			int row, int col) {
		
		if (isSelected) {
			setBackground(table.getSelectionBackground());
		} else {
			setBackground(Color.WHITE);
		}
		return this;
	}
}

/* ======================================================
   ACTION BUTTONS EDITOR — for incoming donations
   ====================================================== */
class DonationActionEditor extends AbstractCellEditor implements TableCellEditor {
	private static final long serialVersionUID = 1L;
	private final JPanel panel;
	private final DonationsPage donationsPage;
	private JButton approveBtn;
	private JButton declineBtn;
	private final JButton infoBtn;
	
	private JTable currentTable;
	private int currentRow;

	public DonationActionEditor(DonationsPage donationsPage) {
		this.donationsPage = donationsPage;
		panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 5));
		panel.setBackground(Color.WHITE);

		approveBtn = createRoundButton(UIHelper.loadImageIcon(getClass(), "/com/barangay/assets/check.png", 35, 35), Color.decode("#2F8A9F"));
		if (approveBtn.getIcon() == null || ((ImageIcon)approveBtn.getIcon()).getIconWidth() <= 1) {
			approveBtn.setText("✓");
		}
		approveBtn.addActionListener(e -> {
			fireEditingStopped();
			acceptDonation(currentTable, currentRow);
		});

		declineBtn = createRoundButton(UIHelper.loadImageIcon(getClass(), "/com/barangay/assets/ex.png", 35, 35), new Color(196, 26, 26));
		if (declineBtn.getIcon() == null || ((ImageIcon)declineBtn.getIcon()).getIconWidth() <= 1) {
			declineBtn.setText("✕");
		}
		declineBtn.addActionListener(e -> {
			fireEditingStopped();
			rejectDonation(currentTable, currentRow);
		});

		infoBtn = createRoundButton(null, Color.decode("#2F8A9F"));
		infoBtn.setText("i");
		infoBtn.addActionListener(e -> {
			fireEditingStopped();
			viewDonationDetails(currentTable, currentRow);
		});

		panel.add(approveBtn);
		panel.add(declineBtn);
		panel.add(infoBtn);
	}

	private JButton createRoundButton(ImageIcon icon, Color bgColor) {
		JButton btn = new JButton(icon) {
			@Override
			protected void paintComponent(Graphics g) {
				if (icon == null && getText() != null && !getText().isEmpty()) {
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
	public Component getTableCellEditorComponent(
			JTable table, Object value, boolean isSelected, int row, int col) {
		this.currentTable = table;
		this.currentRow = row;
		
		// In an editor, background color should match selection
		panel.setBackground(table.getSelectionBackground());
		return panel;
	}

	@Override
	public Object getCellEditorValue() {
		return "ACTIONS";
	}
	
	private void viewDonationDetails(JTable table, int row) {
		if (row < 0) return;
		
		Long donationId = null;
		if (table == donationsPage.vettedTable) {
			donationId = donationsPage.vettedRowToIdMap.get(row);
		} else {
			donationId = donationsPage.incomingRowToIdMap.get(row);
		}
		
		if (donationId == null) return;

		String donor = table.getValueAt(row, 0).toString();
		String dateReceived = table.getValueAt(row, 3).toString();
		
		showDonationDetailsModal(donationId, donor, dateReceived);
	}
	
	private void showDonationDetailsModal(Long donationId, String donor, String dateReceived) {
		Frame parentWindow = (Frame) SwingUtilities.getWindowAncestor(donationsPage);
		JDialog modal = new JDialog(parentWindow, "", true);
		modal.setUndecorated(true); // ⭐ Removes default title bar
		modal.setSize(500, 450);
		modal.setLocationRelativeTo(parentWindow);
		modal.getContentPane().setBackground(Color.WHITE);
		((JComponent) modal.getContentPane()).setBorder(BorderFactory.createLineBorder(new Color(200, 200, 200), 1));
		modal.setLayout(new BorderLayout());
		
		// ⭐ Header Panel: Title and X on the same row
		JPanel headerPanel = new JPanel(new BorderLayout());
		headerPanel.setBackground(Color.WHITE);
		headerPanel.setBorder(new EmptyBorder(25, 30, 5, 30));
		
		JLabel titleLabel = new JLabel("Donation Summary");
		titleLabel.setFont(new Font("Arial", Font.BOLD, 22));
		titleLabel.setForeground(Color.decode("#2F8A9F"));
		headerPanel.add(titleLabel, BorderLayout.WEST);
		
		JLabel closeBtnTop = new JLabel();
		try {
			ImageIcon xIcon = new ImageIcon(getClass().getResource("/com/barangay/assets/xx.png"));
			Image img = xIcon.getImage().getScaledInstance(18, 18, Image.SCALE_SMOOTH);
			closeBtnTop.setIcon(new ImageIcon(img));
		} catch (Exception e) {
			closeBtnTop.setText("✕");
			closeBtnTop.setFont(new Font("Arial", Font.BOLD, 22));
			closeBtnTop.setForeground(new Color(80, 80, 80));
		}
		
		closeBtnTop.setCursor(new Cursor(Cursor.HAND_CURSOR));
		closeBtnTop.addMouseListener(new java.awt.event.MouseAdapter() {
			@Override
			public void mouseClicked(java.awt.event.MouseEvent e) {
				modal.dispose();
			}
		});
		headerPanel.add(closeBtnTop, BorderLayout.EAST);
		
		modal.add(headerPanel, BorderLayout.NORTH);
		
		JPanel mainPanel = new JPanel();
		mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.Y_AXIS));
		mainPanel.setBorder(new EmptyBorder(25, 30, 30, 30)); // Increased top from 15
		mainPanel.setBackground(Color.WHITE);
		
		// Basic Info
		addDetailRow(mainPanel, "Donor:", donor);
		addDetailRow(mainPanel, "Date Received:", dateReceived);
		
		mainPanel.add(Box.createVerticalStrut(30)); // Increased from 15
		
		// Items List Header
		JLabel itemsHeader = new JLabel("Donated Items:");
		itemsHeader.setFont(new Font("Arial", Font.BOLD, 15));
		itemsHeader.setAlignmentX(Component.LEFT_ALIGNMENT);
		mainPanel.add(itemsHeader);
		mainPanel.add(Box.createVerticalStrut(15)); // Increased from 10
		
		// Fetch and add items
		try {
			JsonArray items = donationsPage.donationService.getDonationItems(donationId);
			if (items != null && items.size() > 0) {
				for (int i = 0; i < items.size(); i++) {
					JsonObject item = items.get(i).getAsJsonObject();
					String name = item.has("item_name") && !item.get("item_name").isJsonNull() ? item.get("item_name").getAsString() : "Item";
					String qty = item.has("quantity") && !item.get("quantity").isJsonNull() ? item.get("quantity").getAsString() : "0";
					String unit = item.has("unit") && !item.get("unit").isJsonNull() ? item.get("unit").getAsString() : "pcs";
					
					JLabel itemLabel = new JLabel("• " + name + " - " + qty + " " + unit);
					itemLabel.setFont(new Font("Arial", Font.PLAIN, 14));
					itemLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
					mainPanel.add(itemLabel);
					mainPanel.add(Box.createVerticalStrut(10)); // Increased from 5
				}
			} else {
				JLabel noItemsLabel = new JLabel("No item details found (Cash Donation)");
				noItemsLabel.setFont(new Font("Arial", Font.ITALIC, 14));
				noItemsLabel.setForeground(Color.GRAY);
				noItemsLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
				mainPanel.add(noItemsLabel);
			}
		} catch (Exception e) {
			mainPanel.add(new JLabel("Error loading items."));
		}
		
		mainPanel.add(Box.createVerticalGlue());
		
		// Buttons panel
        JPanel actionButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        actionButtons.setAlignmentX(Component.LEFT_ALIGNMENT);
        actionButtons.setOpaque(false);

		// Removed Close button per request (redundant with top-right X)

        // Fetch donation to check if it's cash and approved
        try {
            JsonArray results = donationsPage.donationService.getAllDonations();
            for (int i=0; i<results.size(); i++) {
                JsonObject d = results.get(i).getAsJsonObject();
                if (d.get("donation_id").getAsLong() == donationId) {
                    Donation donation = Donation.fromJson(d);
                    if ("Approved".equals(donation.getStatus()) && ("Money".equalsIgnoreCase(donation.getType()) || donation.getAmount() != null && donation.getAmount() > 0)) {
                        JButton convertBtn = new JButton("Convert to Items");
                        convertBtn.setBackground(Color.decode("#2F8A9F"));
                        convertBtn.setForeground(Color.WHITE);
                        convertBtn.setFont(new Font("Arial", Font.BOLD, 13));
                        convertBtn.setFocusPainted(false);
                        convertBtn.setBorderPainted(false);
                        convertBtn.setPreferredSize(new Dimension(150, 35));
                        convertBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
                        convertBtn.addActionListener(e -> {
                            modal.dispose();
                            donationsPage.showConversionDialog(donation);
                        });
                        actionButtons.add(convertBtn);
                    }
                    break;
                }
            }
        } catch (Exception e) {}

		if (actionButtons.getComponentCount() > 0) {
			mainPanel.add(actionButtons);
		}
		
		JScrollPane scrollPane = new JScrollPane(mainPanel);
		scrollPane.setBorder(null);
		modal.add(scrollPane, BorderLayout.CENTER);
		modal.setVisible(true);
	}
	
	private void addDetailRow(JPanel panel, String label, String value) {
		JPanel rowPanel = new JPanel(new BorderLayout());
		rowPanel.setOpaque(false);
		rowPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 25));
		rowPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
		
		JLabel labelComp = new JLabel(label);
		labelComp.setFont(new Font("Arial", Font.BOLD, 14));
		
		JLabel valueComp = new JLabel(value);
		valueComp.setFont(new Font("Arial", Font.PLAIN, 14));
		
		rowPanel.add(labelComp, BorderLayout.WEST);
		rowPanel.add(valueComp, BorderLayout.CENTER);
		
		panel.add(rowPanel);
		panel.add(Box.createVerticalStrut(20)); // Increased from 10
	}

	private void acceptDonation(JTable table, int row) {
		// Get data from incoming table
		Long donationId = donationsPage.getDonationIdAt(row, true);
		String donor = donationsPage.incomingTableModel.getValueAt(row, 0).toString();
		String item = donationsPage.incomingTableModel.getValueAt(row, 1).toString();
		String qty = donationsPage.incomingTableModel.getValueAt(row, 2).toString();
		
		// Show custom confirmation modal
		int result = showAcceptConfirmationModal(donor, item, qty);
		
		if (result == JOptionPane.YES_OPTION) {
			donationsPage.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
			
			new SwingWorker<Void, Void>() {
				@Override
				protected Void doInBackground() throws Exception {
					// Update backend
					donationsPage.getDonationService().updateDonationStatus(donationId, "Approved", "");
					
					// Notify services
					com.barangay.services.InventoryService.getInstance().notifyChange();
					com.barangay.services.HistoryService.getInstance().logActivity("Approved donation: " + item + " from " + donor + " (Qty: " + qty + ")");
					return null;
				}
				
				@Override
				protected void done() {
					donationsPage.setCursor(Cursor.getDefaultCursor());
					try {
						get();
						// Refresh tables (also uses SwingWorker now)
						donationsPage.loadDonationData();
						showApprovedSuccessModal(donor);
					} catch (Exception e) {
						e.printStackTrace();
						JOptionPane.showMessageDialog(SwingUtilities.getWindowAncestor(donationsPage), "Error updating donation status: " + e.getMessage());
					}
				}
			}.execute();
		}
	}
	
	// ⭐ Custom success modal for approved donations (Matches ApprovalPage style)
	private void showApprovedSuccessModal(String donor) {
		Frame parentFrame = (Frame) SwingUtilities.getWindowAncestor(donationsPage);
		JDialog dialog = new JDialog(parentFrame, "", true);
		dialog.setLayout(new BorderLayout());
		dialog.setSize(500, 220);
		dialog.setLocationRelativeTo(parentFrame);
		
		JPanel mainPanel = new JPanel(new BorderLayout(0, 15));
		mainPanel.setBackground(Color.WHITE);
		mainPanel.setBorder(new EmptyBorder(25, 30, 25, 30));
		
		JLabel titleLabel = new JLabel("Approved!");
		titleLabel.setFont(new Font("Arial", Font.BOLD, 18));
		titleLabel.setForeground(new Color(34, 139, 34)); // Green
		mainPanel.add(titleLabel, BorderLayout.NORTH);
		
		String msg = "<html>You successfully approved the donation from <b>" + donor + "</b>.<br>" +
		             "The item has been added to the master inventory record.</html>";
		JLabel messageLabel = new JLabel(msg);
		messageLabel.setFont(new Font("Arial", Font.PLAIN, 14));
		messageLabel.setForeground(Color.BLACK);
		mainPanel.add(messageLabel, BorderLayout.CENTER);
		
		dialog.add(mainPanel);
		dialog.setVisible(true);
	}
	
	// ⭐ Custom confirmation modal for accepting donations
	private int showAcceptConfirmationModal(String donor, String item, String qty) {
		Window parentWindow = SwingUtilities.getWindowAncestor(donationsPage);
		JDialog modal = new JDialog((Frame) parentWindow, "Confirm Acceptance", true);
		modal.setSize(450, 280);
		modal.setLocationRelativeTo(parentWindow);
		modal.setLayout(new BorderLayout());
		
		// Main panel
		JPanel mainPanel = new JPanel();
		mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.Y_AXIS));
		mainPanel.setBorder(new EmptyBorder(30, 30, 30, 30));
		mainPanel.setBackground(Color.WHITE);
		
		// Title - "Accept Donation!" in green (LEFT ALIGNED)
		JPanel titlePanel = new JPanel(new BorderLayout());
		titlePanel.setOpaque(false);
		titlePanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
		JLabel titleLabel = new JLabel("Accept Donation!");
		titleLabel.setFont(new Font("Arial", Font.BOLD, 22));
		titleLabel.setForeground(Color.decode("#28A745")); // Green color
		titlePanel.add(titleLabel, BorderLayout.WEST);
		mainPanel.add(titlePanel);
		mainPanel.add(Box.createVerticalStrut(20));
		
		// Donation info - "Canned Goods from Jose Rizal" (LEFT ALIGNED)
		JPanel infoPanel = new JPanel(new BorderLayout());
		infoPanel.setOpaque(false);
		infoPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 25));
		JLabel donationInfoLabel = new JLabel(item + " from " + donor);
		donationInfoLabel.setFont(new Font("Arial", Font.BOLD, 16));
		donationInfoLabel.setForeground(Color.BLACK);
		infoPanel.add(donationInfoLabel, BorderLayout.WEST);
		mainPanel.add(infoPanel);
		mainPanel.add(Box.createVerticalStrut(15));
		
		// Expected Quantity (LEFT ALIGNED)
		JPanel qtyPanel = new JPanel(new BorderLayout());
		qtyPanel.setOpaque(false);
		qtyPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));
		JLabel qtyLabel = new JLabel("Expected Quantity: " + qty);
		qtyLabel.setFont(new Font("Arial", Font.PLAIN, 14));
		qtyLabel.setForeground(Color.BLACK);
		qtyPanel.add(qtyLabel, BorderLayout.WEST);
		mainPanel.add(qtyPanel);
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
		cancelButton.setPreferredSize(new Dimension(120, 35));
		cancelButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
		
		// Confirm button (green)
		JButton confirmButton = new JButton("Confirm");
		confirmButton.setBackground(Color.decode("#28A745"));
		confirmButton.setForeground(Color.WHITE);
		confirmButton.setFont(new Font("Arial", Font.BOLD, 13));
		confirmButton.setFocusPainted(false);
		confirmButton.setBorderPainted(false);
		confirmButton.setPreferredSize(new Dimension(120, 35));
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
	
	// ⭐ Custom success modal for rejected donations
	private void showRejectedSuccessModal(String donor) {
		Frame parentFrame = (Frame) SwingUtilities.getWindowAncestor(donationsPage);
		JDialog dialog = new JDialog(parentFrame, "", true);
		dialog.setLayout(new BorderLayout());
		dialog.setSize(500, 220);
		dialog.setLocationRelativeTo(parentFrame);
		
		JPanel mainPanel = new JPanel(new BorderLayout(0, 15));
		mainPanel.setBackground(Color.WHITE);
		mainPanel.setBorder(new EmptyBorder(25, 30, 25, 30));
		
		JLabel titleLabel = new JLabel("Rejected!");
		titleLabel.setFont(new Font("Arial", Font.BOLD, 18));
		titleLabel.setForeground(new Color(196, 26, 26)); // Red
		mainPanel.add(titleLabel, BorderLayout.NORTH);
		
		String msg = "<html>You declined the donation from <b>" + donor + "</b>.<br>" +
		             "This record has been moved to the Vetted History.</html>";
		JLabel messageLabel = new JLabel(msg);
		messageLabel.setFont(new Font("Arial", Font.PLAIN, 14));
		messageLabel.setForeground(Color.BLACK);
		mainPanel.add(messageLabel, BorderLayout.CENTER);
		
		dialog.add(mainPanel);
		dialog.setVisible(true);
	}

	private void rejectDonation(JTable table, int row) {
		// Get data from incoming table
		Long donationId = donationsPage.getDonationIdAt(row, true);
		String donor = donationsPage.incomingTableModel.getValueAt(row, 0).toString();
		String item = donationsPage.incomingTableModel.getValueAt(row, 1).toString();
		String qty = donationsPage.incomingTableModel.getValueAt(row, 2).toString();
		
		// Show custom rejection modal
		String reason = showRejectConfirmationModal(donor, item, qty);
		
		if (reason != null && !reason.trim().isEmpty()) {
			donationsPage.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
			
			new SwingWorker<Void, Void>() {
				@Override
				protected Void doInBackground() throws Exception {
					// Update backend
					donationsPage.getDonationService().updateDonationStatus(donationId, "Rejected", reason);
					
					// Log activity
					com.barangay.services.HistoryService.getInstance().logActivity("Rejected donation: " + item + " from " + donor + " (Reason: " + reason + ")");
					return null;
				}
				
				@Override
				protected void done() {
					donationsPage.setCursor(Cursor.getDefaultCursor());
					try {
						get();
						// Refresh tables
						donationsPage.loadDonationData();
						showRejectedSuccessModal(donor);
					} catch (Exception e) {
						e.printStackTrace();
						JOptionPane.showMessageDialog(SwingUtilities.getWindowAncestor(donationsPage), "Error updating donation status: " + e.getMessage());
					}
				}
			}.execute();
		}
	}
	
	// ⭐ Custom rejection confirmation modal
	private String showRejectConfirmationModal(String donor, String item, String qty) {
		Window parentWindow = SwingUtilities.getWindowAncestor(donationsPage);
		JDialog modal = new JDialog((Frame) parentWindow, "Reject Donation", true);
		modal.setSize(500, 400);
		modal.setLocationRelativeTo(parentWindow);
		modal.setLayout(new BorderLayout());
		
		// Main panel
		JPanel mainPanel = new JPanel();
		mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.Y_AXIS));
		mainPanel.setBorder(new EmptyBorder(30, 30, 30, 30));
		mainPanel.setBackground(Color.WHITE);
		
		// Title - "Reject Donation!" in red (LEFT ALIGNED)
		JPanel titlePanel = new JPanel(new BorderLayout());
		titlePanel.setOpaque(false);
		titlePanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
		JLabel titleLabel = new JLabel("Reject Donation!");
		titleLabel.setFont(new Font("Arial", Font.BOLD, 22));
		titleLabel.setForeground(Color.decode("#C41A1A")); // Red color
		titlePanel.add(titleLabel, BorderLayout.WEST);
		mainPanel.add(titlePanel);
		mainPanel.add(Box.createVerticalStrut(20));
		
		// Donation info - "Canned Goods from Jose Rizal" (LEFT ALIGNED)
		JPanel infoPanel = new JPanel(new BorderLayout());
		infoPanel.setOpaque(false);
		infoPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 25));
		JLabel donationInfoLabel = new JLabel(item + " from " + donor);
		donationInfoLabel.setFont(new Font("Arial", Font.BOLD, 16));
		donationInfoLabel.setForeground(Color.BLACK);
		infoPanel.add(donationInfoLabel, BorderLayout.WEST);
		mainPanel.add(infoPanel);
		mainPanel.add(Box.createVerticalStrut(15));
		
		// Expected Quantity (LEFT ALIGNED)
		JPanel qtyPanel = new JPanel(new BorderLayout());
		qtyPanel.setOpaque(false);
		qtyPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));
		JLabel qtyLabel = new JLabel("Expected Quantity: " + qty);
		qtyLabel.setFont(new Font("Arial", Font.PLAIN, 14));
		qtyLabel.setForeground(Color.BLACK);
		qtyPanel.add(qtyLabel, BorderLayout.WEST);
		mainPanel.add(qtyPanel);
		mainPanel.add(Box.createVerticalStrut(20));
		
		// Instruction text (LEFT ALIGNED)
		JPanel instructionPanel = new JPanel(new BorderLayout());
		instructionPanel.setOpaque(false);
		instructionPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));
		JLabel instructionLabel = new JLabel("Please provide the reason of rejecting this Donation.");
		instructionLabel.setFont(new Font("Arial", Font.PLAIN, 14));
		instructionLabel.setForeground(Color.BLACK);
		instructionPanel.add(instructionLabel, BorderLayout.WEST);
		mainPanel.add(instructionPanel);
		mainPanel.add(Box.createVerticalStrut(10));
		
		// Text field for reason (FULL WIDTH) with rounded corners
		JPanel textFieldPanel = new JPanel(new BorderLayout());
		textFieldPanel.setOpaque(false);
		textFieldPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
		
		// ⭐ Create custom rounded text field
		com.barangay.components.RoundedTextField reasonField = new com.barangay.components.RoundedTextField(20);
		reasonField.setFont(new Font("Arial", Font.PLAIN, 13));
		reasonField.putClientProperty("JTextField.placeholderText", "Ex. Quantity Mismatch: 250 pcs missing");
		reasonField.setPreferredSize(new Dimension(440, 40));
		
		textFieldPanel.add(reasonField, BorderLayout.CENTER);
		mainPanel.add(textFieldPanel);
		mainPanel.add(Box.createVerticalStrut(25));
		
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
		cancelButton.setPreferredSize(new Dimension(120, 35));
		cancelButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
		
		// Confirm button (red)
		JButton confirmButton = new JButton("Confirm");
		confirmButton.setBackground(Color.decode("#C41A1A"));
		confirmButton.setForeground(Color.WHITE);
		confirmButton.setFont(new Font("Arial", Font.BOLD, 13));
		confirmButton.setFocusPainted(false);
		confirmButton.setBorderPainted(false);
		confirmButton.setPreferredSize(new Dimension(120, 35));
		confirmButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
		
		// Store result
		final String[] result = {null};
		
		cancelButton.addActionListener(e -> {
			result[0] = null;
			modal.dispose();
		});
		
		confirmButton.addActionListener(e -> {
			String reason = reasonField.getText().trim();
			if (reason.isEmpty()) {
				JOptionPane.showMessageDialog(
					modal,
					"Please provide a reason for rejection.",
					"Reason Required",
					JOptionPane.WARNING_MESSAGE
				);
			} else {
				result[0] = reason;
				modal.dispose();
			}
		});
		
		// Allow Enter key to confirm
		reasonField.addActionListener(e -> confirmButton.doClick());
		
		buttonsPanel.add(cancelButton);
		buttonsPanel.add(confirmButton);
		
		mainPanel.add(buttonsPanel);
		
		modal.add(mainPanel);
		modal.setVisible(true);
		
		return result[0];
	}

}

/* ======================================================
   STATUS CELL RENDERER — for history table
   ====================================================== */
class StatusCellRenderer extends DefaultTableCellRenderer {
	private static final long serialVersionUID = 1L;
	
	@Override
	public Component getTableCellRendererComponent(JTable table, Object value,
			boolean isSelected, boolean hasFocus, int row, int column) {
		
		Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
		c.setFont(c.getFont().deriveFont(Font.BOLD));
		setHorizontalAlignment(JLabel.CENTER);
		
		String status = value != null ? value.toString() : "";
		if (status.equals("Approved")) {
			c.setForeground(new Color(40, 167, 69)); // Green
		} else if (status.equals("Rejected") || status.equals("Declined")) {
			c.setForeground(new Color(196, 26, 26)); // Red
		} else {
			c.setForeground(Color.BLACK);
		}
		
		return c;
	}
}

/* ======================================================
   MONEY CONVERSION RENDERER/EDITOR
   ====================================================== */
class MoneyConversionRenderer extends JPanel implements TableCellRenderer {
    private JButton convertBtn;

    public MoneyConversionRenderer() {
        setLayout(new FlowLayout(FlowLayout.CENTER, 5, 2));
        setOpaque(true);
        setBackground(Color.WHITE);

        convertBtn = new JButton("Convert to Items");
        convertBtn.setBackground(new Color(39, 134, 155));
        convertBtn.setForeground(Color.WHITE);
        convertBtn.setFont(new Font("Arial", Font.BOLD, 12));
        convertBtn.setFocusPainted(false);
        convertBtn.setBorderPainted(false);
        convertBtn.setPreferredSize(new Dimension(150, 30));
        add(convertBtn);
    }

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int col) {
        if (isSelected) {
            setBackground(table.getSelectionBackground());
        } else {
            setBackground(Color.WHITE);
        }
        return this;
    }
}

class MoneyConversionEditor extends DefaultCellEditor {
    private JButton button;
    private long donationId;
    private DonationsPage parent;

    public MoneyConversionEditor(DonationsPage parent) {
        super(new JCheckBox());
        this.parent = parent;
        button = new JButton("Convert to Items");
        button.setBackground(new Color(39, 134, 155));
        button.setForeground(Color.WHITE);
        button.setFont(new Font("Arial", Font.BOLD, 12));
        button.addActionListener(e -> {
            fireEditingStopped();
            parent.showConversionDialog(donationId);
        });
    }

    @Override
    public Component getTableCellEditorComponent(JTable table, Object value, boolean isSelected, int row, int column) {
        donationId = parent.moneyRowToIdMap.get(row);
        return button;
    }
}

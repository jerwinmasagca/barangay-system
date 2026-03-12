package com.barangay.pages;

import com.barangay.utils.GradientPanel;
import com.barangay.utils.SupabaseClient;
import com.barangay.utils.UIHelper;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonElement;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.net.URI;
import java.net.URL;
import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.util.HashMap;

public class ApprovalPage extends GradientPanel {
	private static final long serialVersionUID = 1L;
	
	// Define custom colors
	private static final Color CUSTOM_TEAL = Color.decode("#27869B");
	private static final Color CUSTOM_ORANGE = Color.decode("#F5901A");
	private static final Color LIGHT_BLUE_BG = new Color(230, 240, 245);
	
	// Database and table management
	private SupabaseClient supabaseClient;
	private DefaultTableModel accountVerificationModel;
	private DefaultTableModel applicationApprovalModel;
	private JComboBox<String> accountStatusCombo;
	private JComboBox<String> applicationStatusCombo;

	// Pagination variables
	private int currentAccountPage = 1;
	private int currentApplicationPage = 1;
	private final int rowsPerPage = 10;
	
	private List<Object[]> allAccountData = new ArrayList<>();
	private List<Object[]> allApplicationData = new ArrayList<>();
	
	private JPanel accountPaginationPanel;
	private JPanel applicationPaginationPanel;
	
	private JTextField accountSearchField;
	private JTextField applicationSearchField;
	private final String ACCOUNT_SEARCH_PLACEHOLDER = "Search Name & Email";
	private final String APP_SEARCH_PLACEHOLDER = "Search Name & Application ID";
	
	// =======================
	// ROUNDED PANEL HELPER
	// =======================
	static class RoundedPanel extends JPanel {
		private static final long serialVersionUID = 1L;
		private final int radius;
		private boolean hasBorder = false;

		public RoundedPanel(int radius) {
			this.radius = radius;
			setOpaque(false);
		}

		public RoundedPanel(int radius, boolean hasBorder) {
			this.radius = radius;
			this.hasBorder = hasBorder;
			setOpaque(false);
		}

		@Override
		protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

			g2.setColor(getBackground());
			g2.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);

			if (hasBorder) {
				g2.setColor(new Color(224, 224, 224));
				g2.setStroke(new BasicStroke(1));
				g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
			}

			g2.dispose();
			super.paintComponent(g);
		}
	}
	
	public ApprovalPage() {
		setLayout(new BorderLayout());
		
		// Initialize Supabase client
		try {
			supabaseClient = SupabaseClient.getInstance();
		} catch (Exception e) {
			System.err.println("Failed to initialize Supabase client: " + e.getMessage());
			e.printStackTrace();
		}
		
		JPanel wrapper = new JPanel(new BorderLayout());
		wrapper.setOpaque(false);
		wrapper.setBorder(new EmptyBorder(20, 20, 20, 20));

		// Page Title
		JLabel pageTitle = new JLabel("ACCOUNT & APPLICATION APPROVALS");
		pageTitle.setFont(new Font("Arial", Font.BOLD, 24));
		pageTitle.setForeground(Color.BLACK);
		pageTitle.setBorder(new EmptyBorder(0, 0, 20, 0));
		wrapper.add(pageTitle, BorderLayout.NORTH);

		// Tabbed Pane
		JTabbedPane tabbedPane = new JTabbedPane();
		tabbedPane.setFont(new Font("Arial", Font.BOLD, 14));
		tabbedPane.setForeground(CUSTOM_TEAL);
		tabbedPane.setBackground(LIGHT_BLUE_BG);
		tabbedPane.setBorder(null);
		tabbedPane.setOpaque(true);

		// Customize tab appearance to match InventoryPage
		tabbedPane.setUI(new javax.swing.plaf.basic.BasicTabbedPaneUI() {
			@Override
			protected void paintTabBackground(Graphics g, int tabPlacement, int tabIndex,
					int x, int y, int w, int h, boolean isSelected) {
				// Transparent background for tabs
			}

			@Override
			protected void paintTabBorder(Graphics g, int tabPlacement, int tabIndex,
					int x, int y, int w, int h, boolean isSelected) {
				Graphics2D g2d = (Graphics2D) g;
				if (isSelected) {
					g2d.setColor(CUSTOM_TEAL);
					g2d.setStroke(new BasicStroke(3));
					g2d.drawLine(x, y + h - 2, x + w, y + h - 2);
				}
			}

			@Override
			protected void paintText(Graphics g, int tabPlacement, Font font, FontMetrics metrics,
					int tabIndex, String title, Rectangle textRect, boolean isSelected) {
				g.setFont(isSelected ? font.deriveFont(Font.BOLD) : font);
				g.setColor(Color.BLACK);
				g.drawString(title, textRect.x, textRect.y + metrics.getAscent());
			}

			@Override
			protected void paintContentBorder(Graphics g, int tabPlacement, int selectedIndex) {
				// No border
			}
		});

		// Account Verification Tab
		JPanel accountVerificationPanel = createAccountVerificationPanel();
		tabbedPane.addTab("Account Verification", accountVerificationPanel);

		// Application Approval Tab
		JPanel applicationApprovalPanel = createApplicationApprovalPanel();
		tabbedPane.addTab("Application Approval", applicationApprovalPanel);

		// Rounded container for tabs (scoped background)
		RoundedPanel tabbedContainer = new RoundedPanel(20);
		tabbedContainer.setLayout(new BorderLayout());
		tabbedContainer.setBackground(LIGHT_BLUE_BG);
		tabbedContainer.setBorder(new EmptyBorder(15, 15, 15, 15));
		tabbedContainer.add(tabbedPane, BorderLayout.CENTER);

		wrapper.add(tabbedContainer, BorderLayout.CENTER);

		JScrollPane scrollPane = new JScrollPane(wrapper);
		scrollPane.setBorder(null);
		scrollPane.setOpaque(false);
		scrollPane.getViewport().setOpaque(false);
		scrollPane.getVerticalScrollBar().setUnitIncrement(16);

		add(scrollPane, BorderLayout.CENTER);
		
		// Initial data load
		loadProfilesByStatus("Pending");
		loadApplicationsByStatus("Pending");
		
		// ⭐ Real-time refresh every 20 seconds
		new Timer(20000, e -> {
			if (isShowing()) {
				loadProfilesByStatus((String) accountStatusCombo.getSelectedItem());
				loadApplicationsByStatus((String) applicationStatusCombo.getSelectedItem());
			}
		}).start();
	}

	// ======================================================
	// ACCOUNT VERIFICATION TAB
	// ======================================================
	private JPanel createAccountVerificationPanel() {
		// Main panel with light blue background
		JPanel panel = new JPanel(new BorderLayout(0, 0));
		panel.setBackground(LIGHT_BLUE_BG);
		panel.setBorder(new EmptyBorder(20, 20, 20, 20));

		// Top Controls Panel
		JPanel topPanel = new JPanel(new BorderLayout(10, 0));
		topPanel.setBackground(LIGHT_BLUE_BG);
		topPanel.setBorder(new EmptyBorder(0, 0, 15, 0));

		// Status Dropdown
		accountStatusCombo = new JComboBox<>(new String[]{
			"Pending", "Approved", "Rejected", "All"
		});
		accountStatusCombo.setPreferredSize(new Dimension(150, 35));
		accountStatusCombo.setFont(new Font("Arial", Font.PLAIN, 13));
		accountStatusCombo.setBackground(Color.WHITE);
		accountStatusCombo.setForeground(CUSTOM_TEAL);
		
		// Add action listener to filter by status
		accountStatusCombo.addActionListener(e -> {
			String selectedStatus = (String) accountStatusCombo.getSelectedItem();
			loadProfilesByStatus(selectedStatus);
		});
		
		JPanel leftPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
		leftPanel.setBackground(new Color(230, 240, 245));
		leftPanel.add(accountStatusCombo);
		topPanel.add(leftPanel, BorderLayout.WEST);

		// Search and Filter Panel
		JPanel rightPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
		rightPanel.setBackground(new Color(230, 240, 245));

		// Refactored Search Bar with separate icon and field
		RoundedPanel searchContainer = new RoundedPanel(20, true);
		searchContainer.setBackground(Color.WHITE);
		searchContainer.setLayout(new BorderLayout());
		searchContainer.setPreferredSize(new Dimension(300, 40));
		
		JLabel searchIcon = new JLabel(" 🔍 ");
		searchIcon.setForeground(Color.GRAY);
		searchIcon.setBorder(new EmptyBorder(0, 10, 0, 5));
		
		accountSearchField = new JTextField(ACCOUNT_SEARCH_PLACEHOLDER);
		accountSearchField.setFont(new Font("Arial", Font.PLAIN, 13));
		accountSearchField.setForeground(Color.GRAY);
		accountSearchField.setOpaque(false);
		accountSearchField.setBorder(new EmptyBorder(0, 5, 0, 10));
		
		accountSearchField.addFocusListener(new FocusAdapter() {
			@Override
			public void focusGained(FocusEvent e) {
				if (accountSearchField.getText().equals(ACCOUNT_SEARCH_PLACEHOLDER)) {
					accountSearchField.setText("");
					accountSearchField.setForeground(Color.BLACK);
				}
			}
			@Override
			public void focusLost(FocusEvent e) {
				if (accountSearchField.getText().isEmpty()) {
					accountSearchField.setText(ACCOUNT_SEARCH_PLACEHOLDER);
					accountSearchField.setForeground(Color.GRAY);
				}
			}
		});

		// Add dynamic search
		accountSearchField.addKeyListener(new KeyAdapter() {
			@Override
			public void keyReleased(KeyEvent e) {
				loadProfilesByStatus((String) accountStatusCombo.getSelectedItem());
			}
		});

		searchContainer.add(searchIcon, BorderLayout.WEST);
		searchContainer.add(accountSearchField, BorderLayout.CENTER);

		// Filter Button
		JButton filterButton = new JButton();
		filterButton.setPreferredSize(new Dimension(40, 40));
		filterButton.setBackground(Color.WHITE);
		filterButton.setBorder(BorderFactory.createLineBorder(new Color(224, 224, 224)));
		filterButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
		
		filterButton.setIcon(UIHelper.loadImageIcon(getClass(), "/com/barangay/assets/filter.png", 25, 25));
		if (filterButton.getIcon() == null || ((ImageIcon)filterButton.getIcon()).getIconWidth() <= 1) {
			filterButton.setText("⚙");
		}
		
		// Filter popup menu
		filterButton.addActionListener(e -> showFilterPopup(filterButton, true));

		rightPanel.add(searchContainer);
		rightPanel.add(filterButton);
		topPanel.add(rightPanel, BorderLayout.EAST);

		panel.add(topPanel, BorderLayout.NORTH);

		// Table with database columns (Status, ID, Address, ImageURL are hidden but stored)
		String[] columns = {"Full Name", "Email", "Contact", "Date Registered", "Status", "Action", "ID", "Address", "ImageURL"};

		// Create table model
		accountVerificationModel = new DefaultTableModel(columns, 0) {
			@Override
			public boolean isCellEditable(int row, int col) {
				return col == 5; // Only Action column is editable
			}
		};

		JTable table = new JTable(accountVerificationModel);
		table.setRowHeight(50);
		table.setFont(new Font("Arial", Font.PLAIN, 13));
		table.setShowGrid(false);
		table.setIntercellSpacing(new Dimension(0, 0));

		// Header styling
		JTableHeader header = table.getTableHeader();
		header.setBackground(CUSTOM_TEAL);
		header.setForeground(Color.WHITE);
		header.setFont(new Font("Arial", Font.BOLD, 14));
		header.setPreferredSize(new Dimension(header.getPreferredSize().width, 45));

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

		for (int i = 0; i < table.getColumnCount() - 1; i++) {
			table.getColumnModel().getColumn(i).setCellRenderer(boldCenterRenderer);
		}

		// Action buttons renderer and editor
		table.getColumnModel().getColumn(5).setCellRenderer(new ActionButtonRenderer());
		table.getColumnModel().getColumn(5).setCellEditor(new ActionButtonEditor(table));
		
		// Set Status color coding
		table.getColumnModel().getColumn(4).setCellRenderer(new StatusCellRenderer());
		
		// Hide the ID column (column 6)
		table.getColumnModel().getColumn(6).setMinWidth(0);
		table.getColumnModel().getColumn(6).setMaxWidth(0);
		table.getColumnModel().getColumn(6).setWidth(0);

		// Hide the Address column (column 7)
		table.getColumnModel().getColumn(7).setMinWidth(0);
		table.getColumnModel().getColumn(7).setMaxWidth(0);
		table.getColumnModel().getColumn(7).setWidth(0);

		// Hide the ImageURL column (column 8)
		table.getColumnModel().getColumn(8).setMinWidth(0);
		table.getColumnModel().getColumn(8).setMaxWidth(0);
		table.getColumnModel().getColumn(8).setWidth(0);

		JScrollPane tableScroll = new JScrollPane(table);
		tableScroll.setBorder(BorderFactory.createLineBorder(new Color(220, 220, 220)));
		tableScroll.setOpaque(false);
		tableScroll.getViewport().setOpaque(false);
		panel.add(tableScroll, BorderLayout.CENTER);
		
		// Pagination Panel
		accountPaginationPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 0));
		accountPaginationPanel.setOpaque(false);
		accountPaginationPanel.setBorder(new EmptyBorder(10, 0, 0, 0));
		panel.add(accountPaginationPanel, BorderLayout.SOUTH);
		
		// Load initial data (Pending profiles)
		loadProfilesByStatus("Pending");

		return panel;
	}

	// ======================================================
	// APPLICATION APPROVAL TAB
	// ======================================================
	private JPanel createApplicationApprovalPanel() {
		// Main panel
		JPanel panel = new JPanel(new BorderLayout(0, 0));
		panel.setBackground(LIGHT_BLUE_BG);
		panel.setBorder(new EmptyBorder(20, 20, 20, 20));

		// Top Controls Panel
		JPanel topPanel = new JPanel(new BorderLayout(10, 0));
		topPanel.setBackground(LIGHT_BLUE_BG);
		topPanel.setBorder(new EmptyBorder(0, 0, 15, 0));

		// Status Dropdown
		applicationStatusCombo = new JComboBox<>(new String[]{
			"Pending", "Approved", "Declined", "All"
		});
		applicationStatusCombo.setPreferredSize(new Dimension(150, 35));
		applicationStatusCombo.setFont(new Font("Arial", Font.PLAIN, 13));
		applicationStatusCombo.setBackground(Color.WHITE);
		applicationStatusCombo.setForeground(CUSTOM_TEAL);
		
		// Add action listener to filter by status
		applicationStatusCombo.addActionListener(e -> {
			String selectedStatus = (String) applicationStatusCombo.getSelectedItem();
			loadApplicationsByStatus(selectedStatus);
		});
		
		JPanel leftPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
		leftPanel.setBackground(new Color(230, 240, 245));
		leftPanel.add(applicationStatusCombo);
		topPanel.add(leftPanel, BorderLayout.WEST);

		// Search and Filter Panel
		JPanel rightPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
		rightPanel.setBackground(new Color(230, 240, 245));

		// Refactored Search Bar with separate icon and field
		RoundedPanel searchContainer = new RoundedPanel(20, true);
		searchContainer.setBackground(Color.WHITE);
		searchContainer.setLayout(new BorderLayout());
		searchContainer.setPreferredSize(new Dimension(300, 40));
		
		JLabel searchIcon = new JLabel(" 🔍 ");
		searchIcon.setForeground(Color.GRAY);
		searchIcon.setBorder(new EmptyBorder(0, 10, 0, 5));
		
		applicationSearchField = new JTextField(APP_SEARCH_PLACEHOLDER);
		applicationSearchField.setFont(new Font("Arial", Font.PLAIN, 13));
		applicationSearchField.setForeground(Color.GRAY);
		applicationSearchField.setOpaque(false);
		applicationSearchField.setBorder(new EmptyBorder(0, 5, 0, 10));
		
		applicationSearchField.addFocusListener(new FocusAdapter() {
			@Override
			public void focusGained(FocusEvent e) {
				if (applicationSearchField.getText().equals(APP_SEARCH_PLACEHOLDER)) {
					applicationSearchField.setText("");
					applicationSearchField.setForeground(Color.BLACK);
				}
			}
			@Override
			public void focusLost(FocusEvent e) {
				if (applicationSearchField.getText().isEmpty()) {
					applicationSearchField.setText(APP_SEARCH_PLACEHOLDER);
					applicationSearchField.setForeground(Color.GRAY);
				}
			}
		});

		// Add dynamic search
		applicationSearchField.addKeyListener(new KeyAdapter() {
			@Override
			public void keyReleased(KeyEvent e) {
				loadApplicationsByStatus((String) applicationStatusCombo.getSelectedItem());
			}
		});

		searchContainer.add(searchIcon, BorderLayout.WEST);
		searchContainer.add(applicationSearchField, BorderLayout.CENTER);

		// Filter Button
		JButton filterButton = new JButton();
		filterButton.setPreferredSize(new Dimension(40, 40));
		filterButton.setBackground(Color.WHITE);
		filterButton.setBorder(BorderFactory.createLineBorder(new Color(224, 224, 224)));
		filterButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
		
		filterButton.setIcon(UIHelper.loadImageIcon(getClass(), "/com/barangay/assets/filter.png", 25, 25));
		if (filterButton.getIcon() == null || ((ImageIcon)filterButton.getIcon()).getIconWidth() <= 1) {
			filterButton.setText("⚙");
		}
		
		filterButton.addActionListener(e -> showFilterPopup(filterButton, false));

		rightPanel.add(searchContainer);
		rightPanel.add(filterButton);
		topPanel.add(rightPanel, BorderLayout.EAST);

		panel.add(topPanel, BorderLayout.NORTH);

		// Table - User, ID, Item, Date, Action + 9 hidden columns = 14 total
		String[] columns = {"User", "App ID", "Item Requested", "Date Applied", "Status", "Action", 
						  "Full App ID", "User ID", "Email", "Contact", "Address", "ImageURL", "Drive ID", "Proof Image"};

		applicationApprovalModel = new DefaultTableModel(columns, 0) {
			@Override
			public boolean isCellEditable(int row, int col) {
				return col == 5; // Only Action column is editable
			}
		};

		JTable table = new JTable(applicationApprovalModel);
		table.setRowHeight(50);
		table.setFont(new Font("Arial", Font.PLAIN, 13));
		table.setShowGrid(false);
		table.setIntercellSpacing(new Dimension(0, 0));

		// Header styling
		JTableHeader header = table.getTableHeader();
		header.setBackground(CUSTOM_TEAL);
		header.setForeground(Color.WHITE);
		header.setFont(new Font("Arial", Font.BOLD, 14));
		header.setPreferredSize(new Dimension(header.getPreferredSize().width, 45));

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

		for (int i = 0; i < table.getColumnCount() - 1; i++) {
			table.getColumnModel().getColumn(i).setCellRenderer(boldCenterRenderer);
		}

		// Action buttons renderer and editor
		table.getColumnModel().getColumn(5).setCellRenderer(new ActionButtonRenderer());
		table.getColumnModel().getColumn(5).setCellEditor(new ActionButtonEditor(table));
		
		// Set Status color coding
		table.getColumnModel().getColumn(4).setCellRenderer(new StatusCellRenderer());
		
		// Hide the extra columns (6 to 13)
		for (int i = 6; i <= 13; i++) {
			table.getColumnModel().getColumn(i).setMinWidth(0);
			table.getColumnModel().getColumn(i).setMaxWidth(0);
			table.getColumnModel().getColumn(i).setWidth(0);
		}

		JScrollPane tableScroll = new JScrollPane(table);
		tableScroll.setBorder(BorderFactory.createLineBorder(new Color(220, 220, 220)));
		tableScroll.setOpaque(false);
		tableScroll.getViewport().setOpaque(false);
		panel.add(tableScroll, BorderLayout.CENTER);
		
		// Pagination Panel
		applicationPaginationPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 0));
		applicationPaginationPanel.setOpaque(false);
		applicationPaginationPanel.setBorder(new EmptyBorder(10, 0, 0, 0));
		panel.add(applicationPaginationPanel, BorderLayout.SOUTH);
		
		// Load initial data (Pending applications)
		loadApplicationsByStatus("Pending");

		return panel;
	}

	// ======================================================
	// FILTER POPUP MENU
	// ======================================================
	// Track filter/sort state
	private String timeFilter = "All Time";
	private String sortOrder = "A-Z";

	private void showFilterPopup(JButton filterButton, boolean isAccountTab) {
		JPopupMenu popup = new JPopupMenu();
		popup.setBorder(BorderFactory.createLineBorder(new Color(200, 200, 200)));
		
		// Filter section
		JLabel filterLabel = new JLabel("Filter:");
		filterLabel.setFont(new Font("Arial", Font.BOLD, 12));
		filterLabel.setBorder(new EmptyBorder(5, 10, 5, 10));
		popup.add(filterLabel);
		
		ButtonGroup filterGroup = new ButtonGroup();
		String[] filterOptions = {"Today", "7 days", "1 month", "3 months", "All Time"};
		for (String option : filterOptions) {
			JRadioButtonMenuItem item = new JRadioButtonMenuItem(option);
			item.setFont(new Font("Arial", Font.PLAIN, 12));
			if (option.equals(timeFilter)) item.setSelected(true);
			item.addActionListener(e -> {
				timeFilter = option;
				if (isAccountTab) loadProfilesByStatus((String) accountStatusCombo.getSelectedItem());
				else loadApplicationsByStatus((String) applicationStatusCombo.getSelectedItem());
			});
			filterGroup.add(item);
			popup.add(item);
		}
		
		popup.addSeparator();
		
		// Sort section
		JLabel sortLabel = new JLabel("Sort by:");
		sortLabel.setFont(new Font("Arial", Font.BOLD, 12));
		sortLabel.setBorder(new EmptyBorder(5, 10, 5, 10));
		popup.add(sortLabel);
		
		ButtonGroup sortGroup = new ButtonGroup();
		String[] sortOptions = {"A-Z", "Z-A"};
		for (String option : sortOptions) {
			JRadioButtonMenuItem item = new JRadioButtonMenuItem(option);
			item.setFont(new Font("Arial", Font.PLAIN, 12));
			if (option.equals(sortOrder)) item.setSelected(true);
			item.addActionListener(e -> {
				sortOrder = option;
				if (isAccountTab) loadProfilesByStatus((String) accountStatusCombo.getSelectedItem());
				else loadApplicationsByStatus((String) applicationStatusCombo.getSelectedItem());
			});
			sortGroup.add(item);
			popup.add(item);
		}
		
		popup.show(filterButton, -popup.getPreferredSize().width + filterButton.getWidth(), 
				   filterButton.getHeight());
	}

	// ======================================================
	// ACTION BUTTON RENDERER
	// ======================================================
	class ActionButtonRenderer extends JPanel implements TableCellRenderer {
		private static final long serialVersionUID = 1L;
		private JButton approveBtn;
		private JButton declineBtn;
		private JButton infoBtn;

		public ActionButtonRenderer() {
			setLayout(new FlowLayout(FlowLayout.CENTER, 5, 5));
			setOpaque(true);
			setBackground(Color.WHITE);

			// Approve button (Green checkmark with icon)
			approveBtn = createRoundButton(UIHelper.loadImageIcon(getClass(), "/com/barangay/assets/check.png", 35, 35), new Color(40, 167, 69));
			if (approveBtn.getIcon() == null || ((ImageIcon)approveBtn.getIcon()).getIconWidth() <= 1) {
				approveBtn.setText("✓");
			}
			
			// Decline button (Red X with icon)
			declineBtn = createRoundButton(UIHelper.loadImageIcon(getClass(), "/com/barangay/assets/ex.png", 35, 35), new Color(196, 26, 26));
			if (declineBtn.getIcon() == null || ((ImageIcon)declineBtn.getIcon()).getIconWidth() <= 1) {
				declineBtn.setText("✕");
			}
			
			// Info button (Blue i)
			infoBtn = createRoundButton(null, CUSTOM_TEAL);
			infoBtn.setText("i");

			add(approveBtn);
			add(declineBtn);
			add(infoBtn);
		}

		private JButton createRoundButton(ImageIcon icon, Color bgColor) {
			JButton btn = new JButton(icon) {
				@Override
				protected void paintComponent(Graphics g) {
					// Only draw background for text buttons (info button)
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
						
						// Draw rounded square for text buttons only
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
				boolean isSelected, boolean hasFocus, int row, int column) {
			
			// Remove all buttons first
			removeAll();
			
			// Check if this is Account Verification tab (9 columns with hidden Status, ID, Address, ImageURL)
			if (table.getColumnCount() == 9) {
				// Get the status from the hidden column (column 4)
				String rowStatus = table.getValueAt(row, 4).toString();
				
				// Show buttons based on THIS ROW's status
				if ("Pending".equals(rowStatus)) {
					// Show all three buttons for Pending records
					add(approveBtn);
					add(declineBtn);
					add(infoBtn);
				} else {
					// For Active/Approved or Rejected, show only info button
					add(infoBtn);
				}
			} else if (table.getColumnCount() == 14) {
				// Application Approval tab
				// Get status from column 4 (swapped with Action)
				String rowStatus = table.getValueAt(row, 4).toString();
				if ("Pending".equals(rowStatus)) {
					add(approveBtn);
					add(declineBtn);
					add(infoBtn);
				} else {
					add(infoBtn);
				}
			} else {
				// Generic fallback - show all buttons
				add(approveBtn);
				add(declineBtn);
				add(infoBtn);
			}
			
			if (isSelected) {
				setBackground(table.getSelectionBackground());
			} else {
				setBackground(Color.WHITE);
			}
			
			revalidate();
			repaint();
			
			return this;
		}
	}

	// ======================================================
	// ACTION BUTTON EDITOR
	// ======================================================
	class ActionButtonEditor extends AbstractCellEditor implements TableCellEditor {
		private static final long serialVersionUID = 1L;
		private JPanel panel;
		private JButton approveBtn;
		private JButton declineBtn;
		private JButton infoBtn;
		private JTable table;

		public ActionButtonEditor(JTable table) {
			this.table = table;
			panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 5));
			panel.setBackground(Color.WHITE);

			// Approve button (with icon)
			approveBtn = createRoundButton(UIHelper.loadImageIcon(getClass(), "/com/barangay/assets/check.png", 35, 35), new Color(40, 167, 69));
			if (approveBtn.getIcon() == null || ((ImageIcon)approveBtn.getIcon()).getIconWidth() <= 1) {
				approveBtn.setText("✓");
			}
			approveBtn.addActionListener(e -> {
				int row = table.getEditingRow(); // Capture row index while still editing
				if (row < 0) row = table.getSelectedRow(); // Fallback if not editing
				
				// Stop editing after capturing the row
				fireEditingStopped();
				
				System.out.println("Approve clicked. Row: " + row + ", Column count: " + table.getColumnCount());
				
				if (row < 0) {
					com.barangay.utils.SweetAlert.showWarning((Frame) SwingUtilities.getWindowAncestor(table), "Selection Required", "Please select a row first.");
					return;
				}
				
				String name = table.getValueAt(row, 0).toString();
				
				// Tab detection
				// Check if this is Account Verification tab (9 columns with hidden Status, ID, Address, ImageURL)
				if (table.getColumnCount() == 9) {
					// Account Verification - show custom approve dialog
					int confirm = showCustomApproveDialog();
					if (confirm == JOptionPane.YES_OPTION) {
						try {
							// Get ID from the hidden column 6
							String profileId = table.getValueAt(row, 6).toString();
							System.out.println("Approving profile with ID: " + profileId);
							
							JsonObject updateData = new JsonObject();
							updateData.addProperty("account_status", "Approved");
							updateData.addProperty("is_verified", true);
							
							// Update database using ID (Primary Key)
							supabaseClient.update("profiles", "id=eq." + profileId, updateData);
							System.out.println("Database updated successfully.");
							
							// Log activity
							com.barangay.services.HistoryService.getInstance().logActivity("Approved resident account: " + name);
							
							com.barangay.utils.SweetAlert.showSuccess((Frame) SwingUtilities.getWindowAncestor(table), "Approved!", "You successfully approved this account.");
						
							// Refresh
							String filter = (accountStatusCombo != null) ? accountStatusCombo.getSelectedItem().toString() : "All";
							loadProfilesByStatus(filter);
							
						} catch (Exception ex) {
							ex.printStackTrace();
							com.barangay.utils.SweetAlert.showError((Frame) SwingUtilities.getWindowAncestor(table), "Error", "Error updating account: " + ex.getMessage());
						}
					}
				} else if (table.getColumnCount() == 14) {
					// Application Approval - show custom approve dialog
					int confirm = showCustomApproveDialog();
					if (confirm == JOptionPane.YES_OPTION) {
						try {
							// Get App ID from the hidden column 6
							String appId = table.getValueAt(row, 6).toString();
							System.out.println("Approving application with ID: " + appId);
							
							JsonObject updateData = new JsonObject();
							updateData.addProperty("status", "Approved");
							
							// Update database using App ID
							supabaseClient.update("relief_applications", "app_id=eq." + appId, updateData);
							
							// Log activity
							com.barangay.services.HistoryService.getInstance().logActivity("Approved application: " + appId + " (Resident: " + name + ")");
							
							com.barangay.utils.SweetAlert.showSuccess((Frame) SwingUtilities.getWindowAncestor(table), "Approved!", "You successfully approved this application.");
						
							// Refresh
							String filter = (applicationStatusCombo != null) ? applicationStatusCombo.getSelectedItem().toString() : "All";
							loadApplicationsByStatus(filter);
							
						} catch (Exception ex) {
							ex.printStackTrace();
							com.barangay.utils.SweetAlert.showError((Frame) SwingUtilities.getWindowAncestor(table), "Error", "Error updating application: " + ex.getMessage());
						}
					}
				} else {
					// Generic fallback
					String idForLog = table.getValueAt(row, 1).toString();
					showApplicationDetailsModal(name, idForLog, table.getValueAt(row, 2).toString(), table.getValueAt(row, 3).toString());
					if (showCustomApproveDialog() == JOptionPane.YES_OPTION) {
						// Log activity even in fallback
						com.barangay.services.HistoryService.getInstance().logActivity("Approved action (Generic): " + idForLog + " (Resident: " + name + ")");
						com.barangay.utils.SweetAlert.showSuccess((Frame) SwingUtilities.getWindowAncestor(table), "Approved!", "Action has been successfully approved.");
					}
				}
			});

			// Decline button (with icon)
			declineBtn = createRoundButton(UIHelper.loadImageIcon(getClass(), "/com/barangay/assets/ex.png", 35, 35), new Color(196, 26, 26));
			if (declineBtn.getIcon() == null || ((ImageIcon)declineBtn.getIcon()).getIconWidth() <= 1) {
				declineBtn.setText("✕");
			}
			declineBtn.addActionListener(e -> {
				int row = table.getEditingRow();
				if (row < 0) row = table.getSelectedRow();
				
				// Stop editing
				fireEditingStopped();
				
				if (row < 0) {
					com.barangay.utils.SweetAlert.showWarning((Frame) SwingUtilities.getWindowAncestor(table), "Selection Required", "Please select a row first.");
					return;
				}
				
				String name = table.getValueAt(row, 0).toString();
				
				if (table.getColumnCount() == 9) {
					// Account Verification
					String reason = showCustomDeclineDialog();
					if (reason != null && !reason.trim().isEmpty()) {
						try {
							// Get ID from the hidden column 6
							String profileId = table.getValueAt(row, 6).toString();
							System.out.println("Declining profile with ID: " + profileId);
							
							JsonObject updateData = new JsonObject();
							updateData.addProperty("account_status", "Rejected");
							updateData.addProperty("rejection_reason", reason);
							
							// Update database using ID (Primary Key)
							supabaseClient.update("profiles", "id=eq." + profileId, updateData);
							
							// Log activity
							com.barangay.services.HistoryService.getInstance().logActivity("Rejected resident account: " + name + " (Reason: " + reason + ")");
							
							com.barangay.utils.SweetAlert.showSuccess((Frame) SwingUtilities.getWindowAncestor(table), "Rejected!", "Account verification has been rejected.");
							
							String filter = (accountStatusCombo != null) ? accountStatusCombo.getSelectedItem().toString() : "All";
							loadProfilesByStatus(filter);
						} catch (Exception ex) {
							ex.printStackTrace();
							com.barangay.utils.SweetAlert.showError((Frame) SwingUtilities.getWindowAncestor(table), "Error", "Error rejecting account: " + ex.getMessage());
						}
					}
				} else if (table.getColumnCount() == 14) {
					// Application Approval
					String reason = showCustomDeclineDialog();
					if (reason != null && !reason.trim().isEmpty()) {
						try {
							// Get App ID from the hidden column 6
							String appId = table.getValueAt(row, 6).toString();
							
							JsonObject updateData = new JsonObject();
							updateData.addProperty("status", "Declined");
							updateData.addProperty("admin_notes", reason);
							
							// Update database
							supabaseClient.update("relief_applications", "app_id=eq." + appId, updateData);
							
							// Log activity
							com.barangay.services.HistoryService.getInstance().logActivity("Declined application: " + appId + " (Resident: " + name + ", Reason: " + reason + ")");
							
							com.barangay.utils.SweetAlert.showSuccess((Frame) SwingUtilities.getWindowAncestor(table), "Declined!", "Application has been successfully declined.");
							
							// Refresh
							String filter = (applicationStatusCombo != null) ? applicationStatusCombo.getSelectedItem().toString() : "All";
							loadApplicationsByStatus(filter);
						} catch (Exception ex) {
							ex.printStackTrace();
							com.barangay.utils.SweetAlert.showError((Frame) SwingUtilities.getWindowAncestor(table), "Error", "Error rejecting application: " + ex.getMessage());
						}
					}
				} else {
					// Application Approval Fallback
					String appId = table.getValueAt(row, 1).toString();
					showApplicationDetailsModal(name, appId, table.getValueAt(row, 2).toString(), table.getValueAt(row, 3).toString());
					String reason = showCustomDeclineDialog();
					if (reason != null) {
						com.barangay.utils.SweetAlert.showSuccess((Frame) SwingUtilities.getWindowAncestor(table), "Declined!", "Action has been successfully declined.");
					}
				}
			});

			// Info button
			infoBtn = createRoundButton(null, CUSTOM_TEAL);
			infoBtn.setText("i");
			infoBtn.addActionListener(e -> {
				int row = table.getSelectedRow();
				if (row >= 0) {
					String name = table.getValueAt(row, 0).toString();
					
					// Detect which table we're in based on column count
					if (table.getColumnCount() == 9) {
						// Account Verification tab
						String contact = table.getValueAt(row, 2).toString();
						String date = table.getValueAt(row, 3).toString();
						String address = table.getValueAt(row, 7).toString();
						String idImageUrl = table.getValueAt(row, 8).toString();
						showResidentDetailsModal(name, date, contact, address, idImageUrl);
					} else if (table.getColumnCount() == 14) {
						// Application Approval tab
						String date = table.getValueAt(row, 3).toString();
						String contact = table.getValueAt(row, 9).toString();
						String address = table.getValueAt(row, 10).toString();
						String idImageUrl = table.getValueAt(row, 11).toString();
						String proofImageUrl = table.getValueAt(row, 13) != null ? table.getValueAt(row, 13).toString() : "";
						
						// For application approval, we always want to show the proof image section
						showResidentDetailsModal(name, date, contact, address, idImageUrl, proofImageUrl, true);
					} else {
						// Generic fallback (5 columns)
						String appId = table.getValueAt(row, 1).toString();
						showApplicationDetailsModal(name, appId, table.getValueAt(row, 2).toString(), table.getValueAt(row, 3).toString());
					}
				}
				fireEditingStopped();
			});

			panel.add(approveBtn);
			panel.add(declineBtn);
			panel.add(infoBtn);
		}

		private JButton createRoundButton(ImageIcon icon, Color bgColor) {
			JButton btn = new JButton(icon) {
				@Override
				protected void paintComponent(Graphics g) {
					// Only draw background for text buttons (info button)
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
						
						// Draw rounded square for text buttons only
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
			
			// Remove all buttons first
			panel.removeAll();
			
			// Check if this is Account Verification tab (9 columns with hidden Status, ID, Address, ImageURL)
			if (table.getColumnCount() == 9) {
				// Get the status from the hidden column (column 4)
				String rowStatus = table.getValueAt(row, 4).toString();
				
				// Show buttons based on THIS ROW's status
				if ("Pending".equals(rowStatus)) {
					// Show all three buttons for Pending records
					panel.add(approveBtn);
					panel.add(declineBtn);
					panel.add(infoBtn);
				} else {
					// For Active/Approved or Rejected, show only info button
					panel.add(infoBtn);
				}
			} else if (table.getColumnCount() == 14) {
				// Application Approval tab
				// Get status from column 4
				String rowStatus = table.getValueAt(row, 4).toString();
				if ("Pending".equals(rowStatus)) {
					panel.add(approveBtn);
					panel.add(declineBtn);
					panel.add(infoBtn);
				} else {
					panel.add(infoBtn);
				}
			} else {
				// Generic fallback - show all buttons
				panel.add(approveBtn);
				panel.add(declineBtn);
				panel.add(infoBtn);
			}
			
			panel.revalidate();
			panel.repaint();
			
			return panel;
		}

		@Override
		public Object getCellEditorValue() {
			return "";
		}
	}
	
	// ======================================================
	// DATABASE LOADING METHODS
	// ======================================================
	
	/**
	 * Load profiles from database filtered by status
	 */
	private void loadProfilesByStatus(String status) {
		if (supabaseClient == null || accountVerificationModel == null) {
			return;
		}
		
		new Thread(() -> {
			try {
				// Build filter based on status
				String filter = null;
				
				switch (status) {
					case "Pending":
						filter = "account_status=eq.Pending";
						break;
					case "Approved":
						filter = "account_status=eq.Approved";
						break;
					case "Rejected":
						filter = "account_status=eq.Rejected";
						break;
					case "All":
						filter = null;
						break;
				}
				
				String searchQuery = (accountSearchField != null) ? accountSearchField.getText().trim() : "";
				if (searchQuery.equals(ACCOUNT_SEARCH_PLACEHOLDER)) searchQuery = "";
				
				// Fetch profiles from database
				JsonArray profiles = supabaseClient.select(
					"profiles",
					"id,full_name,email,contact_number,created_at,account_status,house_number,street,barangay,city,id_image_url,household_id",
					filter
				);
				
				// Collect data for pagination (DONE IN BACKGROUND)
				List<Object[]> collectedData = new ArrayList<>();
				java.time.LocalDate now = java.time.LocalDate.now();
				
				for (JsonElement element : profiles) {
					JsonObject profile = element.getAsJsonObject();
					
					String fullName = profile.has("full_name") && !profile.get("full_name").isJsonNull() 
						? profile.get("full_name").getAsString() : "N/A";
					String email = profile.has("email") && !profile.get("email").isJsonNull() 
						? profile.get("email").getAsString() : "N/A";
					String contact = profile.has("contact_number") && !profile.get("contact_number").isJsonNull() 
						? profile.get("contact_number").getAsString() : "N/A";
					String createdAt = profile.has("created_at") && !profile.get("created_at").isJsonNull() 
						? profile.get("created_at").getAsString() : "N/A";
					String accountStatus = profile.has("account_status") && !profile.get("account_status").isJsonNull() 
						? profile.get("account_status").getAsString() : "Pending";
					String profileId = profile.has("id") && !profile.get("id").isJsonNull() 
						? profile.get("id").getAsString() : "";
					
					String houseNum = profile.has("house_number") && !profile.get("house_number").isJsonNull() ? profile.get("house_number").getAsString() : "";
					String street = profile.has("street") && !profile.get("street").isJsonNull() ? profile.get("street").getAsString() : "";
					String barangay = profile.has("barangay") && !profile.get("barangay").isJsonNull() ? profile.get("barangay").getAsString() : "";
					String city = profile.has("city") && !profile.get("city").isJsonNull() ? profile.get("city").getAsString() : "";
					String fullAddress = (houseNum + " " + street + " " + barangay + " " + city).trim();
					
					String idImageUrl = profile.has("id_image_url") && !profile.get("id_image_url").isJsonNull() 
						? profile.get("id_image_url").getAsString() : "";
					
					// Time Filtering
					if (!"All Time".equals(timeFilter) && createdAt.length() >= 10) {
						java.time.LocalDate createdDate = java.time.LocalDate.parse(createdAt.substring(0, 10));
						boolean include = false;
						switch (timeFilter) {
							case "Today": include = createdDate.isEqual(now); break;
							case "7 days": include = createdDate.isAfter(now.minusDays(7)); break;
							case "1 month": include = createdDate.isAfter(now.minusMonths(1)); break;
							case "3 months": include = createdDate.isAfter(now.minusMonths(3)); break;
						}
						if (!include) continue;
					}

					// Client-side Search Filtering
					if (!searchQuery.isEmpty()) {
						String q = searchQuery.toLowerCase();
						if (!fullName.toLowerCase().contains(q) && !email.toLowerCase().contains(q)) {
							continue;
						}
					}

					collectedData.add(new Object[]{ fullName, email, contact, createdAt, accountStatus, "", profileId, fullAddress, idImageUrl });
				}

				// Sorting
				collectedData.sort((a, b) -> {
					String nameA = (String) a[0];
					String nameB = (String) b[0];
					return "A-Z".equals(sortOrder) ? nameA.compareToIgnoreCase(nameB) : nameB.compareToIgnoreCase(nameA);
				});
				
				// Final UI Update
				SwingUtilities.invokeLater(() -> {
					allAccountData = collectedData;
					currentAccountPage = 1;
					refreshAccountTableDisplay();
				});
				
			} catch (Exception e) {
				e.printStackTrace();
				SwingUtilities.invokeLater(() -> {
					com.barangay.utils.SweetAlert.showError((Frame) SwingUtilities.getWindowAncestor(this), 
						"Database Error", "Error loading profiles: " + e.getMessage());
				});
			}
		}).start();
	}

	private void refreshAccountTableDisplay() {
		if (accountVerificationModel == null) return;
		accountVerificationModel.setRowCount(0);

		int start = (currentAccountPage - 1) * rowsPerPage;
		int end = Math.min(start + rowsPerPage, allAccountData.size());

		for (int i = start; i < end; i++) {
			accountVerificationModel.addRow(allAccountData.get(i));
		}
		
		updateAccountPaginationControls();
	}

	private void updateAccountPaginationControls() {
		if (accountPaginationPanel == null) return;
		accountPaginationPanel.removeAll();

		int totalPages = (int) Math.ceil((double) allAccountData.size() / rowsPerPage);
		if (totalPages <= 0) totalPages = 1;

		// Prev Button
		JLabel prev = new JLabel("<");
		prev.setFont(new Font("Arial", Font.BOLD, 16));
		prev.setForeground(CUSTOM_TEAL);
		prev.setCursor(new Cursor(Cursor.HAND_CURSOR));
		prev.addMouseListener(new java.awt.event.MouseAdapter() {
			@Override public void mouseClicked(java.awt.event.MouseEvent e) {
				if (currentAccountPage > 1) {
					currentAccountPage--;
					refreshAccountTableDisplay();
				}
			}
		});
		accountPaginationPanel.add(prev);
		accountPaginationPanel.add(Box.createHorizontalStrut(10));

		// Page Numbers
		for (int i = 1; i <= totalPages; i++) {
			final int pgNum = i;
			JLabel pg = new JLabel(String.valueOf(i));
			pg.setFont(new Font("Arial", Font.BOLD, 13));
			pg.setPreferredSize(new Dimension(30, 30));
			pg.setHorizontalAlignment(SwingConstants.CENTER);
			pg.setCursor(new Cursor(Cursor.HAND_CURSOR));

			if (i == currentAccountPage) {
				pg.setOpaque(true);
				pg.setBackground(CUSTOM_TEAL);
				pg.setForeground(Color.WHITE);
			} else {
				pg.setForeground(CUSTOM_TEAL);
			}

			pg.addMouseListener(new java.awt.event.MouseAdapter() {
				@Override public void mouseClicked(java.awt.event.MouseEvent e) {
					currentAccountPage = pgNum;
					refreshAccountTableDisplay();
				}
			});
			accountPaginationPanel.add(pg);
			accountPaginationPanel.add(Box.createHorizontalStrut(5));
		}

		// Next Button
		accountPaginationPanel.add(Box.createHorizontalStrut(5));
		JLabel next = new JLabel(">");
		next.setFont(new Font("Arial", Font.BOLD, 16));
		next.setForeground(CUSTOM_TEAL);
		next.setCursor(new Cursor(Cursor.HAND_CURSOR));
		next.addMouseListener(new java.awt.event.MouseAdapter() {
			@Override public void mouseClicked(java.awt.event.MouseEvent e) {
				if (currentAccountPage < (int) Math.ceil((double) allAccountData.size() / rowsPerPage)) {
					currentAccountPage++;
					refreshAccountTableDisplay();
				}
			}
		});
		accountPaginationPanel.add(next);

		accountPaginationPanel.revalidate();
		accountPaginationPanel.repaint();
	}

	private void loadApplicationsByStatus(String status) {
		loadApplicationsByStatusWithSearch(status, null);
	}

	private void loadApplicationsByStatusWithSearch(String status, String searchQuery) {
		new Thread(() -> {
			try {
				String filter = null;
				switch (status) {
					case "Pending": filter = "status=eq.Pending"; break;
					case "Approved": filter = "status=eq.Approved"; break;
					case "Declined": filter = "status=eq.Declined"; break;
					case "All": filter = null; break;
				}

				// Fetch applications from database
				JsonArray applications = supabaseClient.select(
					"relief_applications",
					"*,profiles!user_id(full_name,email,contact_number,house_number,street,barangay,city,id_image_url)",
					filter
				);

				// Process data in background
				List<Object[]> collectedData = new ArrayList<>();
				java.time.LocalDate now = java.time.LocalDate.now();
				
				for (JsonElement element : applications) {
					JsonObject app = element.getAsJsonObject();
					String appId = app.has("app_id") ? app.get("app_id").getAsString() : "N/A";
					String appliedAt = app.has("applied_at") ? app.get("applied_at").getAsString() : "N/A";
					String appStatus = app.has("status") ? app.get("status").getAsString() : "Pending";
					String driveId = app.has("drive_id") && !app.get("drive_id").isJsonNull() ? app.get("drive_id").getAsString() : "N/A";
					String userId = app.has("user_id") ? app.get("user_id").getAsString() : "N/A";

					String fullName = "N/A", email = "N/A", contact = "N/A", fullAddress = "N/A", idImageUrl = "";
					if (app.has("profiles") && !app.get("profiles").isJsonNull()) {
						JsonObject profile = app.get("profiles").getAsJsonObject();
						fullName = profile.has("full_name") ? profile.get("full_name").getAsString() : "N/A";
						email = profile.has("email") ? profile.get("email").getAsString() : "N/A";
						contact = profile.has("contact_number") ? profile.get("contact_number").getAsString() : "N/A";
						idImageUrl = profile.has("id_image_url") ? profile.get("id_image_url").getAsString() : "";
						
						String houseNum = profile.has("house_number") ? profile.get("house_number").getAsString() : "";
						String street = profile.has("street") ? profile.get("street").getAsString() : "";
						String barangay = profile.has("barangay") ? profile.get("barangay").getAsString() : "";
						String city = profile.has("city") ? profile.get("city").getAsString() : "";
						fullAddress = (houseNum + " " + street + " " + barangay + " " + city).trim();
					}

					String proofImageUrl = app.has("image_url") && !app.get("image_url").isJsonNull() ? app.get("image_url").getAsString() : "";

					// Time Filtering
					if (!"All Time".equals(timeFilter) && appliedAt.length() >= 10) {
						java.time.LocalDate createdDate = java.time.LocalDate.parse(appliedAt.substring(0, 10));
						boolean include = false;
						switch (timeFilter) {
							case "Today": include = createdDate.isEqual(now); break;
							case "7 days": include = createdDate.isAfter(now.minusDays(7)); break;
							case "1 month": include = createdDate.isAfter(now.minusMonths(1)); break;
							case "3 months": include = createdDate.isAfter(now.minusMonths(3)); break;
						}
						if (!include) continue;
					}

					// Client-side Search Filtering
					String currentSearch = (applicationSearchField != null) ? applicationSearchField.getText().trim() : "";
					if (currentSearch.equals(APP_SEARCH_PLACEHOLDER)) currentSearch = "";
					if (!currentSearch.isEmpty()) {
						String q = currentSearch.toLowerCase();
						if (!fullName.toLowerCase().contains(q) && !appId.toLowerCase().contains(q) && !("APP-" + appId).toLowerCase().contains(q)) {
							continue;
						}
					}

					String formattedDate = appliedAt.length() >= 10 ? appliedAt.substring(0, 10) : appliedAt;
					collectedData.add(new Object[]{ fullName, "APP-" + appId, "Relief Drive #" + driveId, formattedDate, appStatus, "", appId, userId, email, contact, fullAddress, idImageUrl, driveId, proofImageUrl });
				}

				// Sorting
				collectedData.sort((a, b) -> {
					String nameA = (String) a[0];
					String nameB = (String) b[0];
					return "A-Z".equals(sortOrder) ? nameA.compareToIgnoreCase(nameB) : nameB.compareToIgnoreCase(nameA);
				});

				// Batch UI Update
				SwingUtilities.invokeLater(() -> {
					allApplicationData = collectedData;
					currentApplicationPage = 1;
					refreshApplicationTableDisplay();
				});
			} catch (Exception e) {
				e.printStackTrace();
				SwingUtilities.invokeLater(() -> {
					com.barangay.utils.SweetAlert.showError((Frame) SwingUtilities.getWindowAncestor(this), "Database Error", "Failed to load applications: " + e.getMessage());
				});
			}
		}).start();
	}

	private void refreshApplicationTableDisplay() {
		if (applicationApprovalModel == null) return;
		applicationApprovalModel.setRowCount(0);

		int start = (currentApplicationPage - 1) * rowsPerPage;
		int end = Math.min(start + rowsPerPage, allApplicationData.size());

		for (int i = start; i < end; i++) {
			applicationApprovalModel.addRow(allApplicationData.get(i));
		}
		
		updateApplicationPaginationControls();
	}

	private void updateApplicationPaginationControls() {
		if (applicationPaginationPanel == null) return;
		applicationPaginationPanel.removeAll();

		int totalPages = (int) Math.ceil((double) allApplicationData.size() / rowsPerPage);
		if (totalPages <= 0) totalPages = 1;

		// Prev Button
		JLabel prev = new JLabel("<");
		prev.setFont(new Font("Arial", Font.BOLD, 16));
		prev.setForeground(CUSTOM_TEAL);
		prev.setCursor(new Cursor(Cursor.HAND_CURSOR));
		prev.addMouseListener(new java.awt.event.MouseAdapter() {
			@Override public void mouseClicked(java.awt.event.MouseEvent e) {
				if (currentApplicationPage > 1) {
					currentApplicationPage--;
					refreshApplicationTableDisplay();
				}
			}
		});
		applicationPaginationPanel.add(prev);
		applicationPaginationPanel.add(Box.createHorizontalStrut(10));

		// Page Numbers
		for (int i = 1; i <= totalPages; i++) {
			final int pgNum = i;
			JLabel pg = new JLabel(String.valueOf(i));
			pg.setFont(new Font("Arial", Font.BOLD, 13));
			pg.setPreferredSize(new Dimension(30, 30));
			pg.setHorizontalAlignment(SwingConstants.CENTER);
			pg.setCursor(new Cursor(Cursor.HAND_CURSOR));

			if (i == currentApplicationPage) {
				pg.setOpaque(true);
				pg.setBackground(CUSTOM_TEAL);
				pg.setForeground(Color.WHITE);
			} else {
				pg.setForeground(CUSTOM_TEAL);
			}

			pg.addMouseListener(new java.awt.event.MouseAdapter() {
				@Override public void mouseClicked(java.awt.event.MouseEvent e) {
					currentApplicationPage = pgNum;
					refreshApplicationTableDisplay();
				}
			});
			applicationPaginationPanel.add(pg);
			applicationPaginationPanel.add(Box.createHorizontalStrut(5));
		}

		// Next Button
		applicationPaginationPanel.add(Box.createHorizontalStrut(5));
		JLabel next = new JLabel(">");
		next.setFont(new Font("Arial", Font.BOLD, 16));
		next.setForeground(CUSTOM_TEAL);
		next.setCursor(new Cursor(Cursor.HAND_CURSOR));
		next.addMouseListener(new java.awt.event.MouseAdapter() {
			@Override public void mouseClicked(java.awt.event.MouseEvent e) {
				if (currentApplicationPage < (int) Math.ceil((double) allApplicationData.size() / rowsPerPage)) {
					currentApplicationPage++;
					refreshApplicationTableDisplay();
				}
			}
		});
		applicationPaginationPanel.add(next);

		applicationPaginationPanel.revalidate();
		applicationPaginationPanel.repaint();
	}

	// ======================================================
	// MODAL DIALOGS
	// ======================================================
	
	private void showResidentDetailsModal(String name, String date, String contact, String address, String idImageUrl) {
		showResidentDetailsModal(name, date, contact, address, idImageUrl, null, false);
	}

	private void showResidentDetailsModal(String name, String date, String contact, String address, String idImageUrl, String proofImageUrl, boolean isApplication) {
		Frame parentFrame = (Frame) SwingUtilities.getWindowAncestor(this);
		JDialog dialog = new JDialog(parentFrame, "", true);
		dialog.setLayout(new BorderLayout());
		
		boolean hasProofImage = proofImageUrl != null && !proofImageUrl.trim().isEmpty();
		// Always show 3 columns for applications to make space for proof requirement
		boolean showThirdCol = isApplication || hasProofImage;
		
		dialog.setUndecorated(true); // ⭐ Removes default title bar and 'X'
		
		dialog.setSize(showThirdCol ? 1200 : 850, 650);
		dialog.setLocationRelativeTo(parentFrame);
		dialog.getContentPane().setBackground(Color.WHITE);
		((JComponent) dialog.getContentPane()).setBorder(BorderFactory.createLineBorder(new Color(200, 200, 200), 1)); // Add subtle border to replace missing window frame

		// Top Bar (Date and Close)
		JPanel topBar = new JPanel(new BorderLayout());
		topBar.setBackground(Color.WHITE);
		topBar.setBorder(new EmptyBorder(15, 25, 10, 25));
		
		JLabel dateLabel = new JLabel(date);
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
				dialog.dispose();
			}
		});
		topBar.add(closeBtn, BorderLayout.EAST);
		
		dialog.add(topBar, BorderLayout.NORTH);

		// Content Panel
		int colsCount = showThirdCol ? 3 : 2;
		JPanel contentPanel = new JPanel(new GridLayout(1, colsCount, 30, 0));
		contentPanel.setBackground(Color.WHITE);
		contentPanel.setBorder(new EmptyBorder(10, 40, 40, 40));

		// LEFT COLUMN: Personal Information
		JPanel leftCol = new JPanel();
		leftCol.setLayout(new BoxLayout(leftCol, BoxLayout.Y_AXIS));
		leftCol.setBackground(Color.WHITE);

		// Personal info header with icon
		JPanel headerPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
		headerPanel.setBackground(Color.WHITE);
		headerPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
		
		JLabel checkIconLabel = new JLabel("✔"); 
		checkIconLabel.setFont(new Font("Arial", Font.BOLD, 20));
		checkIconLabel.setForeground(CUSTOM_ORANGE);
		
		JLabel personalInfoLabel = new JLabel("Personal Information");
		personalInfoLabel.setFont(new Font("Arial", Font.BOLD, 22));
		personalInfoLabel.setForeground(Color.BLACK);
		
		headerPanel.add(checkIconLabel);
		headerPanel.add(personalInfoLabel);
		headerPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, headerPanel.getPreferredSize().height));
		leftCol.add(headerPanel);
		
		leftCol.add(Box.createVerticalStrut(30));

		// Labels and Values
		addInfoField(leftCol, "Full name", name);
		leftCol.add(Box.createVerticalStrut(25));
		addInfoField(leftCol, "House Address", address);
		leftCol.add(Box.createVerticalStrut(25));
		addInfoField(leftCol, "Contact", contact);
		
		leftCol.add(Box.createVerticalGlue()); // Push everything to the top
		
		contentPanel.add(leftCol);

		// RIGHT COLUMN: Valid ID
		JPanel rightCol = new JPanel(new BorderLayout(0, 15));
		rightCol.setBackground(Color.WHITE);

		JLabel validIdLabel = new JLabel("Valid ID");
		validIdLabel.setFont(new Font("Arial", Font.BOLD, 22));
		validIdLabel.setForeground(Color.BLACK);
		rightCol.add(validIdLabel, BorderLayout.NORTH);

		// Image container
		JLabel imageLabel = new JLabel();
		imageLabel.setHorizontalAlignment(JLabel.CENTER);
		imageLabel.setBorder(BorderFactory.createLineBorder(new Color(230, 230, 230), 1));
		
		if (idImageUrl != null && !idImageUrl.trim().isEmpty()) {
			new Thread(() -> {
				try {
					URL url = URI.create(idImageUrl).toURL();
					ImageIcon originalIcon = new ImageIcon(url);
					Image img = originalIcon.getImage();
					
					int targetWidth = 350;
					int targetHeight = (int) (img.getHeight(null) * ((double) targetWidth / img.getWidth(null)));
					Image scaledImg = img.getScaledInstance(targetWidth, targetHeight, Image.SCALE_SMOOTH);
					
					SwingUtilities.invokeLater(() -> imageLabel.setIcon(new ImageIcon(scaledImg)));
				} catch (Exception ex) {
					SwingUtilities.invokeLater(() -> {
						imageLabel.setText("ID image not found");
						imageLabel.setForeground(Color.LIGHT_GRAY);
					});
				}
			}).start();
		} else {
			imageLabel.setText("No ID image provided");
			imageLabel.setForeground(Color.LIGHT_GRAY);
		}
		
		rightCol.add(imageLabel, BorderLayout.CENTER);
		contentPanel.add(rightCol);

		// THIRD COLUMN: Proof Image (Required for Apps)
		if (showThirdCol) {
			JPanel proofCol = new JPanel(new BorderLayout(0, 15));
			proofCol.setBackground(Color.WHITE);

			JLabel proofLabelTitle = new JLabel("Proof of Need");
			proofLabelTitle.setFont(new Font("Arial", Font.BOLD, 22));
			proofLabelTitle.setForeground(Color.BLACK);
			proofCol.add(proofLabelTitle, BorderLayout.NORTH);

			JLabel proofImageLabel = new JLabel();
			proofImageLabel.setHorizontalAlignment(JLabel.CENTER);
			proofImageLabel.setBorder(BorderFactory.createLineBorder(new Color(230, 230, 230), 1));
			
			if (hasProofImage) {
				new Thread(() -> {
					try {
						URL url = URI.create(proofImageUrl).toURL();
						ImageIcon originalIcon = new ImageIcon(url);
						Image img = originalIcon.getImage();
						
						int targetWidth = 350;
						int targetHeight = (int) (img.getHeight(null) * ((double) targetWidth / img.getWidth(null)));
						Image scaledImg = img.getScaledInstance(targetWidth, targetHeight, Image.SCALE_SMOOTH);
						
						SwingUtilities.invokeLater(() -> proofImageLabel.setIcon(new ImageIcon(scaledImg)));
					} catch (Exception ex) {
						SwingUtilities.invokeLater(() -> {
							proofImageLabel.setText("Proof image not found");
							proofImageLabel.setForeground(Color.LIGHT_GRAY);
						});
					}
				}).start();
			} else {
				proofImageLabel.setText("No proof image uploaded");
				proofImageLabel.setForeground(Color.LIGHT_GRAY);
				proofImageLabel.setFont(new Font("Arial", Font.ITALIC, 14));
			}
			
			proofCol.add(proofImageLabel, BorderLayout.CENTER);
			contentPanel.add(proofCol);
		}

		dialog.add(contentPanel, BorderLayout.CENTER);
		dialog.setVisible(true);
	}

	private void addInfoField(JPanel panel, String labelText, String valueText) {
		JLabel label = new JLabel(labelText);
		label.setFont(new Font("Arial", Font.BOLD, 15));
		label.setForeground(Color.BLACK);
		label.setAlignmentX(Component.LEFT_ALIGNMENT);
		panel.add(label);
		
		panel.add(Box.createVerticalStrut(5));
		
		JLabel value = new JLabel(valueText != null && !valueText.isEmpty() ? valueText : "Not provided");
		value.setFont(new Font("Arial", Font.PLAIN, 15));
		value.setForeground(Color.GRAY);
		value.setAlignmentX(Component.LEFT_ALIGNMENT);
		panel.add(value);
	}
	
	private void showApplicationDetailsModal(String name, String appId, String item, String date) {
		Window win = SwingUtilities.getWindowAncestor(this);
		com.barangay.utils.SweetAlert.showSuccess((Frame) win, "Application Details", 
			"Applicant: " + name + "\nApp ID: " + appId + "\nItem: " + item + "\nDate: " + date);
	}
	
	private int showCustomApproveDialog() {
		// Create custom dialog
		Frame parentFrame = (Frame) SwingUtilities.getWindowAncestor(this);
		JDialog dialog = new JDialog(parentFrame, "Confirm Account Approval", true);
		dialog.setLayout(new BorderLayout());
		dialog.setSize(500, 250);
		dialog.setLocationRelativeTo(parentFrame);
		
		// Main panel
		JPanel mainPanel = new JPanel(new BorderLayout(0, 20));
		mainPanel.setBackground(Color.WHITE);
		mainPanel.setBorder(new EmptyBorder(25, 30, 25, 30));
		
		// Title
		JLabel titleLabel = new JLabel("Confirm Account Approval");
		titleLabel.setFont(new Font("Arial", Font.BOLD, 18));
		titleLabel.setForeground(new Color(34, 139, 34)); // Green color
		mainPanel.add(titleLabel, BorderLayout.NORTH);
		
		// Message
		JLabel messageLabel = new JLabel("<html>Are you sure you want to approve this account?</html>");
		messageLabel.setFont(new Font("Arial", Font.PLAIN, 14));
		messageLabel.setForeground(Color.BLACK);
		mainPanel.add(messageLabel, BorderLayout.CENTER);
		
		// Buttons panel
		JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 0));
		buttonPanel.setBackground(Color.WHITE);
		
		final int[] result = {JOptionPane.NO_OPTION};
		
		// Cancel button
		JButton cancelBtn = new JButton("Cancel");
		cancelBtn.setPreferredSize(new Dimension(120, 40));
		cancelBtn.setFont(new Font("Arial", Font.BOLD, 14));
		cancelBtn.setBackground(new Color(220, 220, 220));
		cancelBtn.setForeground(Color.BLACK);
		cancelBtn.setBorderPainted(false);
		cancelBtn.setFocusPainted(false);
		cancelBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
		cancelBtn.addActionListener(e -> {
			result[0] = JOptionPane.NO_OPTION;
			dialog.dispose();
		});
		
		// Approve button (Green)
		JButton approveBtn = new JButton("Approve");
		approveBtn.setPreferredSize(new Dimension(120, 40));
		approveBtn.setFont(new Font("Arial", Font.BOLD, 14));
		approveBtn.setBackground(new Color(34, 139, 34)); // Green
		approveBtn.setForeground(Color.WHITE);
		approveBtn.setBorderPainted(false);
		approveBtn.setFocusPainted(false);
		approveBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
		approveBtn.addActionListener(e -> {
			result[0] = JOptionPane.YES_OPTION;
			dialog.dispose();
		});
		
		buttonPanel.add(cancelBtn);
		buttonPanel.add(approveBtn);
		mainPanel.add(buttonPanel, BorderLayout.SOUTH);
		
		dialog.add(mainPanel);
		dialog.setVisible(true);
		
		return result[0];
	}
	
	private String showCustomDeclineDialog() {
		// Create custom dialog
		Frame parentFrame = (Frame) SwingUtilities.getWindowAncestor(this);
		JDialog dialog = new JDialog(parentFrame, "", true);
		dialog.setLayout(new BorderLayout());
		dialog.setSize(500, 380);
		dialog.setLocationRelativeTo(parentFrame);
		
		// Main panel
		JPanel mainPanel = new JPanel(new BorderLayout(0, 15));
		mainPanel.setBackground(Color.WHITE);
		mainPanel.setBorder(new EmptyBorder(25, 30, 25, 30));
		
		// Title
		JLabel titleLabel = new JLabel("Confirm Account Rejection");
		titleLabel.setFont(new Font("Arial", Font.BOLD, 18));
		titleLabel.setForeground(new Color(196, 26, 26)); // Red color
		mainPanel.add(titleLabel, BorderLayout.NORTH);
		
		// Body Panel for message and input
		JPanel bodyPanel = new JPanel();
		bodyPanel.setLayout(new BoxLayout(bodyPanel, BoxLayout.Y_AXIS));
		bodyPanel.setBackground(Color.WHITE);
		
		JLabel messageLabel = new JLabel("<html><b>Are you sure you want to decline this resident's<br>account verification?</b></html>");
		messageLabel.setFont(new Font("Arial", Font.PLAIN, 14));
		messageLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
		
		JLabel subMessageLabel = new JLabel("Please Provide the reason of declining this Account Request.");
		subMessageLabel.setFont(new Font("Arial", Font.PLAIN, 12));
		subMessageLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
		subMessageLabel.setBorder(new EmptyBorder(15, 0, 5, 0));
		
		JTextField reasonField = new JTextField();
		reasonField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 45));
		reasonField.setFont(new Font("Arial", Font.PLAIN, 14));
		
		bodyPanel.add(messageLabel);
		bodyPanel.add(subMessageLabel);
		bodyPanel.add(reasonField);
		
		mainPanel.add(bodyPanel, BorderLayout.CENTER);
		
		// Buttons panel
		JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 0));
		buttonPanel.setBackground(Color.WHITE);
		
		final String[] result = {null};
		
		// Cancel button
		JButton cancelBtn = new JButton("Cancel");
		cancelBtn.setPreferredSize(new Dimension(150, 45));
		cancelBtn.setFont(new Font("Arial", Font.BOLD, 14));
		cancelBtn.setBackground(new Color(220, 220, 220));
		cancelBtn.setForeground(Color.BLACK);
		cancelBtn.setBorderPainted(false);
		cancelBtn.setFocusPainted(false);
		cancelBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
		cancelBtn.addActionListener(e -> dialog.dispose());
		
		// Decline button (Red)
		JButton declineBtn = new JButton("Decline");
		declineBtn.setPreferredSize(new Dimension(150, 45));
		declineBtn.setFont(new Font("Arial", Font.BOLD, 14));
		declineBtn.setBackground(new Color(196, 26, 26)); // Red
		declineBtn.setForeground(Color.WHITE);
		declineBtn.setBorderPainted(false);
		declineBtn.setFocusPainted(false);
		declineBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
		declineBtn.addActionListener(e -> {
			result[0] = reasonField.getText();
			dialog.dispose();
		});
		
		buttonPanel.add(cancelBtn);
		buttonPanel.add(declineBtn);
		mainPanel.add(buttonPanel, BorderLayout.SOUTH);
		
		dialog.add(mainPanel);
		dialog.setVisible(true);
		
		return result[0];
	}
	
	private void showApprovedSuccessDialog() {
		// Create custom dialog
		Frame parentFrame = (Frame) SwingUtilities.getWindowAncestor(this);
		JDialog dialog = new JDialog(parentFrame, "", true);
		dialog.setLayout(new BorderLayout());
		dialog.setSize(500, 220);
		dialog.setLocationRelativeTo(parentFrame);
		
		// Main panel
		JPanel mainPanel = new JPanel(new BorderLayout(0, 15));
		mainPanel.setBackground(Color.WHITE);
		mainPanel.setBorder(new EmptyBorder(25, 30, 25, 30));
		
		// Title
		JLabel titleLabel = new JLabel("Approved!");
		titleLabel.setFont(new Font("Arial", Font.BOLD, 18));
		titleLabel.setForeground(new Color(34, 139, 34)); // Green color
		mainPanel.add(titleLabel, BorderLayout.NORTH);
		
		// Message
		JLabel messageLabel = new JLabel("<html>You successfully approve this account. This account has been successfully approved.</html>");
		messageLabel.setFont(new Font("Arial", Font.PLAIN, 14));
		messageLabel.setForeground(Color.BLACK);
		mainPanel.add(messageLabel, BorderLayout.CENTER);
		
		dialog.add(mainPanel);
		dialog.setVisible(true);
	}
	
	private void showDeclinedSuccessDialog() {
		// Create custom dialog
		Frame parentFrame = (Frame) SwingUtilities.getWindowAncestor(this);
		JDialog dialog = new JDialog(parentFrame, "", true);
		dialog.setLayout(new BorderLayout());
		dialog.setSize(500, 220);
		dialog.setLocationRelativeTo(parentFrame);
		
		// Main panel
		JPanel mainPanel = new JPanel(new BorderLayout(0, 15));
		mainPanel.setBackground(Color.WHITE);
		mainPanel.setBorder(new EmptyBorder(25, 30, 25, 30));
		
		// Title
		JLabel titleLabel = new JLabel("Declined!");
		titleLabel.setFont(new Font("Arial", Font.BOLD, 18));
		titleLabel.setForeground(new Color(196, 26, 26)); // Red color
		mainPanel.add(titleLabel, BorderLayout.NORTH);
		
		// Message
		JLabel messageLabel = new JLabel("<html><b>You declined this application. This application has been rejected.</b></html>");
		messageLabel.setFont(new Font("Arial", Font.PLAIN, 14));
		messageLabel.setForeground(Color.BLACK);
		mainPanel.add(messageLabel, BorderLayout.CENTER);
		
		dialog.add(mainPanel);
		dialog.setVisible(true);
	}

	// ======================================================
	// STATUS CELL RENDERER
	// ======================================================
	private class StatusCellRenderer extends DefaultTableCellRenderer {
		private static final long serialVersionUID = 1L;
		private final Color PENDING_COLOR = Color.decode("#EEB20B"); // Orange/Yellow
		private final Color APPROVED_COLOR = Color.decode("#28A745"); // Green
		private final Color REJECTED_COLOR = Color.decode("#C41A1A"); // Red

		@Override
		public Component getTableCellRendererComponent(JTable table, Object value,
				boolean isSelected, boolean hasFocus, int row, int column) {
			Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
			
			if (c instanceof JLabel) {
				JLabel label = (JLabel) c;
				label.setHorizontalAlignment(SwingConstants.CENTER);
				
				String status = value != null ? value.toString() : "";
				label.setFont(label.getFont().deriveFont(Font.BOLD));
				
				if ("Pending".equalsIgnoreCase(status)) {
					label.setForeground(PENDING_COLOR);
				} else if ("Approved".equalsIgnoreCase(status) || "Active".equalsIgnoreCase(status)) {
					label.setForeground(APPROVED_COLOR);
				} else if ("Rejected".equalsIgnoreCase(status) || "Declined".equalsIgnoreCase(status)) {
					label.setForeground(REJECTED_COLOR);
				} else {
					label.setForeground(Color.BLACK);
				}
			}
			
			// Maintain selection colors
			if (isSelected) {
				c.setBackground(table.getSelectionBackground());
			} else {
				c.setBackground(table.getBackground());
			}
			
			return c;
		}
	}
}

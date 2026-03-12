package com.barangay.pages;

import com.barangay.services.ResidentService;
import com.barangay.utils.GradientPanel;
import com.barangay.utils.SupabaseClient;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;

public class ResidentsPage extends GradientPanel {
    private static final long serialVersionUID = 1L;
    private static final Color CUSTOM_TEAL = Color.decode("#27869B");

    private final ResidentService residentService;
    private DefaultTableModel tableModel;
    private JTable table;
    private JTextField searchField;
    private java.util.Map<String, JLabel> statLabels = new java.util.HashMap<>();
    private java.util.Map<String, JsonObject> headProfiles = new java.util.HashMap<>();
    
    // Pagination fields
    private int currentResidentPage = 1;
    private final int rowsPerResidentPage = 10;
    private java.util.List<Object[]> allResidentRows = new java.util.ArrayList<>();
    private JPanel paginationPanel;

    public ResidentsPage() {
        this.residentService = ResidentService.getInstance();
        setLayout(new BorderLayout());

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.setBorder(new EmptyBorder(20, 40, 20, 40));

        // Header Section
        JPanel headerSection = new JPanel(new BorderLayout());
        headerSection.setOpaque(false);
        headerSection.setBorder(new EmptyBorder(0, 0, 20, 0));
        JLabel pageTitle = new JLabel("RESIDENTS MANAGEMENT");
        pageTitle.setFont(new Font("Arial", Font.BOLD, 24));
        headerSection.add(pageTitle, BorderLayout.WEST);
        wrapper.add(headerSection, BorderLayout.NORTH);

        // Stats Panel
        JPanel statsPanel = new JPanel(new GridLayout(1, 4, 20, 0));
        statsPanel.setOpaque(false);
        statsPanel.setBorder(new EmptyBorder(0, 0, 30, 0));
        statsPanel.add(createStatCard("Total Residents", "0", new Color(230, 245, 255)));
        statsPanel.add(createStatCard("Total Households", "0", new Color(255, 250, 230)));
        statsPanel.add(createStatCard("Heads of Household", "0", new Color(230, 255, 230)));
        statsPanel.add(createStatCard("Missing Information", "0", new Color(255, 235, 235)));

        // Control Panel (Styled Search Bar)
        JPanel controlPanelWrapper = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        controlPanelWrapper.setOpaque(false);
        controlPanelWrapper.setBorder(new EmptyBorder(0, 0, 20, 0));

        RoundedPanel searchContainer = new RoundedPanel(20, Color.WHITE, new Color(180, 210, 215));
        searchContainer.setLayout(new BorderLayout());
        searchContainer.setPreferredSize(new Dimension(400, 40));

        JLabel searchIcon = new JLabel(" 🔍 ");
        searchIcon.setForeground(Color.GRAY);
        searchIcon.setBorder(new EmptyBorder(0, 10, 0, 5));

        searchField = new JTextField();
        searchField.setFont(new Font("Arial", Font.PLAIN, 14));
        searchField.setOpaque(false);
        searchField.setBorder(new EmptyBorder(0, 10, 0, 10));

        String placeholder = "Search by name...";
        searchField.setForeground(Color.GRAY);
        searchField.setText(placeholder);

        searchField.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                if (searchField.getText().equals(placeholder)) {
                    searchField.setText("");
                    searchField.setForeground(Color.BLACK);
                }
            }
            @Override
            public void focusLost(FocusEvent e) {
                if (searchField.getText().isEmpty()) {
                    searchField.setForeground(Color.GRAY);
                    searchField.setText(placeholder);
                }
            }
        });

        searchField.addActionListener(e -> filterResults());

        searchContainer.add(searchIcon, BorderLayout.WEST);
        searchContainer.add(searchField, BorderLayout.CENTER);

        controlPanelWrapper.add(searchContainer);

        // Table Section
        JPanel tableContainer = new JPanel(new BorderLayout());
        tableContainer.setOpaque(false);
        tableContainer.setBackground(Color.WHITE);

        String[] columns = {"HeadID", "Full Name", "Status", "Age", "Gender", "Actions"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };

        table = new JTable(tableModel);
        table.setRowHeight(50);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        // Hide HeadID
        table.getColumnModel().getColumn(0).setMinWidth(0);
        table.getColumnModel().getColumn(0).setMaxWidth(0);
        table.getColumnModel().getColumn(0).setPreferredWidth(0);

        JTableHeader header = table.getTableHeader();
        header.setBackground(CUSTOM_TEAL);
        header.setForeground(Color.WHITE);
        header.setFont(new Font("Segoe UI", Font.BOLD, 14));
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 50));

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

        for (int i = 0; i < table.getColumnCount() - 1; i++) { // Skip Actions column
            table.getColumnModel().getColumn(i).setCellRenderer(boldCenterRenderer);
        }

        // Actions column renderer (Model Index 5)
        table.getColumnModel().getColumn(5).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                JPanel p = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
                p.setBackground(isSelected ? table.getSelectionBackground() : Color.WHITE);
                JLabel label = new JLabel("Manage Members >");
                label.setFont(new Font("Segoe UI", Font.BOLD, 12));
                label.setForeground(CUSTOM_TEAL);
                p.add(label);
                return p;
            }
        });

        // SUPER ROBUST CLICK HANDLER
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                int r = table.rowAtPoint(e.getPoint());
                int c = table.columnAtPoint(e.getPoint());
                if (r >= 0 && c >= 0) {
                    // Check column name instead of position
                    String activeColName = table.getColumnName(c);
                    if ("Actions".equalsIgnoreCase(activeColName)) {
                        // Ensure we use the correct row even if sorted
                        int modelRow = table.convertRowIndexToModel(r);
                        showFamilyDetails(modelRow);
                    }
                }
            }
        });

        // HOVER FEEDBACK
        table.addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int c = table.columnAtPoint(e.getPoint());
                if (c >= 0 && "Actions".equalsIgnoreCase(table.getColumnName(c))) {
                    table.setCursor(new Cursor(Cursor.HAND_CURSOR));
                } else {
                    table.setCursor(new Cursor(Cursor.DEFAULT_CURSOR));
                }
            }
        });

        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBorder(BorderFactory.createLineBorder(new Color(230, 230, 230)));
        tableScroll.getViewport().setBackground(Color.WHITE);
        tableContainer.add(tableScroll, BorderLayout.CENTER);
        
        // ⭐ Pagination Panel
        paginationPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 5));
        paginationPanel.setOpaque(false);
        tableContainer.add(paginationPanel, BorderLayout.SOUTH);
        
        JPanel contentColumn = new JPanel();
        contentColumn.setLayout(new BoxLayout(contentColumn, BoxLayout.Y_AXIS));
        contentColumn.setOpaque(false);
        contentColumn.add(statsPanel);
        contentColumn.add(Box.createVerticalStrut(20));
        contentColumn.add(controlPanelWrapper);
        contentColumn.add(Box.createVerticalStrut(20));
        contentColumn.add(tableContainer);
        
        wrapper.add(contentColumn, BorderLayout.CENTER);
        JScrollPane scrollPane = new JScrollPane(wrapper);
        scrollPane.setBorder(null);
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);

        add(scrollPane, BorderLayout.CENTER);

        loadResidentsData();
        
        // ⭐ Real-time refresh every 20 seconds
        new Timer(20000, e -> {
            if (isShowing()) {
                String currentSearch = searchField.getText().trim();
                if (currentSearch.equals("Search by name...")) currentSearch = "";
                loadResidentsData(currentSearch);
            }
        }).start();
    }

    private void loadResidentsData() {
        loadResidentsData(null);
    }

    private void loadResidentsData(String searchQuery) {
        new Thread(() -> {
            try {
                // 1. Fetch data in bulk in the background thread
                JsonArray approvedProfiles = residentService.getAllHeads();
                java.util.Map<String, JsonObject> localHeadProfiles = new java.util.HashMap<>();
                java.util.Set<String> approvedIds = new java.util.HashSet<>();
                
                for (JsonElement e : approvedProfiles) {
                    JsonObject profile = e.getAsJsonObject();
                    String pid = profile.get("id").getAsString();
                    approvedIds.add(pid);
                    localHeadProfiles.put(pid, profile);
                }

                JsonArray allMembers = residentService.getAllMembers();
                
                // 2. Prepare the data for the table in the background
                java.util.List<Object[]> rowData = new java.util.ArrayList<>();
                java.util.Set<String> households = new java.util.HashSet<>();
                int headCount = 0;
                int totalResidentCount = 0;

                for (JsonElement e : allMembers) {
                    JsonObject member = e.getAsJsonObject();
                    totalResidentCount++;
                    String relation = member.has("relation") && !member.get("relation").isJsonNull() ? member.get("relation").getAsString() : "";
                    String hId = member.has("head_id") && !member.get("head_id").isJsonNull() ? member.get("head_id").getAsString() : "N/A";
                    if (!hId.equals("N/A")) households.add(hId);

                    if (relation.equalsIgnoreCase("Head")) {
                        String name = member.has("full_name") && !member.get("full_name").isJsonNull() ? member.get("full_name").getAsString() : "N/A";
                        if (searchQuery != null && !searchQuery.trim().isEmpty() && !name.toLowerCase().contains(searchQuery.toLowerCase())) {
                            continue;
                        }
                        headCount++;
                        String headIdLink = member.has("head_id") && !member.get("head_id").isJsonNull() ? member.get("head_id").getAsString() : "";
                        boolean hasAccount = approvedIds.contains(headIdLink);
                        
                        rowData.add(new Object[]{
                            headIdLink, name,
                            hasAccount ? "Account Holder (Head)" : "Manual Entry (Head)",
                            member.has("age") && !member.get("age").isJsonNull() ? member.get("age").getAsString() : "",
                            member.has("gender") && !member.get("gender").isJsonNull() ? member.get("gender").getAsString() : "",
                            "Actions"
                        });
                    }
                }

                // 3. Batch UI update: Perform all UI changes in ONE shot on the EDT
                final int finalHeadCount = headCount;
                final int finalTotalResidents = totalResidentCount;
                final int finalHouseholds = households.size();
                
                SwingUtilities.invokeLater(() -> {
                    headProfiles.clear();
                    headProfiles.putAll(localHeadProfiles);
                    
                    allResidentRows.clear();
                    allResidentRows.addAll(rowData);
                    
                    // Reset to page 1 if search query provided, otherwise maintain page
                    if (searchQuery != null) currentResidentPage = 1;
                    
                    refreshTableDisplay();
                    
                    updateStatLabel("Total Residents", String.valueOf(finalTotalResidents));
                    updateStatLabel("Total Households", String.valueOf(finalHouseholds));
                    updateStatLabel("Heads of Household", String.valueOf(finalHeadCount));
                });
            } catch (IOException e) { 
                e.printStackTrace(); 
            }
        }).start();
    }

    private void refreshTableDisplay() {
        if (tableModel == null) return;
        tableModel.setRowCount(0);

        int totalItems = allResidentRows.size();
        int totalPages = (int) Math.ceil((double) totalItems / rowsPerResidentPage);
        if (totalPages <= 0) totalPages = 1;
        
        if (currentResidentPage > totalPages) currentResidentPage = totalPages;
        if (currentResidentPage < 1) currentResidentPage = 1;

        int start = (currentResidentPage - 1) * rowsPerResidentPage;
        int end = Math.min(start + rowsPerResidentPage, totalItems);

        for (int i = start; i < end; i++) {
            tableModel.addRow(allResidentRows.get(i));
        }
        
        updatePaginationUI();
    }

    private void updatePaginationUI() {
        if (paginationPanel == null) return;
        paginationPanel.removeAll();

        int totalItems = allResidentRows.size();
        final int totalPages = (int) Math.ceil((double) totalItems / rowsPerResidentPage) <= 0 ? 1 : (int) Math.ceil((double) totalItems / rowsPerResidentPage);

        // Previous Button
        JLabel prev = new JLabel(" < ");
        prev.setFont(new Font("Arial", Font.BOLD, 18));
        prev.setForeground(CUSTOM_TEAL);
        prev.setCursor(new Cursor(Cursor.HAND_CURSOR));
        prev.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (currentResidentPage > 1) {
                    currentResidentPage--;
                    refreshTableDisplay();
                }
            }
        });
        paginationPanel.add(prev);
        paginationPanel.add(Box.createHorizontalStrut(10));

        // Page Numbers
        int startPage = Math.max(1, currentResidentPage - 2);
        int endPage = Math.min(totalPages, startPage + 4);
        if (endPage - startPage < 4) startPage = Math.max(1, endPage - 4);

        for (int i = startPage; i <= endPage; i++) {
            final int pg = i;
            JLabel pageLbl = new JLabel(String.valueOf(i));
            pageLbl.setFont(new Font("Arial", Font.BOLD, 14));
            pageLbl.setPreferredSize(new Dimension(30, 30));
            pageLbl.setHorizontalAlignment(SwingConstants.CENTER);
            pageLbl.setCursor(new Cursor(Cursor.HAND_CURSOR));

            if (i == currentResidentPage) {
                pageLbl.setOpaque(true);
                pageLbl.setBackground(CUSTOM_TEAL);
                pageLbl.setForeground(Color.WHITE);
            } else {
                pageLbl.setForeground(CUSTOM_TEAL);
            }

            pageLbl.addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) {
                    currentResidentPage = pg;
                    refreshTableDisplay();
                }
            });
            paginationPanel.add(pageLbl);
            paginationPanel.add(Box.createHorizontalStrut(5));
        }

        paginationPanel.add(Box.createHorizontalStrut(5));
        JLabel next = new JLabel(" > ");
        next.setFont(new Font("Arial", Font.BOLD, 18));
        next.setForeground(CUSTOM_TEAL);
        next.setCursor(new Cursor(Cursor.HAND_CURSOR));
        final int finalTotalPages = totalPages;
        next.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (currentResidentPage < finalTotalPages) {
                    currentResidentPage++;
                    refreshTableDisplay();
                }
            }
        });
        paginationPanel.add(next);

        paginationPanel.revalidate();
        paginationPanel.repaint();
    }


    private void showFamilyDetails(int row) {
        String headId = tableModel.getValueAt(row, 0).toString();
        String headName = tableModel.getValueAt(row, 1).toString();

        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Family Members: " + headName, true);
        dialog.setSize(900, 600);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout());

        JPanel container = new JPanel(new BorderLayout(0, 20));
        container.setBorder(new EmptyBorder(25, 25, 25, 25));
        container.setBackground(Color.WHITE);

        String[] columns = {"ID", "Full Name", "Role", "Age", "Gender", "Actions"};
        DefaultTableModel memberModel = new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JLabel title = new JLabel("Managing family for " + headName);
        title.setFont(new Font("Arial", Font.BOLD, 18));
        header.add(title, BorderLayout.WEST);

        JButton addMemberBtn = new JButton("+ Add Family Member");
        addMemberBtn.setBackground(CUSTOM_TEAL);
        addMemberBtn.setForeground(Color.WHITE);
        addMemberBtn.setFont(new Font("Arial", Font.BOLD, 14));
        addMemberBtn.setPreferredSize(new Dimension(200, 45));
        addMemberBtn.setFocusPainted(false);
        addMemberBtn.setBorderPainted(false);
        addMemberBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        addMemberBtn.addActionListener(e -> showMemberEditor(dialog, null, headId, memberModel));
        header.add(addMemberBtn, BorderLayout.EAST);
        container.add(header, BorderLayout.NORTH);

        JTable memberTable = new JTable(memberModel);
        memberTable.setRowHeight(40);
        memberTable.getColumnModel().getColumn(0).setMinWidth(0);
        memberTable.getColumnModel().getColumn(0).setMaxWidth(0);

        // Bold renderers
        DefaultTableCellRenderer boldCenter = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int r, int c) {
                Component comp = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, r, c);
                comp.setFont(comp.getFont().deriveFont(Font.BOLD));
                setHorizontalAlignment(JLabel.CENTER);
                return comp;
            }
        };

        for (int i = 0; i < memberTable.getColumnCount() - 1; i++) { // Skip Actions column
            memberTable.getColumnModel().getColumn(i).setCellRenderer(boldCenter);
        }

        memberTable.getColumnModel().getColumn(5).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int r, int c) {
                JPanel p = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 8));
                p.setBackground(isSelected ? table.getSelectionBackground() : Color.WHITE);
                JLabel editLabel = new JLabel("Edit"); editLabel.setForeground(new Color(0, 123, 255));
                JLabel deleteLabel = new JLabel("Delete"); deleteLabel.setForeground(new Color(220, 53, 69));
                p.add(editLabel); p.add(deleteLabel);
                return p;
            }
        });

        memberTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                int r = memberTable.rowAtPoint(e.getPoint());
                int c = memberTable.columnAtPoint(e.getPoint());
                if (r >= 0 && c == 5) {
                    int x = e.getX() - memberTable.getCellRect(r, c, false).x;
                    int width = memberTable.getColumnModel().getColumn(c).getWidth();
                    String memberId = memberModel.getValueAt(r, 0).toString();
                    if (x < width / 2) showMemberEditor(dialog, createMemberJson(memberModel, r, memberId), headId, memberModel);
                    else confirmDeleteMember(dialog, memberId, memberModel.getValueAt(r, 1).toString(), headId, memberModel);
                }
            }
        });

        container.add(new JScrollPane(memberTable), BorderLayout.CENTER);
        dialog.add(container);
        refreshFamilyTable(memberModel, headId);
        dialog.setVisible(true);
    }

    private JsonObject createMemberJson(DefaultTableModel m, int r, String id) {
        JsonObject d = new JsonObject();
        d.addProperty("member_id", id);
        d.addProperty("full_name", m.getValueAt(r, 1).toString());
        d.addProperty("relation", m.getValueAt(r, 2).toString());
        d.addProperty("age", m.getValueAt(r, 3).toString());
        d.addProperty("gender", m.getValueAt(r, 4).toString());
        return d;
    }

    private void refreshFamilyTable(DefaultTableModel model, String headId) {
        new Thread(() -> {
            try {
                JsonArray members = residentService.getMembersByHeadId(headId);
                SwingUtilities.invokeLater(() -> {
                    model.setRowCount(0);
                    for (JsonElement e : members) {
                        JsonObject m = e.getAsJsonObject();
                        model.addRow(new Object[]{
                            m.get("member_id").getAsString(),
                            m.has("full_name") ? m.get("full_name").getAsString() : "N/A",
                            m.has("relation") ? m.get("relation").getAsString() : "Member",
                            m.has("age") ? m.get("age").getAsString() : "",
                            m.has("gender") ? m.get("gender").getAsString() : "",
                            "Actions"
                        });
                    }
                });
            } catch (IOException ex) { ex.printStackTrace(); }
        }).start();
    }

    private void showMemberEditor(JDialog parent, JsonObject existing, String headId, DefaultTableModel familyModel) {
        boolean isEdit = existing != null;
        JDialog editor = new JDialog(parent, isEdit ? "Edit Member" : "Add Member", true);
        editor.setSize(400, 450);
        editor.setLocationRelativeTo(parent);
        JPanel p = new JPanel(new GridBagLayout()); p.setBorder(new EmptyBorder(20, 20, 20, 20)); p.setBackground(Color.WHITE);
        GridBagConstraints gbc = new GridBagConstraints(); gbc.fill = GridBagConstraints.HORIZONTAL; gbc.insets = new Insets(8, 0, 8, 0); gbc.weightx = 1.0;
        
        JTextField nameF = new JTextField(); 
        JComboBox<String> roleC = new JComboBox<>(new String[]{"Head", "Spouse", "Child", "Relative", "Other"});
        JTextField ageF = new JTextField(); 
        JComboBox<String> genderC = new JComboBox<>(new String[]{"Male", "Female", "Other"});
        
        // Address fields (only for House Heads)
        JTextField houseF = new JTextField();
        JTextField streetF = new JTextField();
        JTextField brgyF = new JTextField();
        JTextField cityF = new JTextField();
        
        JPanel addressFields = new JPanel(new GridBagLayout());
        addressFields.setOpaque(false);
        GridBagConstraints agbc = new GridBagConstraints(); agbc.fill = GridBagConstraints.HORIZONTAL; agbc.weightx = 1.0;
        
        int aRow = 0;
        addEditorField(addressFields, "House #:", houseF, agbc, aRow++);
        addEditorField(addressFields, "Street:", streetF, agbc, aRow++);
        addEditorField(addressFields, "Barangay:", brgyF, agbc, aRow++);
        addEditorField(addressFields, "City:", cityF, agbc, aRow++);
        
        if (isEdit) {
            nameF.setText(existing.get("full_name").getAsString());
            String rel = existing.get("relation").getAsString();
            roleC.setSelectedItem(rel);
            ageF.setText(existing.get("age").getAsString());
            genderC.setSelectedItem(existing.get("gender").getAsString());
            
            if (rel.equalsIgnoreCase("Head") && headProfiles.containsKey(headId)) {
                JsonObject prof = headProfiles.get(headId);
                houseF.setText(prof.has("house_number") && !prof.get("house_number").isJsonNull() ? prof.get("house_number").getAsString() : "");
                streetF.setText(prof.has("street") && !prof.get("street").isJsonNull() ? prof.get("street").getAsString() : "");
                brgyF.setText(prof.has("barangay") && !prof.get("barangay").isJsonNull() ? prof.get("barangay").getAsString() : "");
                cityF.setText(prof.has("city") && !prof.get("city").isJsonNull() ? prof.get("city").getAsString() : "");
            }
        }

        Runnable toggleAddr = () -> {
            boolean isHead = "Head".equals(roleC.getSelectedItem());
            addressFields.setVisible(isHead);
            editor.setSize(400, isHead ? 650 : 450);
            editor.revalidate();
        };
        roleC.addActionListener(e -> toggleAddr.run());
        toggleAddr.run();

        int row = 0;
        addEditorField(p, "Full Name:", nameF, gbc, row++); 
        addEditorField(p, "Role:", roleC, gbc, row++);
        addEditorField(p, "Age:", ageF, gbc, row++); 
        addEditorField(p, "Gender:", genderC, gbc, row++);
        
        gbc.gridy = row++; p.add(addressFields, gbc);

        JButton save = new JButton("Save Changes"); 
        save.setBackground(CUSTOM_TEAL); 
        save.setForeground(Color.WHITE);
        save.setPreferredSize(new Dimension(0, 45));
        save.setFont(new Font("Arial", Font.BOLD, 14));
        save.setFocusPainted(false);
        save.setBorderPainted(false);
        save.setCursor(new Cursor(Cursor.HAND_CURSOR));
        
        save.addActionListener(e -> {
            try {
                JsonObject data = new JsonObject();
                String newName = nameF.getText();
                String newRole = roleC.getSelectedItem().toString();
                data.addProperty("full_name", newName); 
                data.addProperty("relation", newRole);
                data.addProperty("age", Integer.parseInt(ageF.getText().isEmpty() ? "0" : ageF.getText()));
                data.addProperty("gender", genderC.getSelectedItem().toString()); 
                data.addProperty("head_id", headId);
                
                if (isEdit) residentService.updateResident(existing.get("member_id").getAsString(), data);
                else residentService.addMember(data);
                
                // If Head, also update profile address
                if (newRole.equalsIgnoreCase("Head") && headId != null && !headId.isEmpty()) {
                    JsonObject addrData = new JsonObject();
                    addrData.addProperty("house_number", houseF.getText());
                    addrData.addProperty("street", streetF.getText());
                    addrData.addProperty("barangay", brgyF.getText());
                    addrData.addProperty("city", cityF.getText());
                    // Also update full_name in profile to keep them in sync if possible
                    addrData.addProperty("full_name", newName);
                    
                    residentService.updateProfile(headId, addrData);
                }
                
                editor.dispose(); 
                refreshFamilyTable(familyModel, headId); 
                loadResidentsData(); 
                JOptionPane.showMessageDialog(parent, "Resident information updated successfully!");
            } catch (Exception ex) { 
                ex.printStackTrace();
                JOptionPane.showMessageDialog(editor, "Error: " + ex.getMessage()); 
            }
        });
        
        gbc.gridy = row; p.add(save, gbc); 
        editor.add(new JScrollPane(p)); 
        editor.setVisible(true);
    }

    private void addEditorField(JPanel p, String label, JComponent field, GridBagConstraints gbc, int row) {
        gbc.gridy = row; gbc.gridx = 0; gbc.weightx = 0; p.add(new JLabel(label), gbc);
        gbc.gridx = 1; gbc.weightx = 1.0; gbc.insets = new Insets(10, 10, 10, 0); p.add(field, gbc);
        gbc.insets = new Insets(10, 0, 10, 0);
    }

    private void confirmDeleteMember(JDialog parent, String id, String name, String headId, DefaultTableModel familyModel) {
        if (JOptionPane.showConfirmDialog(parent, "Delete " + name + "?", "Confirm", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            new Thread(() -> {
                try {
                    if (residentService.deleteResident(id)) {
                        SwingUtilities.invokeLater(() -> { refreshFamilyTable(familyModel, headId); loadResidentsData(); });
                    }
                } catch (IOException e) { e.printStackTrace(); }
            }).start();
        }
    }

    private JPanel createStatCard(String title, String value, Color bgColor) {
        JPanel card = new JPanel(new BorderLayout()); card.setBackground(bgColor);
        card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(220, 220, 220), 1), new EmptyBorder(15, 20, 15, 20)));
        JLabel titleLabel = new JLabel(title); titleLabel.setFont(new Font("Arial", Font.PLAIN, 12)); titleLabel.setForeground(Color.DARK_GRAY);
        card.add(titleLabel, BorderLayout.NORTH);
        JLabel valueLabel = new JLabel(value); valueLabel.setFont(new Font("Arial", Font.BOLD, 22));
        statLabels.put(title, valueLabel); card.add(valueLabel, BorderLayout.CENTER);
        return card;
    }

    private void updateStatLabel(String title, String value) {
        JLabel label = statLabels.get(title); if (label != null) label.setText(value);
    }

    private void filterResults() { 
        String query = searchField.getText().trim();
        if (query.equals("Search by name...")) query = "";
        loadResidentsData(query); 
    }

    // ======================================================
    // ROUNDED PANEL HELPER (Matches InventoryPage)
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
    // ROUNDED BORDER HELPER (Matches InventoryPage)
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
}

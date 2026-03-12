# Barangay System - Java Swing Desktop Application

## Project Structure

\`\`\`
src/main/java/com/barangay/
├── BarangaySystemApp.java          (Main frame with CardLayout)
├── components/
│   ├── SidebarPanel.java           (Reusable sidebar navigation)
│   └── HeaderPanel.java            (Top header with profile)
└── pages/
    ├── LoginPage.java              (Login form - split screen)
    ├── DashboardPage.java          (Stats cards + charts)
    ├── ApprovalPage.java           (Two approval tables)
    ├── InventoryPage.java          (Item inventory table)
    ├── AnnouncementsPage.java      (Create & view announcements)
    ├── ReleasingPage.java          (QR scanner + release log)
    ├── DonationsPage.java          (Donation management)
    └── AccountSettingsPage.java    (Change password form)
\`\`\`

## Key Design Patterns

### 1. Main Application Frame
- **BarangaySystemApp.java** uses `BorderLayout` for sidebar + content
- **CardLayout** for page switching without recreating components
- All pages inherit from `JPanel`

### 2. Layout Managers Used
- **BorderLayout**: Main frame, page headers/content separation
- **GridLayout**: Sidebar menu (vertical), stat cards (horizontal), form sections
- **GridBagLayout**: Form fields with precise positioning
- **BoxLayout**: Vertical stacking of components
- **FlowLayout**: Search/filter bars

### 3. Reusable Components
- **SidebarPanel.java**: Left navigation, appears on all pages
- **HeaderPanel.java**: Top header with profile icon, appears on all pages
- Use `new SidebarPanel(this)` in main frame and `new HeaderPanel()` in each page

### 4. Page Switching
\`\`\`java
cardLayout.show(contentPanel, "DASHBOARD");
\`\`\`
Call from anywhere: `app.showPage("DASHBOARD");`

### 5. Modals (JDialog)
Used for:
- QR code scanner selection
- Donation rejection reasons
- Application details viewing

Example:
\`\`\`java
JDialog modal = new JDialog();
modal.setTitle("Modal Title");
modal.setSize(400, 300);
modal.setModal(true);
modal.setVisible(true);
\`\`\`

### 6. Charts (JFreeChart)
- Dashboard includes line charts and pie charts
- Add dependency: `org.jfree:jfreechart`
- Wrap charts in `ChartPanel` for Swing integration

### 7. Tables (JTable)
- Used in Dashboard, Approval, Inventory, Releasing, Donations
- Set row height: `table.setRowHeight(30)`
- Wrap in `JScrollPane` for scrolling

## Dependencies

Add to pom.xml:
\`\`\`xml
<!-- JFreeChart for graphs -->
<dependency>
    <groupId>org.jfree</groupId>
    <artifactId>jfreechart</artifactId>
    <version>1.5.3</version>
</dependency>

<!-- Optional: MigLayout for advanced layouts -->
<dependency>
    <groupId>com.miglayout</groupId>
    <artifactId>miglayout-swing</artifactId>
    <version>11.0</version>
</dependency>
\`\`\`

## Color Scheme
- Primary Blue: `new Color(25, 100, 180)`
- Background Gray: `new Color(245, 245, 245)`
- White: `Color.WHITE`
- Border Gray: `new Color(220, 220, 220)`
- Text Gray: `new Color(128, 128, 128)`

## Running the Application
\`\`\`bash
javac src/main/java/com/barangay/*.java src/main/java/com/barangay/pages/*.java
java -cp src/main/java com.barangay.BarangaySystemApp
\`\`\`

Or with Maven:
\`\`\`bash
mvn clean compile exec:java -Dexec.mainClass="com.barangay.BarangaySystemApp"
\`\`\`

## Future Enhancements
1. Database integration (JDBC/JPA)
2. Image upload preview for announcements
3. Real QR code scanning with external library
4. Authentication with user sessions
5. Data persistence and export features
6. Dark theme support

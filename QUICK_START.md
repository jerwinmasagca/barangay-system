# Quick Start Guide - Barangay System

## Prerequisites
- Java 11 or higher installed
- Maven installed

## Running the Application

### Option 1: Using Run Script (Recommended)

**On Windows:**
\`\`\`bash
run.bat
\`\`\`

**On Linux/macOS:**
\`\`\`bash
chmod +x run.sh
./run.sh
\`\`\`

### Option 2: Using Maven Directly

\`\`\`bash
mvn clean package
java -jar target/barangay-system.jar
\`\`\`

### Option 3: Direct Execution During Development

\`\`\`bash
mvn exec:java -Dexec.mainClass="com.barangay.BarangaySystemApp"
\`\`\`

## Using the Application

1. **Login Screen** appears first
   - Enter any username and password
   - Click "Login" button

2. **Dashboard** - Shows statistics, charts, and recent donations

3. **Navigate** using the left sidebar to access:
   - Approval management
   - Inventory tracking
   - Announcements
   - Releasing confirmations
   - Donations tracking
   - Account Settings

4. **Logout** - Click "Logout" in sidebar to return to login

## Troubleshooting

### "Command not found: mvn"
- Install Maven: https://maven.apache.org/install.html
- Or use Java directly: `java -jar target/barangay-system.jar`

### Port already in use
- Close other applications using port 8080
- Or modify the application

### Out of Memory error
- Run with more memory: `java -Xmx1024m -jar target/barangay-system.jar`

## Project Structure

\`\`\`
src/main/java/com/barangay/
├── BarangaySystemApp.java      (Main application frame)
├── components/
│   ├── SidebarPanel.java       (Navigation sidebar)
│   └── HeaderPanel.java        (Top header)
└── pages/
    ├── LoginPage.java
    ├── DashboardPage.java
    ├── ApprovalPage.java
    ├── InventoryPage.java
    ├── AnnouncementsPage.java
    ├── ReleasingPage.java
    ├── DonationsPage.java
    └── AccountSettingsPage.java

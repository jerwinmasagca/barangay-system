# How to Build and Run the Barangay System Application

## Prerequisites

Before running the application, make sure you have:
- **Java 11 or higher** installed
- **Maven 3.6.0 or higher** installed
- A terminal/command prompt

### Check Java Version
\`\`\`bash
java -version
\`\`\`

### Check Maven Version
\`\`\`bash
mvn -version
\`\`\`

If you don't have Maven installed, download it from: https://maven.apache.org/download.cgi

---

## Step 1: Navigate to Project Directory

\`\`\`bash
cd /path/to/barangay-system
\`\`\`

---

## Step 2: Build the Project

Run the following command to compile and build the project:

\`\`\`bash
mvn clean package
\`\`\`

This command will:
- Clean previous builds
- Download all dependencies (including JFreeChart)
- Compile all Java files
- Create an executable JAR file

**Expected output:** `BUILD SUCCESS`

The JAR file will be created at: `target/barangay-system.jar`

---

## Step 3: Run the Application

### Option A: Run Using Maven (Recommended for Development)

\`\`\`bash
mvn exec:java -Dexec.mainClass="com.barangay.BarangaySystemApp"
\`\`\`

### Option B: Run Using JAR File (Production)

\`\`\`bash
java -jar target/barangay-system.jar
\`\`\`

### Option C: Run from IDE (IntelliJ, Eclipse, VS Code)

1. Import the project as a Maven project
2. Right-click on `BarangaySystemApp.java` 
3. Select **Run BarangaySystemApp.main()**

---

## Troubleshooting

### Issue: "mvn command not found"
**Solution:** Maven is not installed or not in PATH. Install Maven or add it to your system PATH.

### Issue: "BUILD FAILURE - Cannot find symbol"
**Solution:** Make sure all Java files are in the correct directory structure:
\`\`\`
src/main/java/com/barangay/
├── BarangaySystemApp.java
├── components/
│   ├── SidebarPanel.java
│   └── HeaderPanel.java
└── pages/
    ├── LoginPage.java
    ├── DashboardPage.java
    ├── ApprovalPage.java
    ├── InventoryPage.java
    ├── AnnouncementsPage.java
    ├── ReleasingPage.java
    ├── DonationsPage.java
    └── AccountSettingsPage.java
\`\`\`

### Issue: "JFreeChart not found"
**Solution:** Maven failed to download dependencies. Try:
\`\`\`bash
mvn clean install
mvn dependency:resolve
\`\`\`

### Issue: Application starts but shows blank window
**Solution:** The application might need more time to load. Wait a few seconds, and ensure your screen resolution is at least 1400x900.

---

## Application Usage

### Login Page
- Username: (any value for demo)
- Password: (any value for demo)
- Click **Login** to enter the dashboard

### Navigation
- Use the left sidebar to navigate between pages
- Click **Logout** to return to the login page

### Dashboard Features
- View statistics cards with metrics
- See charts for user registration growth and affected areas
- View recent donation table

---

## Next Steps

After successfully running the application, you can:

1. **Add Database Integration:** Connect to MySQL or PostgreSQL for persistent data storage
2. **Add Authentication:** Implement real login with user credentials
3. **Customize Data:** Replace sample data with real data from your database
4. **Deploy:** Package as standalone EXE for Windows using Launch4j, or as DMG for macOS

---

## Quick Reference Commands

| Command | Purpose |
|---------|---------|
| `mvn clean` | Delete build folder |
| `mvn compile` | Compile Java files |
| `mvn package` | Create JAR file |
| `mvn clean package` | Clean, compile, and package |
| `java -jar target/barangay-system.jar` | Run the application |

---

## Need Help?

If you encounter issues:
1. Check that pom.xml is in the root directory
2. Ensure all Java files are in `src/main/java/com/barangay/`
3. Delete the `target` folder and rebuild: `mvn clean package`
4. Check Maven Central Repository is accessible (requires internet connection for first build)

# Barangay System Desktop Application

A comprehensive Java Swing desktop application for managing barangay (village) operations including approvals, inventory, announcements, donations, and resident services.

## Features

- **Dashboard**: Overview with statistics, charts, and recent activity
- **Approval Management**: Track pending account verifications and application approvals
- **Inventory Management**: Monitor available goods and supplies
- **Announcements**: Create and manage announcements and applications for assistance
- **Releasing System**: QR code-based distribution tracking with release logs
- **Donations Management**: Process and track incoming donations
- **Account Settings**: Secure password management for staff accounts

## System Requirements

- Java 11 or higher
- Maven 3.6 or higher

## Building the Project

1. Clone or download the project
2. Navigate to the project directory
3. Build with Maven:

\`\`\`bash
mvn clean package
\`\`\`

This will create an executable JAR file at `target/barangay-system.jar`

## Running the Application

\`\`\`bash
# Using Maven
mvn exec:java -Dexec.mainClass="com.barangay.BarangaySystemApp"

# Or run the JAR directly
java -jar target/barangay-system.jar
\`\`\`

## Project Structure

\`\`\`
src/main/java/com/barangay/
├── BarangaySystemApp.java           # Main application frame
├── components/
│   ├── SidebarPanel.java            # Navigation sidebar (all pages)
│   └── HeaderPanel.java             # Top header (all pages)
└── pages/
    ├── LoginPage.java               # Staff login
    ├── DashboardPage.java           # Dashboard with stats & charts
    ├── ApprovalPage.java            # Approval management
    ├── InventoryPage.java           # Inventory tracking
    ├── AnnouncementsPage.java       # Announcements & applications
    ├── ReleasingPage.java           # QR-based releasing with logs
    ├── DonationsPage.java           # Donation management
    └── AccountSettingsPage.java     # Password management
\`\`\`

## Dependencies

- **JFreeChart 1.5.3**: Charts and graphs
- **Joda-Time 2.10.13**: Date/time utilities
- **SLF4J 1.7.36**: Logging framework
- **Gson 2.10.1**: JSON processing
- **MySQL JDBC Driver 8.0.33**: Database connectivity (optional)

## Development

The application uses a card-based layout system where:
- **CardLayout** manages page switching
- **BorderLayout** organizes main sections
- **GridBagLayout** handles complex form layouts
- **GridLayout** arranges uniform components

## Future Enhancements

- Database integration (MySQL/PostgreSQL)
- QR code generation and scanning
- File upload for announcements and images
- Advanced reporting and analytics
- Multi-user authentication
- Real-time notifications

## License

Proprietary - Barangay System

## Support

For issues or feature requests, please contact the development team.

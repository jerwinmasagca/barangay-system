# Installation Guide

## Prerequisites

- Java Development Kit (JDK) 11 or later
- Maven 3.6 or later
- Git (optional, for cloning the repository)

## Step-by-Step Installation

### 1. Install Java (if not already installed)

**Windows:**
- Download from [oracle.com](https://www.oracle.com/java/technologies/downloads/)
- Run installer and follow the prompts
- Verify: `java -version`

**macOS:**
\`\`\`bash
brew install openjdk@11
\`\`\`

**Linux (Ubuntu/Debian):**
\`\`\`bash
sudo apt-get install openjdk-11-jdk
\`\`\`

### 2. Install Maven

**Windows:**
- Download from [maven.apache.org](https://maven.apache.org/download.cgi)
- Extract to a folder (e.g., `C:\Maven`)
- Add to PATH environment variable

**macOS:**
\`\`\`bash
brew install maven
\`\`\`

**Linux:**
\`\`\`bash
sudo apt-get install maven
\`\`\`

Verify: `mvn -version`

### 3. Download Project

\`\`\`bash
# Clone from repository
git clone <repository-url>
cd barangay-system
\`\`\`

### 4. Build Project

\`\`\`bash
mvn clean package
\`\`\`

The build should complete successfully with a JAR file created at:
`target/barangay-system.jar`

### 5. Run Application

\`\`\`bash
java -jar target/barangay-system.jar
\`\`\`

The application window will open automatically.

## Troubleshooting

**Maven build fails:**
- Ensure Java and Maven are installed correctly
- Check internet connection for downloading dependencies
- Delete `.m2` folder and retry: `rm -rf ~/.m2/repository`

**Application won't start:**
- Verify Java version: `java -version` (should be 11+)
- Check JAR file was created in target folder
- Run from command line to see error messages

**Missing dependencies:**
- Run: `mvn dependency:resolve`
- Ensure you're connected to the internet

## Default Login Credentials

The application starts at the login page. For testing, you can use any credentials (actual validation will be implemented with database integration).

- **Username:** admin
- **Password:** admin

## Next Steps

1. Test all page navigation from the sidebar
2. Explore the dashboard statistics
3. Test form submissions on each page
4. Connect to database when ready for data persistence

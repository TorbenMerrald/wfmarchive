# Prerequisites

Before installing WFM Archive, ensure your system meets the following requirements.

## System Requirements

### Hardware
- **CPU**: Minimum 2 cores, recommended 4+ cores
- **RAM**: Minimum 4GB, recommended 8GB+
- **Disk**: Minimum 10GB free space for application and data

### Operating System
- Linux (Ubuntu 18.04+, CentOS 7+, RHEL 7+)
- Windows Server 2016+
- macOS 10.14+ (for development)

## Software Requirements

### Required Software

#### Java Development Kit (JDK)
- **Version**: Java 11 (required)
- **Vendor**: OpenJDK or Oracle JDK
- **Installation**:
  ```bash
  # Ubuntu/Debian
  sudo apt-get install openjdk-11-jdk

  # CentOS/RHEL
  sudo yum install java-11-openjdk-devel

  # macOS
  brew install openjdk@11
  ```

#### Gradle
- **Version**: 5.6.4 (included via wrapper)
- **Note**: Use the included Gradle wrapper (`./gradlew`)

### Database Requirements

#### Development Database
- **HSQLDB**: Embedded (automatically configured)

#### Production Database
- **Microsoft SQL Server**: 2016 or later
- **Connection Requirements**:
  - TCP/IP enabled
  - Port 1433 (default) accessible
  - SQL Server Authentication enabled

#### Document Storage
- **MongoDB**: Version 4.10 or later
- **Configuration**:
  ```bash
  # Install MongoDB
  # Ubuntu/Debian
  sudo apt-get install mongodb

  # Start MongoDB service
  sudo systemctl start mongod
  sudo systemctl enable mongod
  ```

### Optional Dependencies

#### For File Storage
- **Amazon S3** or S3-compatible storage
- AWS credentials with appropriate permissions

#### For Authentication
- **Keycloak**: Version 11+ (for SSO)
- Java 11 runtime environment

#### For IBM i-Series Integration
- **JT400**: IBM Toolbox for Java (included in dependencies)
- Network access to i-Series system

#### For Docker Deployment
- **Docker**: Version 20.10+
- **Docker Compose**: Version 1.28+ or Docker Compose V2

## Network Requirements

### Ports
The following ports need to be available:

| Service | Port | Description |
|---------|------|-------------|
| Web Application | 8080 | Main application UI |
| Portal | 8081 | Public portal interface |
| SQL Server | 1433 | Database connection |
| MongoDB | 27017 | Document storage |
| Keycloak | 8443 | Authentication service |

### External Service Access
Ensure network access to:
- Amazon S3 (if using)
- Keycloak server (if using SSO)
- IBM i-Series systems (if integrated)
- SMTP server (for email notifications)

## Development Tools (Recommended)

### IDE
- **IntelliJ IDEA**: Community or Ultimate Edition
  - CUBA Plugin (optional but recommended)
  - Groovy plugin

### Version Control
- **Git**: Version 2.0+
- Access to project repository

### Build Tools
- **Maven Repository Access**: For dependency resolution
- **npm**: For theme building (optional)

## Verification

Verify your environment:

```bash
# Check Java version
java -version
# Should output: openjdk version "11.x.x"

# Check Gradle wrapper
./gradlew --version
# Should output: Gradle 5.6.4

# Check MongoDB (if installed)
mongod --version
# Should output: db version v4.10.x or later

# Check Docker (if using)
docker --version
docker-compose --version
```

## Next Steps

Once all prerequisites are met, proceed to the [Installation Guide](./installation.md).
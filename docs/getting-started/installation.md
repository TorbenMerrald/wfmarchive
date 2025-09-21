# Installation Guide

This guide walks you through installing WFM Archive in different environments.

## Table of Contents
1. [Clone Repository](#clone-repository)
2. [Development Installation](#development-installation)
3. [Docker Installation](#docker-installation)
4. [Production Installation](#production-installation)

## Clone Repository

First, clone the WFM Archive repository:

```bash
git clone https://github.com/your-org/wfmarchive.git
cd wfmarchive
```

## Development Installation

### 1. Configure Development Database

The development environment uses HSQLDB by default. Create the database:

```bash
./gradlew createDb
```

### 2. Configure Application Properties

Copy the development configuration template:

```bash
cp modules/core/src/dk/bpas/wfmarchive/dev-app.properties.template \
   modules/core/src/dk/bpas/wfmarchive/dev-app.properties
```

Edit the configuration file as needed.

### 3. Build the Application

```bash
# Clean and build all modules
./gradlew clean assemble

# Build SCSS themes
./gradlew buildScssThemes
```

### 4. Deploy and Run

```bash
# Deploy to embedded Tomcat
./gradlew deploy

# Start the application
./gradlew start

# Or use the restart command for both
./gradlew restart
```

### 5. Access the Application

- **Web Application**: http://localhost:8080/app
- **Portal**: http://localhost:8080/app-portal
- **Default Credentials**: admin / admin (change immediately)

## Docker Installation

### 1. Build Docker Image

```bash
# Build WAR file first
./gradlew buildWar

# Build Docker image
docker build -t wfmarchive:latest .
```

### 2. Configure Docker Environment

Navigate to the Docker configuration directory:

```bash
cd docker-image
```

Edit `docker-compose.yml` to configure:
- Database connections
- MongoDB settings
- Environment variables

### 3. Start Services

```bash
# Start all services
docker-compose up -d

# Or with Docker Compose V2
docker compose up -d

# View logs
docker-compose logs -f
```

### 4. Initialize Database

```bash
# Create database schema
./gradlew createBitbucketDatabase

# Or update existing schema
./gradlew updateBitbucketDatabase
```

### 5. Access Application

- **Web Application**: http://localhost:8080/app
- **Portal**: http://localhost:8081/app-portal

## Production Installation

### 1. Prepare Database

Create a SQL Server database and user:

```sql
-- Create database
CREATE DATABASE wfmarchive;
GO

-- Create user
CREATE LOGIN wfmarchive_user WITH PASSWORD = 'StrongPassword123!';
GO

USE wfmarchive;
GO

CREATE USER wfmarchive_user FOR LOGIN wfmarchive_user;
GO

-- Grant permissions
ALTER ROLE db_owner ADD MEMBER wfmarchive_user;
GO
```

### 2. Configure MongoDB

Install and configure MongoDB for production:

```bash
# Edit MongoDB configuration
sudo vi /etc/mongod.conf

# Enable authentication and set bind IP
security:
  authorization: enabled
net:
  bindIp: 0.0.0.0

# Restart MongoDB
sudo systemctl restart mongod
```

Create MongoDB user:

```javascript
use wfmarchive
db.createUser({
  user: "wfmarchive",
  pwd: "SecurePassword",
  roles: [{ role: "readWrite", db: "wfmarchive" }]
})
```

### 3. Configure Application

Create production configuration:

```bash
cp modules/core/src/dk/bpas/wfmarchive/app.properties.template \
   modules/core/src/dk/bpas/wfmarchive/app.properties
```

Edit `app.properties`:

```properties
# Database configuration
cuba.dataSource.host = your-sql-server.domain.com
cuba.dataSource.dbName = wfmarchive
cuba.dataSource.username = wfmarchive_user
cuba.dataSource.password = StrongPassword123!

# MongoDB configuration
mongodb.host = your-mongodb-server.domain.com
mongodb.port = 27017
mongodb.database = wfmarchive
mongodb.username = wfmarchive
mongodb.password = SecurePassword

# S3 Configuration (if using)
amazonS3.accessKey = YOUR_ACCESS_KEY
amazonS3.secretAccessKey = YOUR_SECRET_KEY
amazonS3.bucketName = wfmarchive-files
amazonS3.region = eu-west-1
```

### 4. Build for Production

```bash
# Build WAR file for application server
./gradlew buildWar

# Or build standalone JAR
./gradlew buildUberJar
```

### 5. Deploy Application

#### Option A: Deploy to Tomcat

```bash
# Copy WAR files to Tomcat
cp build/distributions/war/*.war $TOMCAT_HOME/webapps/

# Start Tomcat
$TOMCAT_HOME/bin/startup.sh
```

#### Option B: Run Uber JAR

```bash
java -Xmx2G -jar build/distributions/uberJar/app.jar
```

### 6. Configure Reverse Proxy (Optional)

Example Nginx configuration:

```nginx
server {
    listen 443 ssl;
    server_name wfmarchive.yourdomain.com;

    ssl_certificate /etc/ssl/certs/your-cert.pem;
    ssl_certificate_key /etc/ssl/private/your-key.pem;

    location / {
        proxy_pass http://localhost:8080;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
    }
}
```

## Post-Installation Steps

### 1. Change Default Passwords

Log in with admin account and immediately change the default password.

### 2. Configure Keycloak (If Using SSO)

See [Authentication Guide](../api/authentication.md) for Keycloak setup.

### 3. Set Up Backups

Configure automated backups for:
- SQL Server database
- MongoDB collections
- S3 bucket (if using)

### 4. Configure Monitoring

Set up monitoring for:
- Application logs: `/logs/app.log`
- Performance metrics: `/logs/perfstat.log`
- System resources

## Verification

Verify installation:

```bash
# Check application health
curl http://localhost:8080/app/health

# Check database connectivity
./gradlew testDatabaseConnection

# View application logs
tail -f deploy/app_home/logs/app.log
```

## Troubleshooting

### Common Issues

#### Database Connection Failed
- Verify SQL Server is running
- Check firewall rules for port 1433
- Confirm credentials in app.properties

#### MongoDB Connection Issues
- Ensure MongoDB is running: `systemctl status mongod`
- Check authentication settings
- Verify network connectivity

#### Application Won't Start
- Check Java version: `java -version`
- Review logs in `deploy/app_home/logs/`
- Ensure all required ports are available

## Next Steps

- Review [Configuration Guide](./configuration.md) for detailed settings
- Follow the [Quick Start Guide](./quick-start.md) to create your first document
- Set up [CI/CD Pipeline](../deployment/ci-cd.md) for automated deployments
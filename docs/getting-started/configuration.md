# Configuration Guide

This guide covers all configuration options for WFM Archive across different environments.

## Configuration Files

WFM Archive uses different configuration files for each module and environment:

### Core Module Configuration
- **Development**: `modules/core/src/dk/bpas/wfmarchive/dev-app.properties`
- **Production**: `modules/core/src/dk/bpas/wfmarchive/app.properties`
- **Docker**: `modules/core/src/dk/bpas/wfmarchive/docker-app.properties`

### Web Module Configuration
- **All Environments**: `modules/web/src/dk/bpas/wfmarchive/web-app.properties`

### Portal Module Configuration
- **All Environments**: `modules/portal/src/dk/bpas/wfmarchive/portal-app.properties`

## Database Configuration

### SQL Server (Production)

```properties
# modules/core/src/dk/bpas/wfmarchive/app.properties

# Main database connection
cuba.dataSource.host = devsql2017.bpas.local
cuba.dataSource.port = 1433
cuba.dataSource.dbName = wfmarchive_arrayfields
cuba.dataSource.username = root
cuba.dataSource.password = ${DB_PASSWORD}

# Connection pool settings
cuba.dataSource.maxPoolSize = 50
cuba.dataSource.minPoolSize = 5
cuba.dataSource.maxIdleTime = 300
cuba.dataSource.connectionTimeout = 30000

# HikariCP settings
cuba.hikaricp.leakDetectionThreshold = 120000
cuba.hikaricp.maxLifetime = 1800000
```

### HSQLDB (Development)

```properties
# modules/core/src/dk/bpas/wfmarchive/dev-app.properties

cuba.dataSource.dbName = wfmarchive-dev
cuba.dataSource.host = localhost:9010
cuba.dataSource.username = sa
cuba.dataSource.password =
```

### Docker Database

```properties
# modules/core/src/dk/bpas/wfmarchive/docker-app.properties

cuba.dataSource.host = ${DB_HOST:127.0.0.1}
cuba.dataSource.port = ${DB_PORT:1433}
cuba.dataSource.dbName = ${DB_NAME:wfmarchive}
cuba.dataSource.username = ${DB_USER:sa}
cuba.dataSource.password = ${DB_PASSWORD:abcDEF123#}
```

## MongoDB Configuration

```properties
# MongoDB connection settings
mongodb.enabled = true
mongodb.host = ${MONGO_HOST:localhost}
mongodb.port = ${MONGO_PORT:27017}
mongodb.database = ${MONGO_DB:wfmarchive}
mongodb.username = ${MONGO_USER:}
mongodb.password = ${MONGO_PASSWORD:}

# MongoDB connection pool
mongodb.connectionsPerHost = 100
mongodb.threadsAllowedToBlockForConnectionMultiplier = 5
mongodb.connectTimeout = 10000
mongodb.maxWaitTime = 120000
mongodb.socketTimeout = 0
mongodb.socketKeepAlive = true

# MongoDB collections
mongodb.collection.documents = documents
mongodb.collection.archives = archives
mongodb.collection.temp = temp_files
```

## Amazon S3 Configuration

```properties
# S3 Storage settings
amazonS3.enabled = ${S3_ENABLED:false}
amazonS3.accessKey = ${AWS_ACCESS_KEY_ID}
amazonS3.secretAccessKey = ${AWS_SECRET_ACCESS_KEY}
amazonS3.region = ${AWS_REGION:eu-west-1}
amazonS3.bucketName = ${S3_BUCKET:wfmarchive-files}

# S3 performance settings
amazonS3.connectionTimeout = 60000
amazonS3.socketTimeout = 60000
amazonS3.maxConnections = 50
amazonS3.maxRetries = 3

# S3 migration settings
amazonS3.migration.enabled = false
amazonS3.migration.batchSize = 100
amazonS3.migration.threadCount = 5
```

## Keycloak Authentication

```properties
# Keycloak SSO configuration
keycloak.enabled = ${KEYCLOAK_ENABLED:false}
keycloak.serverUrl = ${KEYCLOAK_URL:http://localhost:8443/auth}
keycloak.realm = ${KEYCLOAK_REALM:wfmarchive}
keycloak.clientId = ${KEYCLOAK_CLIENT_ID:wfmarchive-app}
keycloak.clientSecret = ${KEYCLOAK_CLIENT_SECRET}

# Keycloak user sync
keycloak.sync.enabled = true
keycloak.sync.schedule = 0 0 2 * * ?  # Daily at 2 AM
keycloak.sync.batchSize = 100

# Keycloak SSL settings
keycloak.ssl.required = external
keycloak.ssl.truststore = ${KEYCLOAK_TRUSTSTORE}
keycloak.ssl.truststorePassword = ${KEYCLOAK_TRUSTSTORE_PASSWORD}
```

## External Database Connections

```properties
# External database pools (HikariCP)
external.db.pool.size = 10
external.db.pool.timeout = 30000
external.db.pool.idleTimeout = 600000
external.db.pool.maxLifetime = 1800000
external.db.pool.leakDetectionThreshold = 120000

# Database-specific settings can be configured per connection
# These are defined in the Database entity configuration
```

## Application Settings

### General Settings

```properties
# Application name and URLs
cuba.webAppUrl = http://localhost:8080/app
cuba.webPort = 8080
cuba.webContextName = app

# Portal settings
cuba.portal.enabled = true
cuba.portalUrl = http://localhost:8080/app-portal

# File upload settings
cuba.maxUploadSizeMb = 100
cuba.tempDir = ${app.home}/temp
```

### Performance Settings

```properties
# Caching (Caffeine)
cache.enabled = true
cache.maximumSize = 10000
cache.expireAfterWrite = 3600  # seconds
cache.expireAfterAccess = 1800  # seconds

# Thread pool settings
executor.corePoolSize = 10
executor.maxPoolSize = 50
executor.queueCapacity = 100
executor.keepAliveSeconds = 60
```

### Email Configuration

```properties
# SMTP settings
cuba.email.smtpHost = ${SMTP_HOST:localhost}
cuba.email.smtpPort = ${SMTP_PORT:25}
cuba.email.smtpAuthRequired = ${SMTP_AUTH:false}
cuba.email.smtpUser = ${SMTP_USER}
cuba.email.smtpPassword = ${SMTP_PASSWORD}
cuba.email.smtpStartTlsEnable = ${SMTP_TLS:false}
cuba.email.fromAddress = noreply@wfmarchive.local
```

## Workflow Configuration

```properties
# Flowable process engine
flowable.enabled = true
flowable.database-schema = wfmarchive
flowable.database-schema-update = true
flowable.async-executor-activate = true
flowable.history-level = audit

# Workflow execution
workflow.executor.corePoolSize = 5
workflow.executor.maxPoolSize = 10
workflow.executor.queueCapacity = 50
```

## Logging Configuration

### Logback Configuration

Location: `deploy/app_home/logback.xml`

```xml
<configuration>
    <property name="logDir" value="${app.home}/logs"/>

    <appender name="File" class="ch.qos.logback.core.rolling.RollingFileAppender">
        <file>${logDir}/app.log</file>
        <rollingPolicy class="ch.qos.logback.core.rolling.TimeBasedRollingPolicy">
            <fileNamePattern>${logDir}/app.%d{yyyy-MM-dd}.log</fileNamePattern>
            <maxHistory>30</maxHistory>
            <totalSizeCap>10GB</totalSizeCap>
        </rollingPolicy>
        <encoder>
            <pattern>%d{ISO8601} %-5level [%thread] %logger{36} - %msg%n</pattern>
        </encoder>
    </appender>

    <!-- Application loggers -->
    <logger name="dk.bpas.wfmarchive" level="DEBUG"/>
    <logger name="com.haulmont.cuba" level="INFO"/>

    <!-- Performance logger -->
    <logger name="com.haulmont.cuba.core.app.PerformanceLogInterceptor" level="INFO">
        <appender-ref ref="PerfLog"/>
    </logger>

    <root level="INFO">
        <appender-ref ref="File"/>
    </root>
</configuration>
```

### Log Levels

```properties
# Set log levels in app.properties
logging.level.dk.bpas.wfmarchive = DEBUG
logging.level.com.haulmont.cuba = INFO
logging.level.org.springframework = WARN
logging.level.org.eclipse.persistence = WARN
```

## Security Configuration

```properties
# Security settings
cuba.rest.requiresSecurityToken = true
cuba.rest.anonymousEnabled = false
cuba.rest.tokenMaskingEnabled = false

# Password policy
cuba.security.passwordPolicyEnabled = true
cuba.security.passwordPolicyRegExp = ^(?=.*[A-Z])(?=.*[a-z])(?=.*\\d)(?=.*[@$!%*?&])[A-Za-z\\d@$!%*?&]{8,}$

# Session settings
cuba.httpSessionExpirationTimeoutSec = 3600
cuba.userSessionExpirationTimeoutSec = 7200
cuba.rememberMeExpirationTimeoutSec = 604800  # 7 days
```

## Environment Variables

The application supports environment variable substitution using the `${VAR_NAME:default}` syntax:

```bash
# Set environment variables
export DB_HOST=production-sql.domain.com
export DB_PASSWORD=SecurePassword123
export MONGO_HOST=production-mongo.domain.com
export AWS_ACCESS_KEY_ID=AKIAXXXXXXXXXXXXXXXX
export AWS_SECRET_ACCESS_KEY=wJalrXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXX
export KEYCLOAK_URL=https://auth.domain.com/auth
```

## Docker Environment

For Docker deployments, use docker-compose environment files:

```yaml
# docker-compose.yml
services:
  app:
    environment:
      - DB_HOST=db
      - DB_PASSWORD=${DB_PASSWORD}
      - MONGO_HOST=mongodb
      - S3_ENABLED=true
    env_file:
      - .env
```

Create `.env` file:

```bash
# .env
DB_PASSWORD=SecurePassword123
MONGO_PASSWORD=MongoPassword456
AWS_ACCESS_KEY_ID=AKIAXXXXXXXXXXXXXXXX
AWS_SECRET_ACCESS_KEY=wJalrXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXX
```

## Application Profiles

Use Spring profiles for environment-specific configuration:

```bash
# Set active profile
export SPRING_PROFILES_ACTIVE=production

# Or via JVM parameter
java -Dspring.profiles.active=production -jar app.jar
```

## Validation

Test configuration:

```bash
# Validate database connection
./gradlew testDatabaseConnection

# Check configuration
./gradlew printConfiguration

# Verify external services
./gradlew checkExternalServices
```

## Best Practices

1. **Never commit sensitive data** - Use environment variables for passwords
2. **Use configuration templates** - Keep `.template` files in version control
3. **Environment-specific files** - Separate dev, test, and production configs
4. **Secure secrets** - Use secret management tools in production
5. **Monitor configuration changes** - Track and audit configuration updates
6. **Document custom properties** - Add comments for non-standard settings

## Next Steps

- Continue to [Quick Start Guide](./quick-start.md) to use the application
- Review [Security Best Practices](../operations/security.md)
- Set up [Monitoring](../operations/monitoring.md)
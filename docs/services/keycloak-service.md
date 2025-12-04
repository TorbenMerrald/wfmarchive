# Keycloak Service

The Keycloak Service provides Single Sign-On (SSO) authentication and user management functionality, integrating WFM Archive with Keycloak identity provider.

## Interface Definition

**Location**: `modules/global/src/dk/bpas/wfmarchive/service/KeycloakService.java`
**Implementation**: `modules/core/src/dk/bpas/wfmarchive/service/KeycloakServiceBean.java`

```java
public interface KeycloakService {
    String NAME = "wfmarchive_KeycloakService";
    String APPLICATION_ROLE_PREFIX = "ARC.ROLE.";

    // Authentication flow
    String getLoginUrl(String appUrl, OAuth2ResponseType responseType);
    KeycloakToken getKeycloakToken(String appUrl, String code);
    void logout();

    // Token management
    KeycloakAccessData getAccessData(KeycloakToken keycloakToken);
    KeycloakRefreshData getRefreshData(KeycloakToken keycloakToken);
    String getAccessToken(String realm, String clientId, String clientSecret) throws IOException;

    // User management
    List<KeycloakUser> fetchKeycloakUsers(String realm, String group, String accessToken, int first, int max)
        throws IOException;
    UserRoleMappings fetchUserRoles(String realm, String userId, String accessToken)
        throws IOException;

    // OAuth2 response types
    enum OAuth2ResponseType {
        CODE("code"),
        TOKEN("token"),
        CODE_TOKEN("code%20token");
    }
}
```

## Core Components

### 1. Data Classes

#### KeycloakUser
```java
public static class KeycloakUser implements Serializable {
    private String id;
    private String username;
    private String email;
    private String firstName;
    private String lastName;
    private boolean enabled;
    private boolean emailVerified;
    private Map<String, List<String>> attributes;

    // Getters and setters
}
```

#### KeycloakToken
```java
public static class KeycloakToken implements Serializable {
    private String accessToken;
    private String refreshToken;
    private String tokenType;
    private int expiresIn;
    private int refreshExpiresIn;
    private String scope;

    // Getters and setters
}
```

#### UserRoleMappings
```java
public static class UserRoleMappings {
    private List<KeycloakRole> realmMappings;
    private Map<String, List<KeycloakRole>> clientMappings;

    // Methods to extract application roles
    public List<String> getApplicationRoles() {
        return realmMappings.stream()
            .filter(role -> role.getName().startsWith(APPLICATION_ROLE_PREFIX))
            .map(KeycloakRole::getName)
            .collect(Collectors.toList());
    }
}
```

## Authentication Flow

### 1. OAuth2 Authorization Code Flow

#### Step 1: Generate Login URL
```java
@Service
public class AuthenticationController {
    @Inject
    private KeycloakService keycloakService;

    public String initiateLogin(String appUrl) {
        // Generate Keycloak login URL
        String loginUrl = keycloakService.getLoginUrl(appUrl, OAuth2ResponseType.CODE);

        // Redirect user to Keycloak
        return "redirect:" + loginUrl;
    }
}
```

#### Step 2: Handle OAuth Callback
```java
@Controller
public class OAuth2CallbackController {
    @Inject
    private KeycloakService keycloakService;

    @RequestMapping("/oauth2/callback")
    public String handleCallback(@RequestParam String code, @RequestParam String state) {
        try {
            // Exchange authorization code for tokens
            KeycloakToken token = keycloakService.getKeycloakToken(appUrl, code);

            // Extract user information
            KeycloakAccessData accessData = keycloakService.getAccessData(token);

            // Create user session
            createUserSession(accessData);

            return "redirect:/dashboard";

        } catch (Exception e) {
            log.error("OAuth2 callback failed: {}", e.getMessage());
            return "redirect:/login?error=auth_failed";
        }
    }
}
```

### 2. Token Management

#### Access Token Validation
```java
public class SecurityFilter {
    @Inject
    private KeycloakService keycloakService;

    public boolean validateAccessToken(String token) {
        try {
            KeycloakToken keycloakToken = new KeycloakToken();
            keycloakToken.setAccessToken(token);

            KeycloakAccessData accessData = keycloakService.getAccessData(keycloakToken);

            // Check token expiration
            if (accessData.getExpiration() < System.currentTimeMillis() / 1000) {
                return false;
            }

            return true;

        } catch (Exception e) {
            log.warn("Token validation failed: {}", e.getMessage());
            return false;
        }
    }
}
```

#### Token Refresh
```java
public class TokenRefreshService {
    @Inject
    private KeycloakService keycloakService;

    public KeycloakToken refreshToken(KeycloakToken expiredToken) {
        try {
            KeycloakRefreshData refreshData = keycloakService.getRefreshData(expiredToken);

            if (refreshData.isValid()) {
                // Request new tokens using refresh token
                return requestNewTokens(refreshData.getRefreshToken());
            } else {
                throw new AuthenticationException("Refresh token expired");
            }

        } catch (Exception e) {
            log.error("Token refresh failed: {}", e.getMessage());
            throw new AuthenticationException("Token refresh failed", e);
        }
    }
}
```

## User Management

### 1. User Synchronization

#### Fetch Users from Keycloak
```java
@Service(KeycloakUserSyncService.NAME)
public class KeycloakUserSyncServiceBean implements KeycloakUserSyncService {
    @Inject
    private KeycloakService keycloakService;

    @Scheduled(cron = "0 0 2 * * ?") // Daily at 2 AM
    public void syncUsers() {
        try {
            String accessToken = getServiceAccountToken();

            // Fetch users in batches
            int first = 0;
            int max = 100;
            List<KeycloakUser> allUsers = new ArrayList<>();

            List<KeycloakUser> batch;
            do {
                batch = keycloakService.fetchKeycloakUsers(
                    realm,
                    groupName,
                    accessToken,
                    first,
                    max
                );
                allUsers.addAll(batch);
                first += max;
            } while (batch.size() == max);

            // Synchronize with local database
            synchronizeLocalUsers(allUsers);

        } catch (Exception e) {
            log.error("User synchronization failed: {}", e.getMessage());
        }
    }
}
```

#### User Role Mapping
```java
public class UserRoleService {
    @Inject
    private KeycloakService keycloakService;

    public void syncUserRoles(String userId) {
        try {
            String accessToken = getServiceAccountToken();

            // Fetch user roles from Keycloak
            UserRoleMappings roleMappings = keycloakService.fetchUserRoles(
                realm,
                userId,
                accessToken
            );

            // Extract application-specific roles
            List<String> applicationRoles = roleMappings.getApplicationRoles();

            // Update local user roles
            updateLocalUserRoles(userId, applicationRoles);

        } catch (Exception e) {
            log.error("Role synchronization failed for user {}: {}", userId, e.getMessage());
        }
    }

    private List<String> extractApplicationRoles(UserRoleMappings roleMappings) {
        return roleMappings.getRealmMappings().stream()
            .filter(role -> role.getName().startsWith(KeycloakService.APPLICATION_ROLE_PREFIX))
            .map(role -> role.getName().substring(KeycloakService.APPLICATION_ROLE_PREFIX.length()))
            .collect(Collectors.toList());
    }
}
```

### 2. User Registration

#### Automatic User Creation
```java
@Service
public class KeycloakRegistrationService {
    @Inject
    private KeycloakService keycloakService;

    public ExtUser createUserFromKeycloak(KeycloakAccessData accessData) {
        try {
            // Check if user already exists
            ExtUser existingUser = findUserByKeycloakId(accessData.getSubject());
            if (existingUser != null) {
                return updateExistingUser(existingUser, accessData);
            }

            // Create new user
            ExtUser newUser = metadata.create(ExtUser.class);
            newUser.setLogin(accessData.getPreferredUsername());
            newUser.setEmail(accessData.getEmail());
            newUser.setName(accessData.getName());
            newUser.setKeycloakId(accessData.getSubject());
            newUser.setExternalAuth(true);
            newUser.setActive(true);

            // Set default organization
            newUser.setOrganization(getDefaultOrganization());

            // Assign default roles
            assignDefaultRoles(newUser);

            // Save user
            return dataManager.commit(newUser);

        } catch (Exception e) {
            log.error("Failed to create user from Keycloak data: {}", e.getMessage());
            throw new ServiceException("User creation failed", e);
        }
    }
}
```

## Configuration

### 1. Keycloak Connection Settings
```properties
# Keycloak Configuration in app.properties
keycloak.enabled = true
keycloak.serverUrl = https://keycloak.yourdomain.com/auth
keycloak.realm = wfmarchive
keycloak.clientId = wfmarchive-app
keycloak.clientSecret = ${KEYCLOAK_CLIENT_SECRET}

# SSL Configuration
keycloak.ssl.required = external
keycloak.ssl.truststore = ${KEYCLOAK_TRUSTSTORE}
keycloak.ssl.truststorePassword = ${KEYCLOAK_TRUSTSTORE_PASSWORD}

# User synchronization
keycloak.sync.enabled = true
keycloak.sync.schedule = 0 0 2 * * ?  # Daily at 2 AM
keycloak.sync.batchSize = 100
keycloak.sync.groupName = wfmarchive-users

# Token settings
keycloak.token.accessTokenLifespan = 3600
keycloak.token.refreshTokenLifespan = 7200
```

### 2. Realm Configuration

#### Realm Settings
```json
{
  "realm": "wfmarchive",
  "enabled": true,
  "sslRequired": "external",
  "registrationAllowed": false,
  "loginWithEmailAllowed": true,
  "duplicateEmailsAllowed": false,
  "resetPasswordAllowed": true,
  "editUsernameAllowed": false,
  "bruteForceProtected": true,
  "maxFailureWaitSeconds": 900,
  "accessTokenLifespan": 3600,
  "refreshTokenMaxReuse": 0
}
```

#### Client Configuration
```json
{
  "clientId": "wfmarchive-app",
  "enabled": true,
  "clientAuthenticatorType": "client-secret",
  "secret": "your-client-secret",
  "redirectUris": [
    "http://localhost:8080/oauth2/callback",
    "https://wfmarchive.yourdomain.com/oauth2/callback"
  ],
  "webOrigins": ["+"],
  "protocol": "openid-connect",
  "standardFlowEnabled": true,
  "implicitFlowEnabled": false,
  "directAccessGrantsEnabled": true,
  "serviceAccountsEnabled": true,
  "publicClient": false
}
```

### 3. Role Mapping

#### Application Roles
```
ARC.ROLE.ADMIN              -> Full system access
ARC.ROLE.DOCUMENT_MANAGER    -> Document management
ARC.ROLE.DOCUMENT_EDITOR     -> Document editing
ARC.ROLE.DOCUMENT_VIEWER     -> Read-only access
ARC.ROLE.API_USER           -> API access
ARC.ROLE.WORKFLOW_ADMIN     -> Workflow management
```

#### Group Mapping
```json
{
  "groups": [
    {
      "name": "wfmarchive-admins",
      "realmRoles": ["ARC.ROLE.ADMIN"]
    },
    {
      "name": "wfmarchive-users",
      "realmRoles": ["ARC.ROLE.DOCUMENT_VIEWER"]
    },
    {
      "name": "wfmarchive-editors",
      "realmRoles": ["ARC.ROLE.DOCUMENT_EDITOR"]
    }
  ]
}
```

## Security Integration

### 1. CUBA Platform Integration
```java
@Service
public class KeycloakAuthenticationProvider implements AuthenticationProvider {
    @Inject
    private KeycloakService keycloakService;

    @Override
    public Authentication authenticate(Authentication authentication) {
        String token = (String) authentication.getCredentials();

        try {
            // Validate token with Keycloak
            KeycloakToken keycloakToken = parseToken(token);
            KeycloakAccessData accessData = keycloakService.getAccessData(keycloakToken);

            // Find or create user
            ExtUser user = findOrCreateUser(accessData);

            // Create CUBA authentication
            return new CubaAuthentication(user);

        } catch (Exception e) {
            throw new BadCredentialsException("Invalid Keycloak token", e);
        }
    }
}
```

### 2. REST API Security
```java
@Component
public class KeycloakTokenValidator {
    @Inject
    private KeycloakService keycloakService;

    public boolean validateApiToken(String token) {
        try {
            KeycloakToken keycloakToken = new KeycloakToken();
            keycloakToken.setAccessToken(token);

            KeycloakAccessData accessData = keycloakService.getAccessData(keycloakToken);

            // Check if token has API access
            return accessData.getResourceAccess().containsKey("wfmarchive-api");

        } catch (Exception e) {
            return false;
        }
    }
}
```

## Error Handling

### 1. Authentication Errors
```java
public class KeycloakExceptionHandler {

    public void handleKeycloakException(Exception e) {
        if (e instanceof HttpClientErrorException) {
            HttpClientErrorException httpError = (HttpClientErrorException) e;

            switch (httpError.getStatusCode()) {
                case UNAUTHORIZED:
                    log.warn("Keycloak authentication failed: Invalid credentials");
                    throw new AuthenticationException("Invalid credentials");

                case FORBIDDEN:
                    log.warn("Keycloak access denied: Insufficient permissions");
                    throw new AccessDeniedException("Access denied");

                case NOT_FOUND:
                    log.error("Keycloak realm or client not found");
                    throw new ConfigurationException("Keycloak configuration error");

                default:
                    log.error("Keycloak HTTP error: {}", httpError.getMessage());
                    throw new ServiceException("Keycloak service error", e);
            }
        } else {
            log.error("Unexpected Keycloak error: {}", e.getMessage());
            throw new ServiceException("Authentication service error", e);
        }
    }
}
```

### 2. Token Handling Errors
```java
public class TokenExceptionHandler {

    public void handleTokenError(String operation, Exception e) {
        if (e instanceof JsonProcessingException) {
            log.error("Failed to parse Keycloak token during {}: {}", operation, e.getMessage());
            throw new AuthenticationException("Invalid token format");
        } else if (e instanceof IllegalArgumentException) {
            log.warn("Invalid token provided for {}: {}", operation, e.getMessage());
            throw new AuthenticationException("Invalid token");
        } else {
            log.error("Token processing failed during {}: {}", operation, e.getMessage());
            throw new ServiceException("Token processing error", e);
        }
    }
}
```

## Monitoring and Logging

### 1. Authentication Metrics
```java
@Component
public class KeycloakMetrics {
    private final Counter loginAttempts;
    private final Counter loginSuccesses;
    private final Counter loginFailures;
    private final Timer tokenValidationTime;

    public KeycloakMetrics(MeterRegistry meterRegistry) {
        this.loginAttempts = Counter.builder("keycloak.login.attempts")
            .description("Total login attempts")
            .register(meterRegistry);

        this.loginSuccesses = Counter.builder("keycloak.login.success")
            .description("Successful logins")
            .register(meterRegistry);

        this.loginFailures = Counter.builder("keycloak.login.failure")
            .description("Failed logins")
            .register(meterRegistry);

        this.tokenValidationTime = Timer.builder("keycloak.token.validation")
            .description("Token validation time")
            .register(meterRegistry);
    }

    public void recordLoginAttempt() {
        loginAttempts.increment();
    }

    public void recordLoginSuccess() {
        loginSuccesses.increment();
    }

    public void recordLoginFailure() {
        loginFailures.increment();
    }
}
```

### 2. Audit Logging
```java
@Service
public class KeycloakAuditService {

    public void logAuthenticationEvent(String event, String userId, String details) {
        Map<String, Object> auditData = new HashMap<>();
        auditData.put("event", event);
        auditData.put("userId", userId);
        auditData.put("timestamp", new Date());
        auditData.put("details", details);
        auditData.put("source", "Keycloak");

        // Log to audit system
        auditLogger.info("Authentication event: {}", auditData);

        // Store in database if required
        storeAuditEvent(auditData);
    }
}
```

## Best Practices

### 1. Token Management
- Use short-lived access tokens (15-60 minutes)
- Implement token refresh mechanism
- Store refresh tokens securely
- Validate tokens on every request

### 2. User Synchronization
- Schedule regular sync jobs
- Handle sync failures gracefully
- Monitor sync performance
- Implement incremental sync when possible

### 3. Error Handling
- Provide meaningful error messages
- Log security events for auditing
- Implement circuit breaker for Keycloak calls
- Have fallback authentication mechanism

### 4. Security
- Use HTTPS for all Keycloak communication
- Validate SSL certificates
- Implement proper session management
- Regular security audits

## Troubleshooting

### Common Issues

1. **Connection Refused**
   - Check Keycloak server status
   - Verify network connectivity
   - Confirm server URL and port

2. **Invalid Client**
   - Verify client configuration in Keycloak
   - Check client ID and secret
   - Confirm redirect URIs

3. **Token Validation Failures**
   - Check token expiration
   - Verify token signature
   - Confirm realm and client settings

4. **User Sync Issues**
   - Check service account permissions
   - Verify group mappings
   - Monitor batch sizes and timeouts

## Next Steps

- Review [Integration Services](./integration-services.md) for external system connectivity
- Check [Workflow Service](./workflow-service.md) for process automation
- Explore [Archive Service](./archive-service.md) for complete document management
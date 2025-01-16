package dk.bpas.wfmarchive.service;

import com.haulmont.addon.sdbmt.entity.Tenant;
import com.haulmont.cuba.core.global.DataManager;
import dk.bpas.wfmarchive.config.KeycloakConfig;
import dk.bpas.wfmarchive.entity.Database;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import javax.inject.Inject;
import java.util.List;
import java.util.Map;

/**
 * This service bean handles synchronization of Keycloak users for different tenants and databases
 * in a CUBA platform application.
 */
@Service(KeycloakAgentSyncService.NAME)
public class KeycloakAgentSyncServiceBean implements KeycloakAgentSyncService {

    @Inject
    private DataManager dataManager;
    @Inject
    private KeycloakService keycloakService;
    @Inject
    private KeycloakUserService userService;  // A service to handle syncing users in CUBA

    private static final Logger log = LoggerFactory.getLogger(KeycloakAgentSyncServiceBean.class);
    @Inject
    private KeycloakConfig keycloakConfig;


    @Override
    public String syncAllTenants() {
        String token;
        try {
            token = keycloakService.getAccessToken(
                    keycloakConfig.getKeycloakRealm(),
                    keycloakConfig.getKeycloakClientId(),
                    keycloakConfig.getKeycloakClientSecret()
            );
            return this.syncAllTenants(token);
        } catch (Exception e) {
            // Log the exception and return a meaningful message or throw a custom exception
            log.error("Error syncing tenants", e);
            return "Error syncing tenants: " + e.getMessage();
        }

    }

    /**
     * Synchronizes Keycloak users for all tenants and their associated databases.
     *
     * @param accessToken the access token used for authentication in Keycloak.
     * @return a summary message indicating the number of tenants and databases that were processed.
     */
    @Override
    public String syncAllTenants(String accessToken) {
        int nTenants = 0;
        int nDatabases = 0;
        int nUsers = 0;

        // Loop through all tenants
        List<Tenant> tenantList = dataManager.load(Tenant.class)
                .query("select e from cubasdbmt$Tenant e")
                .list();
        for (Tenant tenant : tenantList) {
            // Loop through all databases for the current tenant
            List<Database> databaseList = dataManager.load(Database.class)
                    .query("select e from wfmarchive_Database e where e.tenantId = :tenant")
                    .parameter("tenant", tenant.getTenantId())
                    .list();
            for (Database database : databaseList) {
                Boolean isKeycloakEnabled = database.getIsKeycloakEnabled();
                if (Boolean.TRUE.equals(isKeycloakEnabled)) {
                    log.info("Syncing users for tenant: {}, database: {}", tenant.getName(), database.getName());
                    try {
                        // Sync users for the current tenant and database
                        int userCount = syncKeycloakUsers(tenant, database, accessToken);
                        nUsers += userCount;
                        nDatabases++;
                    } catch (Exception e) {
                        String errorMessage = String.format("Error syncing users for tenant: %s, database: %s. Error: %s",
                                tenant.getName(), database.getName(), e.getMessage());
                        log.error(errorMessage, e);
                        throw new RuntimeException(errorMessage, e);
                    }
                } else if (Boolean.FALSE.equals(isKeycloakEnabled)) {
                    log.info("Keycloak is not enabled for tenant: {}, database: {}", tenant.getName(), database.getName());
                } else {
                    log.warn("Keycloak enable status is unknown for tenant: {}, database: {}", tenant.getName(), database.getName());
                }
            }
            nTenants++;
        }

        return String.format("Synced Keycloak users for %d tenants with %d databases and %d users", nTenants, nDatabases, nUsers);
    }

    /**
     * Synchronizes users from Keycloak for a specific tenant and database.
     *
     * @param tenant      the tenant for whom to sync users.
     * @param database    the database associated with the tenant.
     * @param accessToken the access token used for authentication in Keycloak.
     * @return the number of users processed.
     * @throws Exception if an error occurs during synchronization.
     */
    private int syncKeycloakUsers(Tenant tenant, Database database, String accessToken) throws Exception {
        int first = 0;
        int max = 1000;  // Adjust the batch size as needed
        boolean moreUsers = true;
        int userCount = 0;

        while (moreUsers) {
            // Fetch a batch of users from Keycloak
            log.info("Fetching batch of users. Start index: {}, Batch size: {}", first, max);
            List<KeycloakService.KeycloakUser> keycloakUsers = keycloakService.fetchKeycloakUsers(
                    keycloakConfig.getKeycloakRealm(),
                    database.getName(),
                    accessToken,
                    first,
                    max
            );
            // If no users are returned, stop the loop
            if (keycloakUsers.isEmpty()) {
                log.info("No more users found.");
                moreUsers = false;
            } else {
                // Sync each user in the batch
                for (KeycloakService.KeycloakUser keycloakUser : keycloakUsers) {
                    // Check if the user's attributes contain "ARC" in the "applications" list
                    Map<String, List<String>> attributes = keycloakUser.getAttributes();
                    if (attributes != null) {
                        List<String> applications = attributes.get("applications");
                        if (applications != null && applications.get(0).contains("ARC")) {
                            userService.syncUserToCuba(keycloakUser, tenant, database);
                            userCount++;
                        } else {
                            // Delete the user, as the user has no longer access to the application
                            userService.deleteCubaUser(keycloakUser.getId());
                        }

                    }
                }
                // Move to the next batch
                first += max;
                // Log the completion of the current batch
                log.info("Processed batch. Next start index: {}", first);
            }
        }
        log.info("Completed syncing users for tenant: {}, database: {}", tenant.getName(), database.getName());
        return userCount;
    }

}


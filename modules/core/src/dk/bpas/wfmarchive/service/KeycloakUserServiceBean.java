package dk.bpas.wfmarchive.service;

import com.haulmont.addon.sdbmt.entity.Tenant;
import com.haulmont.cuba.core.global.CommitContext;
import com.haulmont.cuba.core.global.DataManager;
import com.haulmont.cuba.core.global.LoadContext;
import com.haulmont.cuba.security.entity.Group;
import com.haulmont.cuba.security.entity.Role;
import com.haulmont.cuba.security.entity.UserRole;
import com.haulmont.cuba.security.role.RoleDefinition;
import com.haulmont.cuba.security.role.RolesService;
import dk.bpas.wfmarchive.entity.Database;
import dk.bpas.wfmarchive.entity.ExtUser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import javax.inject.Inject;
import java.util.*;
import java.util.stream.Collectors;

/**
 * A service bean to synchronize user information from Keycloak to the Cuba platform.
 * <p>
 * This service handles the creation and updating of user records in Cuba based on the data received from Keycloak.
 * It also manages the assignment of roles to users, ensuring that the roles in Cuba align with those defined in Keycloak.
 */
@Service(KeycloakUserService.NAME)
public class KeycloakUserServiceBean implements KeycloakUserService {

    public static final String APPLICATION_ROLE_PREFIX = "ARC.ROLE.";
    @Inject
    private RolesService rolesService;
    @Inject
    private DataManager dataManager;

    private static final Logger log = LoggerFactory.getLogger(KeycloakUserServiceBean.class);
    @Inject
    private KeycloakService keycloakService;

    /**
     * Synchronizes a Keycloak user to the Cuba platform.
     *
     * @param keycloakUser the user data from Keycloak to be synchronized
     * @param tenant       the tenant information, relevant for multi-tenancy considerations
     * @param database     the database instance used for any additional queries or updates
     */
    @Override
    public void syncUserToCuba(KeycloakService.KeycloakUser keycloakUser, Tenant tenant, Database database) {
        try {
            // Create a new CommitContext for this user
            CommitContext userCommitContext = new CommitContext();

            // Load the user using the specified view
            LoadContext<ExtUser> loadContext = LoadContext.create(ExtUser.class)
                    .setQuery(LoadContext.createQuery("select e from wfmarchive_ExtUser e where e.keycloakId = :keycloakId")
                            .setParameter("keycloakId", keycloakUser.getId()))
                    .setView("extUser-view");

            // Check if the user already exists in Cuba
            ExtUser cubaUser = dataManager.load(loadContext);
            if (cubaUser != null) {
                // Update the existing user
                updateUser(cubaUser, keycloakUser, tenant, database, userCommitContext);
            } else {
                // Create a new user
                cubaUser = createNewUser(keycloakUser, tenant, database, userCommitContext);
                log.info("Created new user: {}", cubaUser.getLogin());
            }

            // Commit all changes for this user
            dataManager.commit(userCommitContext);

        } catch (Exception e) {
            log.error("Error occurred while syncing user to Cuba: {}", e.getMessage(), e);
            throw e; // rethrow the exception to trigger transaction rollback
        }
    }

    /**
     * Finds the user by their Keycloak ID in the Cuba platform.
     *
     * @param keycloakId the Keycloak ID of the user to find.
     * @return an Optional containing the user if found, or an empty Optional if not.
     */
    private Optional<ExtUser> findUserByKeycloakId(String keycloakId) {
        return dataManager.load(ExtUser.class)
                .query("select u from wfmarchive_ExtUser u where u.keycloakId = :keycloakId")
                .parameter("keycloakId", keycloakId)
                .optional();
    }

    /**
     * Deletes a Cuba user based on the provided Keycloak ID.
     *
     * @param keycloakId The Keycloak ID of the user to delete.
     */
    public void deleteCubaUser(String keycloakId) {
        try {
            // Find the user using the existing method
            Optional<ExtUser> optionalCubaUser = findUserByKeycloakId(keycloakId);

            if (optionalCubaUser.isPresent()) {
                ExtUser cubaUser = optionalCubaUser.get();

                // Prepare the commit context for deletion
                CommitContext commitContext = new CommitContext();

                // Remove associated UserRoles
                List<UserRole> userRoles = dataManager.load(UserRole.class)
                        .query("select ur from sec$UserRole ur where ur.user.id = :userId")
                        .parameter("userId", cubaUser.getId())
                        .list();
                for (UserRole userRole : userRoles) {
                    commitContext.addInstanceToRemove(userRole);
                }

                // Add the user to the commit context for removal
                commitContext.addInstanceToRemove(cubaUser);

                // Commit the changes
                dataManager.commit(commitContext);

                log.info("Deleted user with Keycloak ID: {}", keycloakId);
            } else {
                log.warn("No user found with Keycloak ID: {}", keycloakId);
            }
        } catch (Exception e) {
            log.error("Error occurred while deleting user with Keycloak ID {}: {}", keycloakId, e.getMessage(), e);
            throw e; // rethrow the exception to trigger transaction rollback
        }
    }


    /**
     * Updates an existing user in the Cuba platform with information from Keycloak.
     *
     * @param cubaUser     The Cuba User entity to be updated.
     * @param keycloakUser The Keycloak user data to update the Cuba user with.
     * @param tenant       The tenant information, relevant for multi-tenancy.
     * @param database     The database instance used for any additional queries or updates.
     */

    public void updateUser(ExtUser cubaUser, KeycloakService.KeycloakUser keycloakUser, Tenant tenant, Database database, CommitContext userCommitContext) {
        try {
            cubaUser.setFirstName(keycloakUser.getFirstName());
            cubaUser.setLastName(keycloakUser.getLastName());
            cubaUser.setEmail(keycloakUser.getEmail());
            cubaUser.setActive(keycloakUser.isEnabled());
            cubaUser.setDisabledDefaultRoles(false);
            cubaUser.setGroup(fetchTenantGroup(tenant.getTenantId()));
            cubaUser.setSysTenantId(tenant.getTenantId().toLowerCase());
            // Add the updated user to the commit context
            userCommitContext.addInstanceToCommit(cubaUser);
            // Sync roles (assuming roles are already mapped in Cuba)
            syncUserRoles(cubaUser, keycloakUser, tenant, database, userCommitContext);
            log.info("Updated existing user: {}", cubaUser.getLogin());
        } catch (Exception e) {
            log.error("Error occurred while updating user: {}", e.getMessage(), e);
            throw e; // rethrow the exception to trigger transaction rollback
        }
    }

    /**
     * Create a new user in the Cuba platform.
     *
     * @param keycloakUser the Keycloak user data used to create the new Cuba user
     * @param tenant       the tenant information, relevant for multi-tenancy
     * @param database     the database instance used for any additional queries or updates
     * @return the newly created Cuba user
     */

    public ExtUser createNewUser(KeycloakService.KeycloakUser keycloakUser, Tenant tenant, Database database, CommitContext userCommitContext) {
        ExtUser cubaUser = dataManager.create(ExtUser.class);
        try {
            cubaUser.setLogin(keycloakUser.getId());
            cubaUser.setFirstName(keycloakUser.getFirstName());
            cubaUser.setLastName(keycloakUser.getLastName());
            cubaUser.setEmail(keycloakUser.getEmail());
            cubaUser.setActive(keycloakUser.isEnabled());
            cubaUser.setDisabledDefaultRoles(false);
            cubaUser.setKeycloakId(keycloakUser.getId());
            cubaUser.setGroup(fetchTenantGroup(tenant.getTenantId()));
            cubaUser.setTenantId(tenant.getTenantId().toLowerCase());
            // Add the new user to the commit context
            userCommitContext.addInstanceToCommit(cubaUser);
            // Sync roles for the new user
            syncUserRoles(cubaUser, keycloakUser, tenant, database, userCommitContext);
        } catch (Exception e) {
            log.error("Error occurred while creating new user: {}", e.getMessage(), e);
            throw e; // rethrow the exception to trigger transaction rollback
        }
        return cubaUser;
    }

    /**
     * Syncs roles between Keycloak and Cuba users.
     *
     * @param cubaUser     the user in the Cuba platform to whom the roles should be assigned
     * @param keycloakUser the user in Keycloak containing role information
     * @param tenant       tenant information, relevant for multi-tenancy considerations
     * @param database     the database instance used for any additional queries or updates
     */

    public void syncUserRoles(ExtUser cubaUser, KeycloakService.KeycloakUser keycloakUser, Tenant tenant, Database database, CommitContext userCommitContext) {
        try {
            List<String> keycloakRoles = keycloakUser.getAttributes().get("roles"); // Or from a role-fetching service
            if (keycloakRoles == null) {
                keycloakRoles = new ArrayList<>();
            }

            // Filter roles to only include those prefixed with "ARC.ROLE" immediately after reading
            keycloakRoles = keycloakRoles.stream()
                    .filter(role -> role.startsWith(APPLICATION_ROLE_PREFIX))
                    .collect(Collectors.toList());

            // Log the user name and each filtered role on a separate line
            for (String role : keycloakRoles) {
                log.info("Keycloak User: {}, Role attribute: {}", keycloakUser.getUsername(), role);
            }

            // If no roles exist after filtering, you may log additional information (if needed)
            if (keycloakRoles.isEmpty()) {
                log.info("Keycloak User: {}, No role attributes found with prefix '{}'", keycloakUser.getUsername(), APPLICATION_ROLE_PREFIX);
            }

            // Retrieve and parse roles from the 'archives' attribute, and prepend with needed values
            List<String> groupsRolesList = keycloakUser.getGroups();
            for (String group : keycloakRoles) {
                log.info("Keycloak User: {}, Group attribute: {}", keycloakUser.getUsername(), group);
            }
            if (groupsRolesList.isEmpty()) {
                log.info("Keycloak User: {}, No group attributes found with prefix '{}'", keycloakUser.getUsername(), APPLICATION_ROLE_PREFIX);
            }

            keycloakRoles.addAll(groupsRolesList);

            // Calculate the composite hash code for Keycloak roles
            // int keycloakRolesHash = calculateRolesHash(keycloakRoles);
            // If the user's current keycloakHash matches the new one, no update is needed
            //if (Objects.equals(cubaUser.getKeycloakHash(), keycloakRolesHash)) {
            //    log.info("Hash for roles to user {} has not changed - no update needed", cubaUser.getLogin());
            //    return;
            //}
            // Find current roles assigned to the user in CUBA
            List<UserRole> currentCubaRoles = cubaUser.getUserRoles();
            if (currentCubaRoles == null) {
                currentCubaRoles = new ArrayList<>();
            }

            // Assign roles from Keycloak data
            Set<String> rolesToAdd = new HashSet<>(keycloakRoles);
            Set<UserRole> rolesToRemove = new HashSet<>();

            // Get default roles to ensure they are not removed
            Set<String> defaultRoleNames = new HashSet<>();
            for (Role defaultRole : rolesService.getDefaultRoles()) {
                defaultRoleNames.add(defaultRole.getName());
            }

            // Determine roles to add or remove
            for (UserRole userRole : currentCubaRoles) {

                String roleName;
                if (userRole.getRole() == null) {
                    // These are the application defined roles
                    roleName = userRole.getRoleName();
                } else {
                    // These are the manually created roles
                    roleName = userRole.getRole().getName();
                }

                if (!rolesToAdd.contains(normalizeRoleName(roleName)) && !defaultRoleNames.contains(normalizeRoleName(roleName))) {
                    rolesToRemove.add(userRole);
                } else {
                    rolesToAdd.remove(roleName); // Already present role, no need to reassign
                }
            }
            // Add new roles to the commit context
            for (String roleName : rolesToAdd) {
                RoleDefinition roleDefinition = rolesService.getRoleDefinitionByName(roleName);
                if (roleDefinition != null) {
                    UserRole userRole = dataManager.create(UserRole.class);
                    userRole.setUser(cubaUser);
                    userRole.setRoleName(roleDefinition.getName());
                    // Add the new UserRole to the commit context
                    userCommitContext.addInstanceToCommit(userRole);
                    log.info("Assigned role {} to user {}", roleName, cubaUser.getLogin());
                } else if (findCubaRoleByName(roleName) != null) {
                    UserRole userRole = dataManager.create(UserRole.class);
                    userRole.setUser(cubaUser);
                    userRole.setRole(findCubaRoleByName(roleName));
                    // Add the new UserRole to the commit context
                    userCommitContext.addInstanceToCommit(userRole);
                    log.info("Assigned role {} to user {}", roleName, cubaUser.getLogin());
                }
            }

            // Remove roles by adding them to the commit context for removal
            for (UserRole userRole : rolesToRemove) {
                userCommitContext.addInstanceToRemove(userRole);
                log.info("Removed role {} from user {}", userRole.getRoleName(), cubaUser.getLogin());
            }

            // Update user's keycloakHash and add to commit context
            // cubaUser.setKeycloakHash(keycloakRolesHash);
            userCommitContext.addInstanceToCommit(cubaUser);

            log.info("Updated keycloakHash for user {}", cubaUser.getLogin());
        } catch (Exception e) {
            log.error("Error occurred while syncing user roles: {}", e.getMessage(), e);
            throw e; // rethrow the exception to trigger transaction rollback
        }
    }

    /**
     * Finds a role in Cuba by its name.
     *
     * @param roleName the name of the role to be searched.
     * @return the role if found, otherwise null.
     */
    private Role findCubaRoleByName(String roleName) {
        return dataManager.load(Role.class)
                .query("select r from sec$Role r where r.name = :roleName")
                .parameter("roleName", roleName)
                .optional()
                .orElse(null);
    }

    /**
     * Checks if a user already has a specific role.
     *
     * @param cubaUser the user whose role is being checked
     * @param cubaRole the role to check for the user
     * @return true if the user has the specified role, otherwise false
     */
    private boolean userHasRole(ExtUser cubaUser, Role cubaRole) {
        return dataManager.load(UserRole.class)
                .query("select ur from sec$UserRole ur where ur.user = :user and ur.role = :role")
                .parameter("user", cubaUser)
                .parameter("role", cubaRole)
                .optional()
                .isPresent();
    }

    /**
     * Calculate composite hash for a list of role names.
     *
     * @param roles List of role names
     * @return Composite hash code
     */
    private int calculateRolesHash(List<String> roles) {
        return roles.stream()
                .mapToInt(String::hashCode)
                .reduce(1, (a, b) -> 31 * a + b);
    }

    /**
     * Fetches the tenant group associated with the given tenant ID.
     *
     * @param tenantId the ID of the tenant whose group is to be fetched
     * @return the Group associated with the specified tenant ID
     * @throws RuntimeException if no group is found for the given tenant ID
     */
    private Group fetchTenantGroup(String tenantId) {
        List<Group> tenantGroup = dataManager.load(Group.class)
                .query("select g from sec$Group g where g.name = :tenantId")
                .parameter("tenantId", tenantId.toLowerCase().trim())
                .list();
        if (tenantGroup.isEmpty()) {
            throw new RuntimeException("Tenant group could not be found for tenant id: " + tenantId);
        }
        return tenantGroup.get(0);
    }

    // Normalize the roleName
    public static String normalizeRoleName(String roleName) {
        if (roleName.startsWith(APPLICATION_ROLE_PREFIX)) {
            return roleName.substring(APPLICATION_ROLE_PREFIX.length());
        }
        return roleName;
    }
}
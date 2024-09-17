package dk.bpas.wfmarchive.service;

import com.haulmont.cuba.core.global.CommitContext;
import com.haulmont.cuba.core.global.Configuration;
import com.haulmont.cuba.core.global.DataManager;
import com.haulmont.cuba.security.entity.Group;
import com.haulmont.cuba.security.entity.Role;
import com.haulmont.cuba.security.entity.User;
import com.haulmont.cuba.security.entity.UserRole;
import com.haulmont.cuba.security.role.RoleDefinition;
import com.haulmont.cuba.security.role.RolesService;
import dk.bpas.wfmarchive.config.KeycloakConfig;
import dk.bpas.wfmarchive.entity.ExtUser;
import org.slf4j.Logger;
import org.springframework.stereotype.Service;

import javax.inject.Inject;
import java.util.ArrayList;
import java.util.List;

@Service(KeycloakRegistrationService.NAME)
public class KeycloakRegistrationServiceBean implements KeycloakRegistrationService {

    @Inject
    private Configuration configuration;
    @Inject
    private DataManager dataManager;
    @Inject
    private RolesService rolesService;
    @Inject
    private KeycloakConfig keycloakConfig;

    @Inject
    private Logger log;

    @Inject
    private ApplicationRolesService applicationRolesService;

    @Override
    public User findOrRegisterUser(KeycloakService.KeycloakAccessData userData) {
        String keycloakId = userData.getSub();
        ExtUser existingUser = dataManager.load(ExtUser.class)
                .query("select u from wfmarchive_ExtUser u where u.keycloakId = :keycloakId")
                .parameter("keycloakId", keycloakId)
                .view("extUser-view")
                .optional()
                .orElse(null);

        if (existingUser != null) {
            // The user already exists
            assignRolesAndCommit(existingUser, userData, true);
            return existingUser;
        } else {
            // The user does not exist
            return createAndRegisterNewUser(userData);
        }
    }

    private User createAndRegisterNewUser(KeycloakService.KeycloakAccessData userData) {
        String keycloakId = userData.getSub();
        String email = userData.getEmail();

        ExtUser user = dataManager.create(ExtUser.class);
        user.setLogin(userData.getPreferred_username() + "-" + keycloakId);
        user.setName(userData.getName());
        user.setGroup(fetchTenantGroup(userData.getTenantId()));
        user.setSysTenantId(userData.getTenantId().toLowerCase());
        user.setActive(true);
        user.setEmail(email);
        user.setKeycloakId(keycloakId);

        assignRolesAndCommit(user, userData, false);
        return user;
    }

    private void assignRolesAndCommit(ExtUser user, KeycloakService.KeycloakAccessData userData, boolean isExistingUser) {
        List<UserRole> userRoleList = getKeycloakUserRoleList(user, userData);
        userRoleList.addAll(getFreshInternalArchiveRolesList(user, userData));
        userRoleList.addAll(getArchiveRoleFromAttributeList(user, userData));

        // dataManager.

        CommitContext context = new CommitContext();

        // Calculate hash of current roles
        int currentHash = calculateRolesHashCode(userRoleList);

        if (user.getKeycloakHash() == null || user.getKeycloakHash() != currentHash) {
            // Roles have changed. Store the new hash
            user.setKeycloakHash(currentHash);

            // If it's an existing user, remove the old roles.
            if (isExistingUser) {
                context.setRemoveInstances(user.getUserRoles());
            }

            context.setCommitInstances(userRoleList);
            context.addInstanceToCommit(user);
            dataManager.commit(context);

        }


    }

    public int calculateRolesHashCode(List<UserRole> userRoleList) {
        int result = 1;
        for (UserRole role : userRoleList) {
            result = 31 * result + (role.getRoleName() == null ? 0 : role.getRoleName().hashCode());
        }
        return result;
    }

    private List<UserRole> getKeycloakUserRoleList(User user, KeycloakService.KeycloakAccessData userData) {
        List<UserRole> roles = new ArrayList<>();

        if (userData != null && userData.getRealmAccess() != null) {
            for (String roleName : userData.getRealmAccess().getRoles()) {
                if (roleName != null) {
                    RoleDefinition roleDefinition = rolesService.getRoleDefinitionByName(roleName);

                    if (roleDefinition != null) {
                        UserRole userRole = dataManager.create(UserRole.class);
                        userRole.setRoleName(roleDefinition.getName());
                        userRole.setUser(user);

                        roles.add(userRole);
                    } else {
                        log.warn("User - {} : Role definition not found for keycloak role - {}", user.getLogin(), roleName);
                    }
                }
            }
        }

        return roles;
    }

    private List<UserRole> getFreshInternalArchiveRolesList(User user, KeycloakService.KeycloakAccessData userData) {
        List<UserRole> roles = new ArrayList<>();

        if (userData != null && userData.getRoles() != null && !userData.getRoles().isEmpty()) {
            String[] rolesArray = userData.getRoles().split(";");
            for (String roleName : rolesArray) {
                if (roleName != null && roleName.startsWith("ARC.ROLE.")) {
                    roleName = roleName.replace("ARC.ROLE.", "");

                    RoleDefinition roleDefinition = rolesService.getRoleDefinitionByName(roleName);

                    if (roleDefinition != null) {
                        UserRole userRole = dataManager.create(UserRole.class);
                        userRole.setRoleName(roleDefinition.getName());
                        userRole.setUser(user);

                        roles.add(userRole);
                    } else {
                        log.warn("User - {} : Role definition not found for application role - {}", user.getLogin(), roleName);
                    }
                }
            }
        }

        return roles;
    }

    private List<UserRole> getArchiveRoleFromAttributeList(User user, KeycloakService.KeycloakAccessData userData) {
        List<UserRole> roles = new ArrayList<>();

        if (userData != null && userData.getArchives() != null && !userData.getArchives().isEmpty()) {
            String tenantId = userData.getTenantId();
            String[] archives = userData.getArchives().split(";");

            for (String archive : archives) {
                String roleName = tenantId.trim() + "_" + archive.trim() + "_access";
                Role role = applicationRolesService.getApplicationRole(roleName);

                if (role != null) {
                    UserRole userRole = dataManager.create(UserRole.class);
                    userRole.setRole(role);
                    userRole.setUser(user);

                    roles.add(userRole);
                } else {
                    log.warn("User - {} : Role definition not found for archive role - {}", user.getLogin(), roleName);
                }
            }
        }

        return roles;
    }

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
}
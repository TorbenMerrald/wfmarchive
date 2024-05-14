package dk.bpas.wfmarchive.service;

import com.haulmont.cuba.core.global.CommitContext;
import com.haulmont.cuba.core.global.Configuration;
import com.haulmont.cuba.core.global.DataManager;
import com.haulmont.cuba.security.entity.Group;
import com.haulmont.cuba.security.entity.User;
import com.haulmont.cuba.security.entity.UserRole;
import com.haulmont.cuba.security.role.RoleDefinition;
import com.haulmont.cuba.security.role.RolesService;
import dk.bpas.wfmarchive.config.KeycloakConfig;
import dk.bpas.wfmarchive.entity.ExtUser;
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

            CommitContext context = new CommitContext();
            // Remove existing roles
            context.setRemoveInstances(existingUser.getUserRoles());
            existingUser.setDisabledDefaultRoles(false);
            // Update to current roles
            List<UserRole> userRoleList = getNewUserRoleList(existingUser, userData);
            context.setCommitInstances(userRoleList);
            dataManager.commit(context);
            return dataManager.reload(existingUser, "extUser-view");

        } else {

            // The user does not exist

            String email = userData.getEmail();

            ExtUser user = dataManager.create(ExtUser.class);
            user.setLogin(userData.getPreferred_username());
            user.setName(userData.getName());
            user.setGroup(getTenantGroup(userData.getTenantId()));
            user.setSysTenantId(userData.getTenantId().toLowerCase());
            user.setActive(true);
            user.setEmail(email);
            user.setKeycloakId(keycloakId);
            user.setDisabledDefaultRoles(false);

            List<UserRole> userRoleList = getNewUserRoleList(user, userData);

            CommitContext context = new CommitContext();
            context.setCommitInstances(userRoleList);
            context.addInstanceToCommit(user);

            return dataManager.commit(context).get(user);
        }


    }

    private List<UserRole> getNewUserRoleList(User user, KeycloakService.KeycloakAccessData userData) {
        List<UserRole> roles = new ArrayList<>();
        for (String roleName : userData.getRealmAccess().getRoles()) {

            // Remove ARC.ROLE prefix, and see if this role actually exists
            roleName = roleName.replace("ARC.ROLE", "");
            RoleDefinition roleDefinition = rolesService.getRoleDefinitionByName(roleName);

            if (roleDefinition != null) {
                UserRole userRole = dataManager.create(UserRole.class);
                userRole.setRoleName(roleDefinition.getName());
                userRole.setUser(user);

                roles.add(userRole);
            }
        }

        return roles;
    }

    private Group getTenantGroup(String tenantId) {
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
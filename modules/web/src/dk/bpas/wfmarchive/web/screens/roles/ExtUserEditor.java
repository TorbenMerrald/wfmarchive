package dk.bpas.wfmarchive.web.screens.roles;


import com.haulmont.addon.sdbmt.core.app.multitenancy.TenantProvider;
import com.haulmont.cuba.core.global.DataManager;
import com.haulmont.cuba.core.global.UserSessionSource;
import com.haulmont.cuba.gui.app.security.user.edit.UserEditor;
import com.haulmont.cuba.gui.screen.Subscribe;
import com.haulmont.cuba.security.app.UserSettingService;
import com.haulmont.cuba.security.entity.Role;
import com.haulmont.cuba.security.entity.UserRole;
import dk.bpas.wfmarchive.entity.Database;

import javax.inject.Inject;
import java.util.ArrayList;
import java.util.List;

public class ExtUserEditor extends UserEditor {


    @Inject
    private UserSettingService userSettingService;
    @Inject
    private UserSessionSource userSessionSource;

    @Inject
    private TenantProvider tenantProvider;

    @Inject
    private DataManager dataManager;

    private boolean normalUser;
    private boolean tenantAdminUser;

    private boolean superAdminUser;

    @Subscribe
    public void onAfterShow(AfterShowEvent event) {
        List<UserRole> excludeRoles = new ArrayList<>();
        for (UserRole role : rolesDs.getItems()) {
            // some condition
            if (!isConditionApplied(role.getRole())) {
                excludeRoles.add(role);
            }
        }

    /*    excludeRoles.each {
            rolesDs.excludeItem(it);
        }*/
        excludeRoles.forEach(rolesDs::excludeItem);
    }

    protected boolean isConditionApplied(Role role) {
        return returnValid(role);
    }

    private String buildRolePrefix(String rolePrefix, String databaseName) {
        // Opbygger et rollepræfiks baseret på det givne rollepræfiks og databasenavnet
        return rolePrefix + "_" + databaseName.trim().toUpperCase();
    }

    private boolean isRoleValid(Role role, String rolePrefix, List<String> roleNames) {
        // Checker, om en given rolle er gældende baseret på roleNames samling og roleadgang til en database.
        for (String roleName : roleNames) {
            if (role.getName().equals(roleName) || role.getName().equals("LocalAdministrator")
                    || role.getName().equals("system-minimal") || role.getName().equals("DisplayFolder")
                    || role.getName().equals("HiddenFolder") || role.getName().equals("AddDocuments")
                    || role.getName().equals("DeleteDocuments"))
                return true;
        }
        String databaseName = userSettingService.loadSetting("database_name");
        List<Database> databaseList = dataManager.load(Database.class).list();

        for (Database database : databaseList) {
            if (role.getName().startsWith(buildRolePrefix(rolePrefix, database.getName())) &&
                    role.getName().endsWith("_access") ||
                    role.getName().equals(rolePrefix + "_TOTAL_access")) {
                return true;
            }
        }
        return false;
    }

    protected boolean returnValid(Role role) {
        // Returnerer om den givne rolle er gældende for den nuværende bruger
        String currentTenantId = tenantProvider.getCurrentUserTenantId();

        if (normalUser || tenantAdminUser) {
            ArrayList<String> roleList = new ArrayList<>();
            roleList.add("LocalAdministrator"); // adding LocalAdministrator to ArrayList
            roleList.add("system-minimal");
            roleList.add("DisplayFolder");
            roleList.add("HiddenFolder");
            roleList.add("AddDocuments");
            roleList.add("DeleteDocuments");
            return isRoleValid(role, currentTenantId.trim().toLowerCase(), roleList);
        } else if (superAdminUser) {
            // En super administrant skulle kunne se alle roller.
            // De burde også være i stand til at se alle brugere i alle lejemål.
            return true;
        } else {
            return true;
        }
    }
}


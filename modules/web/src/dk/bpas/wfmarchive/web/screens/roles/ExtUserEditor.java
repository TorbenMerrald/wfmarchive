package dk.bpas.wfmarchive.web.screens.roles;


import com.haulmont.addon.sdbmt.core.app.multitenancy.TenantProvider;
import com.haulmont.cuba.core.global.DataManager;
import com.haulmont.cuba.core.global.UserSessionSource;
import com.haulmont.cuba.gui.app.security.user.edit.UserEditor;
import com.haulmont.cuba.gui.screen.Subscribe;
import com.haulmont.cuba.security.app.UserSettingService;
import com.haulmont.cuba.security.entity.Role;
import com.haulmont.cuba.security.entity.UserRole;
import com.haulmont.cuba.security.global.UserSession;
import dk.bpas.wfmarchive.entity.Database;

import javax.inject.Inject;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class ExtUserEditor extends UserEditor {


    @Inject
    private UserSettingService userSettingService;
    @Inject
    private UserSessionSource userSessionSource;

    @Inject
    private TenantProvider tenantProvider;

    @Inject
    private DataManager dataManager;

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

    public boolean returnValid(Role role) {

        UserSession userSession = userSessionSource.getUserSession();
        boolean normalUser = !Objects.equals(tenantProvider.getCurrentUserTenantId(), TenantProvider.NO_TENANT) && !userSession.getRoles().contains("TenantAdministrator");
        boolean tenantAdminUser = !Objects.equals(tenantProvider.getCurrentUserTenantId(), TenantProvider.NO_TENANT) && userSession.getRoles().contains("TenantAdministrator");
        boolean superAdminUser = Objects.equals(tenantProvider.getCurrentUserTenantId(), TenantProvider.NO_TENANT);

        if (normalUser) {
            String databaseName = userSettingService.loadSetting("database_name");
            // All databases in the tenant
            List<Database> databaseList = dataManager.load(Database.class).list();
            // Skal kun kunne se rollerne: default_XXX_access, default_TOTAL_access, LocalAdministrator
            // Må ikke kun se en bruger med rollen: TenantAdministratordataManager
            for (Database database : databaseList) {
                //  if (database.getName().equals(databaseName)) {
                if (role.getName().equals(tenantProvider.getCurrentUserTenantId().trim().toLowerCase() + "_" + database.getName().trim().toUpperCase() + "_access") || role.getName().equals(tenantProvider.getCurrentUserTenantId() + "_TOTAL_access") || role.getName().equals("LocalAdministrator") || role.getName().equals("system-minimal") || role.getName().equals("DisplayFolder") || role.getName().equals("HiddenFolder")) {
                    return true;
                }
                //  }
            }
            return false;

        } else if (tenantAdminUser) {
            // Skal kun kunne se rollerne: system-minimal, bproc-process-admin, default_XXX_access, default_TOTAL_access, LocalAdministrator, TenantAdministrator
            // Må gerne kunne se alle brugerne i denne tenant
            return true;
        } else if (superAdminUser) {
            // Skal kunne se alle rollerne
            // Må gerne kunne se alle brugerne i alle tenants
            return true;
        } else {
            return false;
        }
    }
}


package dk.bpas.wfmarchive.web.screens.roles;

import com.haulmont.addon.sdbmt.core.app.multitenancy.TenantProvider;
import com.haulmont.cuba.core.global.AppBeans;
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

    protected UserSettingService userSettingService = AppBeans.get(UserSettingService.NAME);
    protected UserSessionSource userSessionSource = AppBeans.get(UserSessionSource.NAME);
    protected TenantProvider tenantProvider = AppBeans.get(TenantProvider.NAME);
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

        excludeRoles.forEach(rolesDs::excludeItem);
    }

    protected boolean isConditionApplied(Role role) {

        String databaseName = userSettingService.loadSetting("database_name");

        UserSession userSession = userSessionSource.getUserSession();
        boolean normalUser = !Objects.equals(tenantProvider.getCurrentUserTenantId(), TenantProvider.NO_TENANT) && !userSession.getRoles().contains("TenantAdministrator");
        boolean tenantAdminUser = !Objects.equals(tenantProvider.getCurrentUserTenantId(), TenantProvider.NO_TENANT) && userSession.getRoles().contains("TenantAdministrator");
        boolean superAdminUser = Objects.equals(tenantProvider.getCurrentUserTenantId(), TenantProvider.NO_TENANT);

        // All databases in the tenant
        List<Database> databaseList = dataManager.load(Database.class).list();

        if (normalUser) {
            // Skal kun kunne se rollerne: default_XXX_access, default_TOTAL_access, LocalAdministrator
            // Må ikke kun se en bruger med rollen: TenantAdministratordataManager
            for (Database database : databaseList) {
                if (database.getName().equals(databaseName)) {
                    if (role.getName().equals(tenantProvider.getCurrentUserTenantId() + "_" + database.getName() + "_access") || role.getName().equals(tenantProvider.getCurrentUserTenantId() + "_TOTAL_access") || role.getName().equals("LocalAdministrator")) {
                        return true;
                    }
                }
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


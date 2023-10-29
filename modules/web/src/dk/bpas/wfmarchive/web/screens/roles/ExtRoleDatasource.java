package dk.bpas.wfmarchive.web.screens.roles;

import com.haulmont.addon.sdbmt.core.app.multitenancy.TenantProvider;
import com.haulmont.cuba.core.global.AppBeans;
import com.haulmont.cuba.core.global.DataManager;
import com.haulmont.cuba.core.global.UserSessionSource;
import com.haulmont.cuba.gui.app.security.ds.RolesDatasource;
import com.haulmont.cuba.security.app.UserSettingService;
import com.haulmont.cuba.security.entity.Role;
import com.haulmont.cuba.security.global.UserSession;
import dk.bpas.wfmarchive.entity.Database;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

public class ExtRoleDatasource extends RolesDatasource {


    private final UserSettingService userSettingService = AppBeans.get(UserSettingService.NAME);

    private final UserSessionSource userSessionSource = AppBeans.get(UserSessionSource.NAME);

    private final TenantProvider tenantProvider = AppBeans.get(TenantProvider.NAME);


    private final DataManager dataManager = AppBeans.get(DataManager.NAME);

    private boolean normalUser;
    private boolean tenantAdminUser;

    private boolean superAdminUser;

    @Override
    protected List<Role> applyFilter(Collection<Role> entities, Map<String, Object> params) {

        UserSession userSession = userSessionSource.getUserSession();
        normalUser = !Objects.equals(tenantProvider.getCurrentUserTenantId(), TenantProvider.NO_TENANT) && !userSession.getRoles().contains("TenantAdministrator");
        tenantAdminUser = !Objects.equals(tenantProvider.getCurrentUserTenantId(), TenantProvider.NO_TENANT) && userSession.getRoles().contains("TenantAdministrator");
        superAdminUser = Objects.equals(tenantProvider.getCurrentUserTenantId(), TenantProvider.NO_TENANT);


        Collection<Role> filtered = entities.stream()
                .filter(this::isConditionApplied)
                .collect(Collectors.toList());

        return super.applyFilter(filtered, params);
    }

    protected boolean isConditionApplied(Role role) {
        return returnValid(role);
    }

    protected boolean returnValid(Role role) {


        if (normalUser) {

            String databaseName = userSettingService.loadSetting("database_name");

            // All databases in the tenant
            List<Database> databaseList = dataManager.load(Database.class).list();

            // Skal kun kunne se rollerne: default_XXX_access, default_TOTAL_access, LocalAdministrator
            // Må ikke kun se en bruger med rollen: TenantAdministratordataManager
            for (Database database : databaseList) {
                // if (database.getName().equals(databaseName)) {
                if (role.getName().equals(tenantProvider.getCurrentUserTenantId().trim().toLowerCase() + "_" + database.getName().trim().toUpperCase() + "_access") || role.getName().equals(tenantProvider.getCurrentUserTenantId() + "_TOTAL_access") || role.getName().equals("LocalAdministrator") || role.getName().equals("system-minimal") || role.getName().equals("DisplayFolder") || role.getName().equals("HiddenFolder")) {
                    return true;
                }
                // }
            }
            return false;

        } else if (tenantAdminUser) {
            // Skal kun kunne se rollerne: system-minimal, bproc-process-admin, default_XXX_access, default_TOTAL_access, LocalAdministrator, TenantAdministrator
            // Må gerne kunne se alle brugerne i denne tenant
            String databaseName = userSettingService.loadSetting("database_name");

            // All databases in the tenant
            List<Database> databaseList = dataManager.load(Database.class).list();

            // Skal kun kunne se rollerne: default_XXX_access, default_TOTAL_access, LocalAdministrator
            // Må ikke kun se en bruger med rollen: TenantAdministratordataManager
            for (Database database : databaseList) {
                // if (database.getName().equals(databaseName)) {
                if (role.getName().equals(tenantProvider.getCurrentUserTenantId().trim().toLowerCase() + "_" + database.getName().trim().toUpperCase() + "_access") || role.getName().equals(tenantProvider.getCurrentUserTenantId() + "_TOTAL_access") || role.getName().equals("LocalAdministrator") || role.getName().equals("system-minimal") || role.getName().equals("DisplayFolder") || role.getName().equals("HiddenFolder")) {
                    return true;
                }
                // }
            }
            return false;

        } else if (superAdminUser) {
            // Skal kunne se alle rollerne
            // Må gerne kunne se alle brugerne i alle tenants
            return true;
        } else {
            return true;
        }
    }

}

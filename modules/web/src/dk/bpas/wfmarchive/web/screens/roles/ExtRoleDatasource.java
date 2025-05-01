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

import java.util.*;
import java.util.stream.Collectors;

/**
 * ExtRoleDatasource is a class that extends the RolesDatasource class. It provides methods
 * for applying filters to a collection of Role entities based on certain conditions.
 * <p>
 * The class has the following dependencies:
 * - UserSettingService: used to retrieve user settings
 * - UserSessionSource: used to retrieve the current user session
 * - TenantProvider: used to retrieve information about the current tenant
 * - DataManager: used to access the data layer
 * <p>
 * The class has the following fields:
 * - normalUser: a boolean flag indicating if the user is a normal user
 * - tenantAdminUser: a boolean flag indicating if the user is a tenant administrator
 * - superAdminUser: a boolean flag indicating if the user is a super administrator
 * <p>
 * The class overrides the applyFilter method from the RolesDatasource class to apply additional
 * filtering logic. It provides a helper method isConditionApplied to check if a given Role entity
 * satisfies the filtering conditions.
 * <p>
 * The class also provides helper methods buildRolePrefix and isRoleValid to determine if a Role entity
 * is valid based on the provided rolePrefix and roleNames.
 * <p>
 * Example usage:
 * ExtRoleDatasource extRoleDatasource = new ExtRoleDatasource();
 * Map<String, Object> params = new HashMap<>();
 * List<Role> filteredRoles = extRoleDatasource.applyFilter(entities, params);
 */
public class ExtRoleDatasource extends RolesDatasource {


    private final UserSettingService userSettingService = AppBeans.get(UserSettingService.NAME);

    private final UserSessionSource userSessionSource = AppBeans.get(UserSessionSource.NAME);

    private final TenantProvider tenantProvider = AppBeans.get(TenantProvider.NAME);


    private final DataManager dataManager = AppBeans.get(DataManager.NAME);

    private boolean normalUser;
    private boolean tenantAdminUser;

    private boolean superAdminUser;

    @Override
    // Filtre brugen af roller baseret på forskellige brugerstatusser (almindelig bruger, tenant administrant og super administrant)
    protected List<Role> applyFilter(Collection<Role> entities, Map<String, Object> params) {
        UserSession userSession = userSessionSource.getUserSession();
        // Check om den nuværende bruger er en almindelig bruger
        normalUser = !Objects.equals(tenantProvider.getCurrentUserTenantId(), TenantProvider.NO_TENANT) && !userSession.getRoles().contains("TenantAdministrator");
        // Check om den nuværende bruger er en tenant administrant
        tenantAdminUser = !Objects.equals(tenantProvider.getCurrentUserTenantId(), TenantProvider.NO_TENANT) && userSession.getRoles().contains("TenantAdministrator");
        // Check om den nuværende bruger er en super administrant
        superAdminUser = Objects.equals(tenantProvider.getCurrentUserTenantId(), TenantProvider.NO_TENANT);

        // Filtre rollekollektionen baseret på de valide brugerroller
        Collection<Role> filtered = entities.stream()
                .filter(this::isConditionApplied)
                .collect(Collectors.toList());

        return super.applyFilter(filtered, params);
    }

    // Checker om en given rolle er gældende for den nuværende bruger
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
        // giv mulighed for at vise alle databaser i den tenant vi arbejder i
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

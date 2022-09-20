package dk.bpas.wfmarchive.web.screens


import com.haulmont.addon.sdbmt.core.app.multitenancy.TenantProvider
import com.haulmont.addon.sdbmt.entity.Tenant
import com.haulmont.cuba.core.global.DataManager
import com.haulmont.cuba.core.global.UserSessionSource
import com.haulmont.cuba.gui.Screens
import com.haulmont.cuba.gui.components.AbstractMainWindow
import com.haulmont.cuba.gui.components.LookupField
import com.haulmont.cuba.gui.components.mainwindow.SideMenu
import com.haulmont.cuba.security.app.UserSettingService
import com.haulmont.cuba.security.global.UserSession
import dk.bpas.wfmarchive.entity.Database
import dk.bpas.wfmarchive.service.DatabaseService
import groovy.util.logging.Slf4j
import org.apache.commons.lang3.StringUtils

import javax.inject.Inject

@Slf4j
class ExtAppMainWindow extends AbstractMainWindow {

    @Inject
    private SideMenu sideMenu


    @Inject
    private UserSessionSource userSessionSource

    @Inject
    private UserSettingService userSettingService

    @Inject
    private DatabaseService databaseService


    @Inject
    private LookupField standardDatabase

    @Inject
    private Screens screens

    @Inject
    TenantProvider tenantProvider
    @Inject
    LookupField<Tenant> standardTenant
    @Inject
    DataManager dataManager


    @Override
    void init(Map<String, Object> params) {
        super.init(params)

        standardTenant.clear()

        standardTenant.addValueChangeListener {event ->

            UserSession userSession = userSessionSource.getUserSession()

            //  sideMenu.getMenuItem("administration").visible = false

            if (event.value) {
                log.info("Tenant was changed to: ${event.value?.tenantId}")
                userSession.setAttribute(TenantProvider.TENANT_ID_ATTRIBUTE_NAME, StringUtils.isEmpty(event.value?.tenantId) ? TenantProvider.NO_TENANT : event.value?.tenantId)
                userSettingService.saveSetting(TenantProvider.TENANT_ID_ATTRIBUTE_NAME, event.value.tenantId.toString())

                def validDatabases = loadData() as List
                standardDatabase.setOptionsList(validDatabases)
                if (validDatabases) {
                    standardDatabase.setValue(validDatabases[0])
                } else {
                    standardDatabase.clear()
                }

                DisplayTenantUserMenus()

            } else {
                log.info("Tenant was changed to: ${TenantProvider.NO_TENANT}")
                userSession.setAttribute(TenantProvider.TENANT_ID_ATTRIBUTE_NAME, TenantProvider.NO_TENANT)
                userSettingService.saveSetting(TenantProvider.TENANT_ID_ATTRIBUTE_NAME, TenantProvider.NO_TENANT)

                DisplayAdminMenus()

            }


            screens.removeAll()
        }


        standardDatabase.addValueChangeListener {event ->

            Database currentDatabase = (Database) standardDatabase.getValue()
            if (currentDatabase) {
                userSessionSource.getUserSession().setAttribute("database_id", currentDatabase.id)
                userSessionSource.getUserSession().setAttribute("database_name", currentDatabase.name)
                userSettingService.saveSetting("database_id", currentDatabase.id.toString())
                userSettingService.saveSetting("database_name", currentDatabase.name)
            }

            screens.removeAll()

        }


        UserSession userSession = userSessionSource.getUserSession()


        def normalUser = tenantProvider.getCurrentUserTenantId() != TenantProvider.NO_TENANT && !userSession.getRoles().contains("TenantAdministrator")
        def tenantAdminUser = tenantProvider.getCurrentUserTenantId() != TenantProvider.NO_TENANT && userSession.getRoles().contains("TenantAdministrator")
        def superAdminUser = tenantProvider.getCurrentUserTenantId() == TenantProvider.NO_TENANT && userSession.getRoles().contains("system-full-access")

        if (tenantAdminUser) {

            DisplayTenantUserMenus()

            //   screens.removeAll()

        } else if (superAdminUser) {

            DisplayAdminMenus()

            String tenant_id = userSettingService.loadSetting(TenantProvider.TENANT_ID_ATTRIBUTE_NAME)

            if (tenant_id) {

                def tenantList = dataManager.load(Tenant.class).query('select e from cubasdbmt$Tenant e where e.tenantId=:tenantId')
                        .parameter("tenantId", tenant_id)
                        .list()

                if (tenantList) {
                    standardTenant.setValue(tenantList[0])
                } else {
                    standardTenant.setValue(null)
                    standardDatabase.visible = false
                }

            }
        } else {


            // Normal user
            standardTenant.enabled = false
            standardTenant.visible = false
            standardDatabase.visible = true


        }


        standardDatabase.setOptionsList(loadData() as List)

        sideMenu.requestFocus()

        String database_id = userSettingService.loadSetting("database_id")

        if (database_id) {
            Database lastDatabase = databaseService.getDatabase(UUID.fromString(database_id))
            if (lastDatabase) {
                standardDatabase.setValue(lastDatabase)
                userSessionSource.getUserSession().setAttribute("database_id", lastDatabase.id)

                userSettingService.saveSetting("database_id", lastDatabase.id.toString())
            } else {

                showNotification(getMessage("lastEnvironmentNotFound"), NotificationType.TRAY)

                lastDatabase = databaseService.getFirstDatabase()

                if (lastDatabase) {
                    standardDatabase.setValue(lastDatabase)
                    userSessionSource.getUserSession().setAttribute("database_id", lastDatabase.id)
                    userSessionSource.getUserSession().setAttribute("database_name", lastDatabase.name)
                    userSettingService.saveSetting("database_id", lastDatabase.id.toString())
                    userSettingService.saveSetting("database_name", lastDatabase.name)
                } else {
                    showNotification(getMessage("createEnvironment"), NotificationType.TRAY)
                }

            }
        } else {
            Database lastDatabase = databaseService.getFirstDatabase()

            if (lastDatabase) {
                standardDatabase.setValue(lastDatabase)
                userSessionSource.getUserSession().setAttribute("database_id", lastDatabase.id)
                userSessionSource.getUserSession().setAttribute("database_name", lastDatabase.name)
                userSettingService.saveSetting("database_id", lastDatabase.id.toString())
                userSettingService.saveSetting("database_name", lastDatabase.name)
            } else {
                showNotification(getMessage("createEnvironment"), NotificationType.TRAY)
            }
        }


    }

    private void DisplayTenantUserMenus() {
        sideMenu.getMenuItemNN("application-wfmarchive").visible = true
        sideMenu.getMenuItemNN("tenant-management").visible = false
        try {
            sideMenu.getMenuItemNN("bproc").visible = true
        } catch (RuntimeException ex) {
        }

        sideMenu.getMenuItemNN("configuration").visible = true
        sideMenu.getMenuItemNN("administration").visible = true

        standardTenant.enabled = false
        standardTenant.visible = false

        standardDatabase.visible = true
    }

    private void DisplayAdminMenus() {
        sideMenu.getMenuItemNN("application-wfmarchive").visible = false
        sideMenu.getMenuItemNN("tenant-management").visible = true
        sideMenu.getMenuItemNN("bproc").visible = false
        sideMenu.getMenuItemNN("configuration").visible = false
        sideMenu.getMenuItemNN("administration").visible = true

        standardDatabase.clear()
        standardDatabase.visible = false
    }


    def loadData() {
        return databaseService.getValidDatabases()
    }

}
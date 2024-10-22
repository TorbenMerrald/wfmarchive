package dk.bpas.wfmarchive.web.screens

import com.haulmont.addon.sdbmt.core.app.multitenancy.TenantProvider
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
    DataManager dataManager


    @Override
    void init(Map<String, Object> params) {
        super.init(params)

        userIndicator.setUserNameFormatter({value ->
            def name = value.getLogin()
            def lastColonIndex = name.lastIndexOf(":")
            def extractedValue = lastColonIndex != -1 ? name.substring(lastColonIndex + 1) : name
            return extractedValue
        })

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
        def superAdminUser = tenantProvider.getCurrentUserTenantId() == TenantProvider.NO_TENANT

        if (tenantAdminUser) {

            DisplayTenantAdminMenus()

            //   screens.removeAll()

        } else if (superAdminUser) {

            DisplaySuperAdminMenus()


        } else {


            // Normal user
            standardDatabase.visible = true


        }


        standardDatabase.setOptionsList(loadData() as List)

        sideMenu.requestFocus()

        String database_id = userSettingService.loadSetting("database_id")

        try {
            if (database_id) {
                Database lastDatabase = databaseService.getDatabase(UUID.fromString(database_id))
                if (lastDatabase) {
                    standardDatabase.setValue(lastDatabase)
                    userSessionSource.getUserSession().setAttribute("database_id", lastDatabase.id)

                    userSettingService.saveSetting("database_id", lastDatabase.id.toString())
                } else {

                    showNotification(getMessage("lastEnvironmentNotFound"), NotificationType.TRAY)

                    List<Database> validDatabases = databaseService.getValidDatabases() as List<Database>
                    lastDatabase = validDatabases.first()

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

                List<Database> validDatabases = databaseService.getValidDatabases() as List<Database>
                Database lastDatabase = validDatabases.first()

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


        } catch (RuntimeException rex) {
            log.warn(rex.message)
        }


    }

    private void DisplayTenantAdminMenus() {
        /*  sideMenu.getMenuItemNN("application-wfmarchive").visible = true
          sideMenu.getMenuItemNN("tenant-management").visible = false
          sideMenu.getMenuItemNN("bproc").visible = true
          sideMenu.getMenuItemNN("configuration").visible = true
          sideMenu.getMenuItemNN("administration").visible = true

          standardDatabase.visible = true*/
    }

    private void DisplaySuperAdminMenus() {

        try {
            sideMenu.getMenuItemNN("application-wfmarchive").visible = true
            sideMenu.getMenuItemNN("tenant-management").visible = true
            sideMenu.getMenuItemNN("bproc").visible = true
            sideMenu.getMenuItemNN("configuration").visible = true
            sideMenu.getMenuItemNN("administration").visible = true

            standardDatabase.visible = false
        } catch (Exception ex) {
            log.warn(ex.message)
        }
    }


    def loadData() {
        return databaseService.getValidDatabases()
    }

}
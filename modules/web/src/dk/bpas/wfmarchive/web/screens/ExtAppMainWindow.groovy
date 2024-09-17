package dk.bpas.wfmarchive.web.screens

import com.haulmont.addon.sdbmt.core.app.multitenancy.TenantProvider
import com.haulmont.chile.core.model.Session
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


        postLoad()

    }

    private void DisplayTenantAdminMenus() {
        /*  sideMenu.getMenuItemNN("application-wfmarchive").visible = true
          sideMenu.getMenuItemNN("tenant-management").visible = false
          sideMenu.getMenuItemNN("bproc").visible = true
          sideMenu.getMenuItemNN("configuration").visible = true
          sideMenu.getMenuItemNN("administration").visible = true

          standardDatabase.visible = true*/
    }

    void postLoad() {
        standardDatabase.setOptionsList(loadData() as List)
        sideMenu.requestFocus()
        handleDatabaseLoad()
    }

    void handleDatabaseLoad() {
        UUID databaseId = loadSavedDatabaseId()

        if (databaseId != null) {
            handleExistingDatabase(databaseId)
        } else {
            handleDatabaseMigration()
        }
    }

    UUID loadSavedDatabaseId() {
        String databaseIdString = userSettingService.loadSetting("database_id")
        try {
            return UUID.fromString(databaseIdString)
        } catch (IllegalArgumentException ex) {
            log.warn("Invalid UUID ${ex.message}")
        }
        return null
    }

    void handleExistingDatabase(UUID databaseId) {
        Database lastDatabase = retrieveDatabase(databaseId)

        if (lastDatabase != null) {
            setUserDatabase(lastDatabase)
        } else {
            showMissingDatabaseNotification()
            handleDatabaseMigration()
        }
    }

    Database retrieveDatabase(UUID databaseId) {
        try {
            return databaseService.getDatabase(databaseId)
        } catch (RuntimeException rex) {
            log.warn(rex.message)
        }
        return null
    }

    void setUserDatabase(Database db) {
        standardDatabase.setValue(db)
        saveUserDatabaseSettings(db)
    }

    void saveUserDatabaseSettings(Database db) {
        Session userSession = userSessionSource.getUserSession() as Session
        userSession.setAttribute("database_id", db.id)
        userSettingService.saveSetting("database_id", db.id.toString())

        if (db.name) {
            userSession.setAttribute("database_name", db.name)
            userSettingService.saveSetting("database_name", db.name)
        }
    }

    void showMissingDatabaseNotification() {
        showNotification(getMessage("lastEnvironmentNotFound"), NotificationType.TRAY)
    }

    void handleDatabaseMigration() {
        Database lastDatabase = retrieveFirstValidDatabase()

        if (lastDatabase != null) {
            setUserDatabase(lastDatabase)
        } else {
            showDatabaseCreationNotification()
        }
    }

    Database retrieveFirstValidDatabase() {
        try {
            List<Database> validDatabases = databaseService.getValidDatabases() as List<Database>
            return !validDatabases.isEmpty() ? validDatabases.first() : null
        } catch (RuntimeException rex) {
            log.warn(rex.message)
        }
        return null
    }

    void showDatabaseCreationNotification() {
        showNotification(getMessage("createEnvironment"), NotificationType.TRAY)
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
package dk.bpas.wfmarchive.web.screens


import com.haulmont.cuba.core.global.UserSessionSource
import com.haulmont.cuba.gui.Screens
import com.haulmont.cuba.gui.WindowManager
import com.haulmont.cuba.gui.WindowManagerProvider
import com.haulmont.cuba.gui.components.AbstractMainWindow
import com.haulmont.cuba.gui.components.LookupField
import com.haulmont.cuba.gui.components.mainwindow.SideMenu
import com.haulmont.cuba.gui.sys.ScreensHelper
import com.haulmont.cuba.security.app.UserSettingService
import dk.bpas.wfmarchive.entity.Database
import dk.bpas.wfmarchive.service.DatabaseService

import javax.inject.Inject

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

    @Override
    void init(Map<String, Object> params) {
        super.init(params)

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

        standardDatabase.addValueChangeListener { event ->

            // runIfOk
            Database currentDatabase = (Database) standardDatabase.getValue()
            userSessionSource.getUserSession().setAttribute("database_id", currentDatabase.id)
            userSessionSource.getUserSession().setAttribute("database_name", currentDatabase.name)
            userSettingService.saveSetting("database_id", currentDatabase.id.toString())
            userSettingService.saveSetting("database_name", currentDatabase.name)

            screens.removeAll()

            /*     (WindowManager) getWindowManager().checkModificationsAndCloseAll(

                        {
                            // runIfOk
                            Database currentDatabase = (Database) standardDatabase.getValue()
                            userSessionSource.getUserSession().setAttribute("database_id", currentDatabase.id)
                            userSessionSource.getUserSession().setAttribute("database_name", currentDatabase.name)
                            userSettingService.saveSetting("database_id", currentDatabase.id.toString())
                            userSettingService.saveSetting("database_name", currentDatabase.name)
                        },
                        {
                            // runIfCancel - TODO - Hvis man vil fortryde så kommer man ikke tilbage fra cancel knappen
                            standardDatabase.setValue(event.getPrevValue())
                        }

                ) */

        }

    }

}
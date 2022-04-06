package dk.bpas.wfmarchive.web.screens

import com.haulmont.cuba.core.entity.KeyValueEntity;
import com.haulmont.cuba.core.global.UserSessionSource
import com.haulmont.cuba.core.global.ValueLoadContext
import com.haulmont.cuba.gui.Notifications;
import com.haulmont.cuba.gui.Screens;
import com.haulmont.cuba.gui.components.Frame;
import com.haulmont.cuba.gui.components.LookupField
import com.haulmont.cuba.gui.components.data.DataGridItems;
import com.haulmont.cuba.gui.components.mainwindow.SideMenu
import com.haulmont.cuba.gui.model.CollectionContainer
import com.haulmont.cuba.gui.model.DataComponents;
import com.haulmont.cuba.gui.model.KeyValueCollectionContainer
import com.haulmont.cuba.gui.screen.Install
import com.haulmont.cuba.gui.screen.Subscribe
import com.haulmont.cuba.gui.screen.Target;
import com.haulmont.cuba.gui.screen.UiController;
import com.haulmont.cuba.gui.screen.UiDescriptor;
import com.haulmont.cuba.gui.xml.layout.ComponentsFactory;
import com.haulmont.cuba.security.app.UserSettingService;
import com.haulmont.cuba.web.app.main.MainScreen;
import dk.bpas.wfmarchive.entity.Database;
import dk.bpas.wfmarchive.service.DatabaseService;
import dk.bpas.wfmarchive.service.SchedulerService;

import javax.inject.Inject;
import java.util.Map;
import java.util.UUID;


@UiController("extMainScreen")
@UiDescriptor("ext-main-screen.xml")
public class ExtMainScreen extends MainScreen {

    @Inject
    DataComponents dataComponents

    @Inject
    private SideMenu sideMenu

    @Inject
    KeyValueCollectionContainer databasesDc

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
    private ComponentsFactory componentsFactory;
    @Inject
    SchedulerService schedulerService
    @Inject
    Notifications notifications


    @Subscribe
    void onInit(InitEvent event) {

        List<Database> listOfDatabases = loadData() as List<Database>;
        standardDatabase.setOptionsList(listOfDatabases)

        // super.init(params)

        sideMenu.requestFocus()

        String database_id = userSettingService.loadSetting("database_id")

        if (database_id) {
            Database lastDatabase = databaseService.getDatabase(UUID.fromString(database_id))
            if (lastDatabase) {
                standardDatabase.setValue(lastDatabase)
                userSessionSource.getUserSession().setAttribute("database_id", lastDatabase.id)
                userSettingService.saveSetting("database_id", lastDatabase.id.toString())
            } else {

                showNotification(getMessage("lastEnvironmentNotFound"), Frame.NotificationType.TRAY)

                lastDatabase = databaseService.getFirstDatabase()

                if (lastDatabase) {
                    standardDatabase.setValue(lastDatabase)
                    userSessionSource.getUserSession().setAttribute("database_id", lastDatabase.id)
                    userSessionSource.getUserSession().setAttribute("database_name", lastDatabase.name)
                    userSettingService.saveSetting("database_id", lastDatabase.id.toString())
                    userSettingService.saveSetting("database_name", lastDatabase.name)
                } else {
                    showNotification(getMessage("createEnvironment"), Frame.NotificationType.TRAY)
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
                showNotification(getMessage("createEnvironment"), Frame.NotificationType.TRAY)
            }
        }

        standardDatabase.addValueChangeListener { DataGridItems.ValueChangeEvent changeEventevent ->

            Database currentDatabase = (Database) standardDatabase.getValue()
            userSessionSource.getUserSession().setAttribute("database_id", currentDatabase.id)
            userSessionSource.getUserSession().setAttribute("database_name", currentDatabase.name)
            userSettingService.saveSetting("database_id", currentDatabase.id.toString())
            userSettingService.saveSetting("database_name", currentDatabase.name)

            screens.removeAll()

        }



    }


    def loadData() {
        return databaseService.getValidDatabases()
    }

}
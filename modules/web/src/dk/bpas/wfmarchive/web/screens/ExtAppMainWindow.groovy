package dk.bpas.wfmarchive.web.screens

import com.haulmont.addon.sdbmt.MultiTenancyTools
import com.haulmont.addon.sdbmt.core.app.multitenancy.TenantProvider
import com.haulmont.addon.sdbmt.entity.Tenant
import com.haulmont.cuba.core.global.AppBeans
import com.haulmont.cuba.core.global.Configuration
import com.haulmont.cuba.core.global.DataManager
import com.haulmont.cuba.core.global.GlobalConfig
import com.haulmont.cuba.core.global.UserSessionSource
import com.haulmont.cuba.gui.Screens
import com.haulmont.cuba.gui.WindowManager
import com.haulmont.cuba.gui.WindowManagerProvider
import com.haulmont.cuba.gui.components.AbstractMainWindow
import com.haulmont.cuba.gui.components.LookupField
import com.haulmont.cuba.gui.components.Timer
import com.haulmont.cuba.gui.components.mainwindow.SideMenu
import com.haulmont.cuba.gui.icons.CubaIcon
import com.haulmont.cuba.gui.model.KeyValueCollectionContainer
import com.haulmont.cuba.gui.sys.ScreensHelper
import com.haulmont.cuba.gui.xml.layout.ComponentsFactory
import com.haulmont.cuba.security.app.UserSettingService
import com.haulmont.cuba.security.global.UserSession
import dk.bpas.wfmarchive.entity.Database
import dk.bpas.wfmarchive.service.DatabaseService
import dk.bpas.wfmarchive.service.SchedulerService
import groovy.util.logging.Slf4j
import org.apache.commons.lang3.StringUtils
import sun.net.httpserver.ServerConfig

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


        standardTenant.addValueChangeListener {event ->

            UserSession userSession = userSessionSource.getUserSession()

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

/*

        if (tenantProvider.getCurrentUserTenantId() != TenantProvider.NO_TENANT) {
            standardTenant.enabled = false
            standardTenant.visible = false
        } else {
            String tenant_id = userSettingService.loadSetting(TenantProvider.TENANT_ID_ATTRIBUTE_NAME)

            if (tenant_id) {

                Tenant tenant = dataManager.load(Tenant.class).query('select e from cubasdbmt$Tenant e where e.tenantId=:tenantId')
                        .parameter("tenantId", tenant_id)
                        .one()

                standardTenant.setValue(tenant)
            }
        }
*/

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


    def loadData() {
        return databaseService.getValidDatabases()
    }

}
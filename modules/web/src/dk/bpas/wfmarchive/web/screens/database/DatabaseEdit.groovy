package dk.bpas.wfmarchive.web.screens.database

import com.haulmont.cuba.gui.Dialogs
import com.haulmont.cuba.gui.components.Button
import com.haulmont.cuba.gui.components.TextField
import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.config.ISeriesConfig
import dk.bpas.wfmarchive.entity.Database
import dk.bpas.wfmarchive.service.DatabaseService
import dk.bpas.wfmarchive.service.MongoService
import groovy.sql.Sql

import javax.inject.Inject

@UiController("wfmarchive_Database.edit")
@UiDescriptor("database-edit.xml")
@EditedEntityContainer("databaseDc")
@LoadDataBeforeShow
class DatabaseEdit extends StandardEditor<Database> {


    @Inject
    ISeriesConfig iSeriesConfig
    @Inject
    Dialogs dialogs

    @Inject
    TextField<String> iseriesLibraryField

    @Inject
    MongoService mongoService

    @Inject
    TextField<String> nameField
    @Inject
    TextField<String> iseriesTenantLibraryField

    @Inject
    DatabaseService databaseService

    @Subscribe
    void onBeforeCommitChanges(BeforeCommitChangesEvent event) {
        Database current = getEditedEntity()
        databaseService.createDatabaseRoles(current.tenantId, current.name)
    }

    @Subscribe("testConnection")
    void onTestConnectionClick(Button.ClickEvent event) {
        verify()
    }

    @Subscribe("testMongoConnection")
    void onTestMongoConnectionClick(Button.ClickEvent event) {
        verifyMongo()
    }


    def verify() {

        try {

            Sql.withInstance(iSeriesConfig.jdbcUrl, iSeriesConfig.userName, iSeriesConfig.password, iSeriesConfig.jdbcDriverClassName) {Sql sql ->

                String table = iseriesTenantLibraryField.getValue() + "." + iSeriesConfig.documentWorkflowTable

                // Verify that we do not get any error
                def listResult = sql.rows("select count(*) from " + table)

                dialogs.createMessageDialog()
                        .withCaption("Information")
                        .withMessage("${listResult.size().toString()} records was read from ${table}")
                        .show()

            }

        } catch (Exception e) {

            dialogs.createMessageDialog()
                    .withCaption("Error")
                    .withMessage(e.getMessage())
                    .show()

        }
    }

    def verifyMongo() {

        try {

            def test = mongoService.createIndex(nameField.value)

            dialogs.createMessageDialog()
                    .withCaption("Information")
                    .withMessage("Mongo connection verified correctly - index created in ${nameField.value}")
                    .show()

        } catch (Exception e) {

            dialogs.createMessageDialog()
                    .withCaption("Error")
                    .withMessage(e.getMessage())
                    .show()

        }
    }

}
package dk.bpas.wfmarchive.web.screens.database

import com.haulmont.cuba.gui.Dialogs
import com.haulmont.cuba.gui.components.Button
import com.haulmont.cuba.gui.components.CheckBox
import com.haulmont.cuba.gui.components.Component
import com.haulmont.cuba.gui.components.TextField
import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.config.ISeriesConfig
import dk.bpas.wfmarchive.entity.Database
import groovy.sql.Sql

import javax.inject.Inject
import java.awt.TrayIcon

@UiController("wfmarchive_Database.edit")
@UiDescriptor("database-edit.xml")
@EditedEntityContainer("databaseDc")
@LoadDataBeforeShow
class DatabaseEdit extends StandardEditor<Database> {

    @Inject
    TextField<String> iseriesLibraryField

    @Subscribe
    void onInit(InitEvent event) {

    }


    @Subscribe("testConnection")
    void onTestConnectionClick(Button.ClickEvent event) {
        verify()
    }

    @Inject
    ISeriesConfig iSeriesConfig
    @Inject
    Dialogs dialogs


    def verify() {

        try {

            Sql.withInstance(iSeriesConfig.jdbcUrl, iSeriesConfig.userName, iSeriesConfig.password, iSeriesConfig.jdbcDriverClassName) { Sql sql ->

                String table = iseriesLibraryField.getValue() + "." + iSeriesConfig.documentWorkflowTable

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

}
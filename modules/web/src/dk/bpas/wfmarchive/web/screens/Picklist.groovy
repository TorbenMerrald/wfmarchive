package dk.bpas.wfmarchive.web.screens

import com.haulmont.cuba.core.entity.KeyValueEntity
import com.haulmont.cuba.core.global.DataManager
import com.haulmont.cuba.core.global.ValueLoadContext
import com.haulmont.cuba.gui.Notifications
import com.haulmont.cuba.gui.components.DataGrid
import com.haulmont.cuba.gui.components.TextField
import com.haulmont.cuba.gui.components.TextInputField
import com.haulmont.cuba.gui.model.KeyValueCollectionContainer
import com.haulmont.cuba.gui.model.KeyValueCollectionLoader
import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.SqlLookupDefinition
import dk.bpas.wfmarchive.service.SqlDataService
import groovy.util.logging.Slf4j

import javax.inject.Inject
import java.sql.SQLException

@UiController("wfmarchive_Picklist")
@UiDescriptor("picklist.xml")
@DialogMode(forceDialog = true)
@Slf4j
class Picklist extends Screen {


    @Inject
    TextField<String> databaseParam
    @Inject
    TextField<String> filterParam
    @Inject
    TextField<String> keyParam
    @Inject
    TextField<String> searchParam
    @Inject
    TextField<String> tenantParam
    @Inject
    KeyValueCollectionLoader picklistDl

    // The current SQL lookup definition (injected or set by the calling code)
    SqlLookupDefinition sqlLookupDefinition

    // We'll hold the resultset in a local field to inspect later
    private List<KeyValueEntity> rowsFromSql = []

    @Inject
    KeyValueCollectionContainer picklistDc

    @Inject
    DataGrid<KeyValueEntity> picklistDataGrid

    @Inject
    SqlDataService sqlDataService
    @Inject
    DataManager dataManager
    @Inject
    Notifications notifications
    @Inject
    TextField<String> searchValue


    @Subscribe
    void onBeforeShow(BeforeShowEvent event) {

        // If we don’t already have a SqlLookupDefinition injected/passed in,
        // find the first one in the database just for testing:
        if (sqlLookupDefinition == null) {
            // Load any single SqlLookupDefinition you can find (the "first" or any)
            def definitions = dataManager.load(SqlLookupDefinition)
                    .query("select e from wfmarchive_SqlLookupDefinition e order by e.id") // Adjust entity name if needed
                    .view("_base") // or another view that has sqlQuery
                    .one()

            sqlLookupDefinition = definitions

        } else {

            // Load any single SqlLookupDefinition you can find (the "first" or any)
            def columnFieldsList = dataManager.load(SqlLookupDefinition)
                    .query("select e from wfmarchive_SqlLookupColumnFields e where e.sqlLookupDefinition = :definition order by e.id") // Adjust entity name if needed
                    .parameter("definition", sqlLookupDefinition)
                    .list()


        }

        searchParam.value = ""


        // 1) Trigger the loader
        picklistDl.load()

        // 2) If we have no data, exit
        List<KeyValueEntity> items = picklistDc.getItems()

        if (items.isEmpty()) {
            return
        }

        getFieldDetails()

    }

    def getFieldDetails() {

        // 1. Remove all existing columns from the DataGrid
        List<DataGrid.Column> columns = picklistDataGrid.getColumns();
        columns.each {column ->
            picklistDataGrid.removeColumn(column.getId());
        }

        return sqlDataService.getFieldDetails().each {fieldMap ->

            def fieldName = fieldMap.get("fieldName").toString()
            def fieldType = fieldMap.get("fieldType")

            picklistDc.addProperty(fieldName, fieldType)
            picklistDataGrid.addColumn(
                    fieldName,
                    picklistDc.getEntityMetaClass().getPropertyPath(fieldName)
            ).setCaption(fieldName.toLowerCase().capitalize())

        }
    }

    @Subscribe("searchParam")
    void onSearchParamTextChange(TextInputField.TextChangeEvent event) {
        searchValue.value = event.getText()
        picklistDl.setFirstResult(0)
        picklistDl.load()
    }

    @Install(to = "picklistDl", target = Target.DATA_LOADER)
    private List<KeyValueEntity> picklistDlLoadDelegate(ValueLoadContext valueLoadContext) {
        try {

            getFieldDetails()

            // 1) Use the sqlLookupDefinition's query (not hardcoded)
            if (sqlLookupDefinition == null) {
                // No definition? Nothing to load.
                notifications.create()
                        .withCaption("Error")
                        .withDescription("SQL Lookup Definition not found.")
                        .show()
                return Collections.emptyList()
            }
            String sqlQuery = sqlLookupDefinition.getSqlQuery()
            if (!sqlQuery) {
                // No valid query string? Nothing to load.
                notifications.create()
                        .withCaption("Error")
                        .withDescription("No valid SQL query is defined.")
                        .show()
                return Collections.emptyList()
            }

            if (!searchParam) {
                return Collections.emptyList()
            }

            // sqlQuery = sqlQuery.replace(":searchParam", searchValue.getValue())

            // 4) Execute the modified query with a direct JDBC connection
            return sqlDataService.getKeyValueEntities(sqlQuery)

        } catch (SQLException e) {

            // Log the detailed error for developers to diagnose
            log.error("SQL Error occurred: {}", e.getMessage(), e)

            // Display generic error to the user
            notifications.create()
                    .withCaption("Database Error")
                    .withDescription(e.getMessage())
                    .withType(Notifications.NotificationType.ERROR)
                    .show()

            return Collections.emptyList()
        } catch (Exception e) {
            // Handle general exception cases
            log.error("Unexpected error: {}", e.getMessage(), e)
            notifications.create()
                    .withCaption("Error")
                    .withDescription(e.getMessage())
                    .withType(Notifications.NotificationType.ERROR)
                    .show()

            return Collections.emptyList()
        }
    }

}
package dk.bpas.wfmarchive.web.screens.picklist

import com.haulmont.cuba.core.entity.KeyValueEntity
import com.haulmont.cuba.core.global.DataManager
import com.haulmont.cuba.core.global.ValueLoadContext
import com.haulmont.cuba.gui.Notifications
import com.haulmont.cuba.gui.components.Action
import com.haulmont.cuba.gui.components.DataGrid
import com.haulmont.cuba.gui.components.TextField
import com.haulmont.cuba.gui.components.TextInputField
import com.haulmont.cuba.gui.components.actions.BaseAction
import com.haulmont.cuba.gui.model.KeyValueCollectionContainer
import com.haulmont.cuba.gui.model.KeyValueCollectionLoader
import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.FieldType
import dk.bpas.wfmarchive.entity.SqlLookupColumnFields
import dk.bpas.wfmarchive.entity.SqlLookupDefinition
import dk.bpas.wfmarchive.service.SqlDataService
import dk.bpas.wfmarchive.service.FieldComponentService
import groovy.util.logging.Slf4j

import javax.inject.Inject
import java.sql.SQLException
import java.util.Timer
import java.util.TimerTask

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

    String returnValue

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
    @Inject
    FieldComponentService fieldComponentService

    @Subscribe
    void onInit(InitEvent event) {

        ScreenOptions screenOptions = event.getOptions()
        if (screenOptions instanceof PicklistOptions) {
            sqlLookupDefinition = ((PicklistOptions) screenOptions).getSqlLookupDefinition()
        }

        picklistDataGrid.setEnterPressAction(new BaseAction("enterPressAction")
                .withHandler {actionPerformedEvent ->
                    KeyValueEntity keyValueEntity = (KeyValueEntity) picklistDataGrid.getSingleSelected()
                    if (keyValueEntity) {
                        returnValue = keyValueEntity.getValue(sqlLookupDefinition.returnColumn)
                        close(StandardOutcome.COMMIT)
                    } else {
                        notifications.create()
                                .withCaption("Information")
                                .withDescription("You need to select a row")
                                .withType(Notifications.NotificationType.HUMANIZED)
                                .show()
                    }
                }
        )


    }


    @Subscribe
    void onAfterShow(AfterShowEvent event) {

        if (sqlLookupDefinition) {

            // Get the fields returned by the sql
            def columnFieldsList = dataManager.load(SqlLookupColumnFields)
                    .query("select e from wfmarchive_SqlLookupColumnFields e where e.sqlLookupDefinition = :definition") // Adjust entity name if needed
                    .view("sqlLookupColumnFields-view")
                    .parameter("definition", sqlLookupDefinition)
                    .list()

            columnFieldsList.each { SqlLookupColumnFields columnField ->
                log.debug("Configuring column: {} ({})", columnField.name, columnField.fieldtype)
                
                // Use FieldComponentService to create column configuration
                FieldComponentService.DataGridColumnConfig config = 
                    fieldComponentService.createDataGridColumnConfig(columnField)
                
                // Add property to data container using the service-provided data type
                picklistDc.addProperty(config.columnId, config.dataType)
                
                // Add column to DataGrid
                picklistDataGrid.addColumn(config.columnId,
                        picklistDc.getEntityMetaClass().getPropertyPath(config.columnId))
                        
                def column = picklistDataGrid.getColumn(config.columnId)
                column.setCaption(config.caption)
                
                // Apply formatting if specified
                if (config.format) {
                    // Note: Column formatting would need to be implemented based on CUBA's column formatting API
                    log.debug("Column {} should use format: {}", config.columnId, config.format)
                }
                
                log.debug("Configured column: {} with data type: {}", config.columnId, config.dataType.simpleName)
            }

        }

        // 1) Trigger the loader
        picklistDl.load()

    }

    private Timer searchTimer

    @Subscribe("searchParam")
    void onSearchParamTextChange(TextInputField.TextChangeEvent event) {
        String searchText = event.getText()
        searchValue.value = searchText
        
        // Cancel any pending search
        if (searchTimer) {
            searchTimer.cancel()
        }
        
        // Debounce search - wait 300ms after user stops typing
        searchTimer = new Timer()
        searchTimer.schedule(new TimerTask() {
            @Override
            void run() {
                // Execute on UI thread
                getScreenContext().getUiEventPublisher().publishEvent(new Runnable() {
                    @Override
                    void run() {
                        performSearch()
                    }
                })
            }
        }, 300)
    }
    
    private void performSearch() {
        try {
            picklistDl.setFirstResult(0)
            picklistDl.load()
            
            // Auto-select first row and focus grid for keyboard navigation
            if (!picklistDc.getItems().isEmpty()) {
                KeyValueEntity firstItem = picklistDc.getItems().iterator().next()
                picklistDataGrid.setSelected(firstItem)
                picklistDataGrid.focus()
            }
        } catch (Exception e) {
            log.error("Error performing search", e)
            notifications.create()
                    .withCaption("Search Error")
                    .withDescription("Failed to perform search")
                    .withType(Notifications.NotificationType.ERROR)
                    .show()
        }
    }

    @Install(to = "picklistDl", target = Target.DATA_LOADER)
    private List<KeyValueEntity> picklistDlLoadDelegate(ValueLoadContext valueLoadContext) {
        try {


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

            // Check if we have a search value to filter by
            String searchText = searchValue?.getValue()?.trim()
            if (!searchText) {
                // Return empty list if no search criteria provided
                return Collections.emptyList()
            }

            // Replace search parameter in SQL query
            if (sqlQuery.contains(":searchParam")) {
                sqlQuery = sqlQuery.replace(":searchParam", searchText.toUpperCase())
            }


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


    @Subscribe("picklistDataGrid.cancel")
    void onPicklistDataGridCancel(Action.ActionPerformedEvent event) {
        close(StandardOutcome.CLOSE)
    }

    @Subscribe("picklistDataGrid.selectRow")
    void onPicklistDataGridSelectRow(Action.ActionPerformedEvent event) {
        KeyValueEntity keyValueEntity = (KeyValueEntity) picklistDataGrid.getSingleSelected()
        if (keyValueEntity) {
            returnValue = keyValueEntity.getValue(sqlLookupDefinition.returnColumn)
            close(StandardOutcome.COMMIT)
        } else {
            notifications.create()
                    .withCaption("Information")
                    .withDescription("You need to select a row")
                    .withType(Notifications.NotificationType.HUMANIZED)
                    .show()
        }
    }

    @Subscribe
    void onBeforeClose(BeforeCloseEvent event) {
        // Clean up timer resources
        if (searchTimer) {
            searchTimer.cancel()
            searchTimer = null
        }
    }

}
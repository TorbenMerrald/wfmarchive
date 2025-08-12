package dk.bpas.wfmarchive.web.screens.fieldvalidationscript


import com.haulmont.cuba.core.global.Metadata
import com.haulmont.cuba.core.global.Scripting
import com.haulmont.cuba.gui.Notifications
import com.haulmont.cuba.gui.components.Action
import com.haulmont.cuba.gui.components.SourceCodeEditor
import com.haulmont.cuba.gui.components.SuggestionField
import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.FieldValidationScript
import dk.bpas.wfmarchive.service.DatabaseService
import dk.bpas.wfmarchive.service.SqlDataService
import groovy.sql.Sql
import org.slf4j.Logger

import javax.inject.Inject

@UiController("wfmarchive_FieldValidationScript.edit")
@UiDescriptor("field-validation-script-edit.xml")
@EditedEntityContainer("fieldValidationScriptDc")
@LoadDataBeforeShow
class FieldValidationScriptEdit extends StandardEditor<FieldValidationScript> {

    @Inject
    DatabaseService databaseService
    @Inject
    SqlDataService sqlDataService
    @Inject
    Scripting scripting
    @Inject
    SourceCodeEditor scriptField
    @Inject
    Notifications notifications
    @Inject
    Logger log
    @Inject
    SourceCodeEditor scriptHelpField
    @Inject
    SourceCodeEditor prefillScriptHelpField
    @Inject
    SourceCodeEditor prefillScriptField
    @Inject
    SuggestionField picker
    @Inject
    Metadata metadata


    @Subscribe
    void onInit(InitEvent event) {
        scriptHelpField.setValue("""
// 'value' - The current field value. The variable is of type String, Date or Double")
// 'sql' - The sql variable, can be used to validate the value via a 'SELECT' statement
// 'tenant_Id' - String variable holding the current tenant_Id
""")

        prefillScriptHelpField.setValue("""
// Prefill script - executed when user focuses on the field
// 'sql' - The sql variable, can be used to get prefill values via a 'SELECT' statement
// 'tenant_Id' - String variable holding the current tenant_Id
// Return value: The script should return a String, Date, or Double to prefill the field
""")

    }

    @Subscribe
    void onInitEntity(InitEntityEvent<FieldValidationScript> event) {
        event.getEntity().database = databaseService.getCurrentDatabase()
    }


    @Subscribe("testScript")
    void onTestScript(Action.ActionPerformedEvent event) {

        try {

            Binding binding = new Binding()
            Sql sql = new Sql(sqlDataService.getConnection())
            binding.setVariable("sql", sql)
            def result = scripting.evaluateGroovy(scriptField.getValue(), binding)
            log.info(result.toString())

        } catch (Exception ex) {

            log.error("Error: {}", ex.getMessage())
        }


    }

    @Subscribe("testPrefillScript")
    void onTestPrefillScript(Action.ActionPerformedEvent event) {

        try {

            Binding binding = new Binding()
            Sql sql = new Sql(sqlDataService.getConnection())
            binding.setVariable("sql", sql)
            def result = scripting.evaluateGroovy(prefillScriptField.getValue(), binding)
            log.info("Prefill script result: {}", result?.toString())
            notifications.create()
                .withCaption("Prefill Script Test")
                .withDescription("Result: " + (result?.toString() ?: "null"))
                .show()

        } catch (Exception ex) {

            log.error("Prefill script error: {}", ex.getMessage())
            notifications.create()
                .withCaption("Prefill Script Error")
                .withDescription(ex.getMessage())
                .withType(Notifications.NotificationType.ERROR)
                .show()
        }


    }

}
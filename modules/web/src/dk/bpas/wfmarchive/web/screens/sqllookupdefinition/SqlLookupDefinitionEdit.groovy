package dk.bpas.wfmarchive.web.screens.sqllookupdefinition

import com.haulmont.cuba.gui.Notifications
import com.haulmont.cuba.gui.ScreenBuilders
import com.haulmont.cuba.gui.components.Button
import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.FieldValidationScript
import dk.bpas.wfmarchive.entity.SqlLookupDefinition
import dk.bpas.wfmarchive.service.DatabaseService
import dk.bpas.wfmarchive.web.screens.Picklist

import javax.inject.Inject

@UiController("wfmarchive_SqlLookupDefinition.edit")
@UiDescriptor("sql-lookup-definition-edit.xml")
@EditedEntityContainer("sqlLookupDefinitionDc")
@LoadDataBeforeShow
class SqlLookupDefinitionEdit extends StandardEditor<SqlLookupDefinition> {


    @Inject
    DatabaseService databaseService
    @Inject
    ScreenBuilders screenBuilders
    @Inject
    Notifications notifications

    @Subscribe
    void onInitEntity(InitEntityEvent<FieldValidationScript> event) {
        event.getEntity().database = databaseService.getCurrentDatabase()
    }

    @Subscribe("testBtn")
    void onTestBtnClick(Button.ClickEvent event) {
        screenBuilders.screen(this)
                .withScreenClass(Picklist.class)
                .withOpenMode(OpenMode.DIALOG)
                .build()
                .show();
    }

}
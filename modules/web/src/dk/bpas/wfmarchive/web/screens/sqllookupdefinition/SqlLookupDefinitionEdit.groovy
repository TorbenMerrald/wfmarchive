package dk.bpas.wfmarchive.web.screens.sqllookupdefinition

import com.haulmont.cuba.gui.Notifications
import com.haulmont.cuba.gui.ScreenBuilders
import com.haulmont.cuba.gui.Screens
import com.haulmont.cuba.gui.components.Button
import com.haulmont.cuba.gui.model.InstanceContainer
import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.FieldValidationScript
import dk.bpas.wfmarchive.entity.SqlLookupDefinition
import dk.bpas.wfmarchive.service.DatabaseService
import dk.bpas.wfmarchive.web.screens.Picklist
import org.slf4j.Logger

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
    @Inject
    Screens screens
    @Inject
    InstanceContainer<SqlLookupDefinition> sqlLookupDefinitionDc
    @Inject
    Logger log

    @Subscribe
    void onInitEntity(InitEntityEvent<FieldValidationScript> event) {
        event.getEntity().database = databaseService.getCurrentDatabase()
    }

    @Subscribe("testBtn")
    void onTestBtnClick(Button.ClickEvent event) {


        Picklist screen = screens.create(Picklist.class)
        screen.sqlLookupDefinition = sqlLookupDefinitionDc.getItem()
        screens.show(screen)


    }

}
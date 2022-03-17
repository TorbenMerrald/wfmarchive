package dk.bpas.wfmarchive.web.screens.database

import com.haulmont.cuba.gui.components.CheckBox
import com.haulmont.cuba.gui.components.TextField
import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.config.ISeriesConfig
import dk.bpas.wfmarchive.entity.Database

import javax.inject.Inject

@UiController("wfmarchive_Database.edit")
@UiDescriptor("database-edit.xml")
@EditedEntityContainer("databaseDc")
@LoadDataBeforeShow
class DatabaseEdit extends StandardEditor<Database> {


}
package dk.bpas.wfmarchive.web.screens.database

import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.Database

@UiController("wfmarchive_Database.browse")
@UiDescriptor("database-browse.xml")
@LookupComponent("databaseTable")
@LoadDataBeforeShow
class DatabaseBrowse extends StandardLookup<Database> {
}
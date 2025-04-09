package dk.bpas.wfmarchive.web.screens.sqllookupdefinition

import com.haulmont.cuba.gui.model.CollectionLoader
import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.Database
import dk.bpas.wfmarchive.entity.SqlLookupDefinition
import dk.bpas.wfmarchive.service.DatabaseService

import javax.inject.Inject

@UiController("wfmarchive_SqlLookupDefinition.browse")
@UiDescriptor("sql-lookup-definition-browse.xml")
@LookupComponent("sqlLookupDefinitionTable")
@LoadDataBeforeShow
class SqlLookupDefinitionBrowse extends StandardLookup<SqlLookupDefinition> {
    @Inject
    DatabaseService databaseService
    @Inject
    CollectionLoader<SqlLookupDefinition> sqlLookupDefinitionCollectionDl

    @Subscribe
    void onBeforeShow(BeforeShowEvent event) {
        Database database = databaseService.getCurrentDatabase()
        sqlLookupDefinitionCollectionDl.setParameter("database", database)
        sqlLookupDefinitionCollectionDl.load()
    }
}
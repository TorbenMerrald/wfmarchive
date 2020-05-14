package dk.bpas.wfmarchive.web.screens.mapping

import com.haulmont.cuba.gui.model.CollectionLoader
import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.Database
import dk.bpas.wfmarchive.entity.Mapping
import dk.bpas.wfmarchive.service.DatabaseService

import javax.inject.Inject

@UiController("wfmarchive_Mapping.browse")
@UiDescriptor("mapping-browse.xml")
@LookupComponent("mappingsTable")
class MappingBrowse extends StandardLookup<Mapping> {

    @Inject
    CollectionLoader<Mapping> mappingsDl
    @Inject
    DatabaseService databaseService

    @Subscribe
    void onBeforeShow(BeforeShowEvent event) {

        Database database = databaseService.getCurrentDatabase()
        mappingsDl.setParameter("database", database)
        mappingsDl.load()

    }


}
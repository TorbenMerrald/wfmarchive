package dk.bpas.wfmarchive.web.screens.restmapping

import com.haulmont.cuba.gui.model.CollectionLoader
import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.Database
import dk.bpas.wfmarchive.entity.RestMapping
import dk.bpas.wfmarchive.service.DatabaseService

import javax.inject.Inject

@UiController("wfmarchive_RestMapping.browse")
@UiDescriptor("rest-mapping-browse.xml")
@LookupComponent("restMappingTable")
@LoadDataBeforeShow
class RestMappingBrowse extends StandardLookup<RestMapping> {


    @Inject
    DatabaseService databaseService
    @Inject
    CollectionLoader<RestMapping> restMappingCollectionDl

    @Subscribe
    void onBeforeShow(BeforeShowEvent event) {

        Database database = databaseService.getCurrentDatabase()
        restMappingCollectionDl.setParameter("database", database)
        restMappingCollectionDl.load()

    }
}
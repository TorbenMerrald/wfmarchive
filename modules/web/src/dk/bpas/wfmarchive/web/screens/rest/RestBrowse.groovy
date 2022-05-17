package dk.bpas.wfmarchive.web.screens.rest

import com.haulmont.cuba.gui.model.CollectionLoader
import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.Database
import dk.bpas.wfmarchive.entity.Rest
import dk.bpas.wfmarchive.entity.Xml
import dk.bpas.wfmarchive.service.DatabaseService

import javax.inject.Inject

@UiController("wfmarchive_Rest.browse")
@UiDescriptor("rest-browse.xml")
@LookupComponent("restTable")
@LoadDataBeforeShow
class RestBrowse extends StandardLookup<Rest> {

    @Inject
    CollectionLoader<Rest> restCollectionDl

    @Inject
    DatabaseService databaseService

    @Subscribe
    void onBeforeShow(BeforeShowEvent event) {

        Database database = databaseService.getCurrentDatabase()

        restCollectionDl.setParameter("database", database)
        restCollectionDl.load()

    }


}
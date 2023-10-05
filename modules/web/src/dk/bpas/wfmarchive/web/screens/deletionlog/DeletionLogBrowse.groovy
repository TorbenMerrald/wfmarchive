package dk.bpas.wfmarchive.web.screens.deletionlog

import com.haulmont.cuba.gui.model.CollectionLoader
import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.DeletionLog
import dk.bpas.wfmarchive.service.DatabaseService

import javax.inject.Inject

@UiController("wfmarchive_DeletionLog.browse")
@UiDescriptor("deletion-log-browse.xml")
@LookupComponent("deletionLogTable")
@LoadDataBeforeShow
class DeletionLogBrowse extends StandardLookup<DeletionLog> {
    @Inject
    CollectionLoader<DeletionLog> deletionLogCollectionDl
    @Inject
    DatabaseService databaseService

    @Subscribe
    void onBeforeShow(BeforeShowEvent event) {
        deletionLogCollectionDl.setParameter("database", databaseService.getCurrentDatabase())
        deletionLogCollectionDl.load()
    }
}
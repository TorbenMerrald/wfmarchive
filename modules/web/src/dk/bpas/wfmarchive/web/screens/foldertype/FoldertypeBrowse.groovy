package dk.bpas.wfmarchive.web.screens.foldertype

import com.haulmont.cuba.gui.model.CollectionLoader
import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.Database
import dk.bpas.wfmarchive.entity.Foldertype
import dk.bpas.wfmarchive.service.DatabaseService

import javax.inject.Inject

@UiController("wfmarchive_Foldertype.browse")
@UiDescriptor("foldertype-browse.xml")
@LookupComponent("foldertypesTable")
class FoldertypeBrowse extends StandardLookup<Foldertype> {

    @Inject
    DatabaseService databaseService

    @Inject
    CollectionLoader<Foldertype> foldertypesDl

    @Subscribe
    void onBeforeShow(BeforeShowEvent event) {
        Database database = databaseService.getCurrentDatabase()
        foldertypesDl.setParameter("database", database)
        foldertypesDl.load()
    }

}
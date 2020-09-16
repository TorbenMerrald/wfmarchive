package dk.bpas.wfmarchive.web.screens.workflows

import com.haulmont.cuba.gui.model.CollectionContainer
import com.haulmont.cuba.gui.model.CollectionLoader
import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.Workflows
import dk.bpas.wfmarchive.service.DatabaseService

import javax.inject.Inject

@UiController("wfmarchive_Workflows.browse")
@UiDescriptor("workflows-browse.xml")
@LookupComponent("workflowsTable")
@LoadDataBeforeShow
class WorkflowsBrowse extends StandardLookup<Workflows> {

    @Inject
    DatabaseService databaseService

    @Inject
    CollectionLoader<Workflows> workflowsCollectionDl

    @Subscribe
    void onBeforeShow(BeforeShowEvent event) {

        workflowsCollectionDl.setParameter("database", databaseService.getCurrentDatabase())
        workflowsCollectionDl.load()

    }



}
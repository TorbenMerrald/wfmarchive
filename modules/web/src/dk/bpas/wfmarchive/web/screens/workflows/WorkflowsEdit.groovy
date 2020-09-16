package dk.bpas.wfmarchive.web.screens.workflows

import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.Workflows
import dk.bpas.wfmarchive.service.DatabaseService

import javax.inject.Inject

@UiController("wfmarchive_Workflows.edit")
@UiDescriptor("workflows-edit.xml")
@EditedEntityContainer("workflowsDc")
@LoadDataBeforeShow
class WorkflowsEdit extends StandardEditor<Workflows> {

    @Inject
    DatabaseService databaseService

    @Subscribe
    void onInitEntity(InitEntityEvent<Workflows> event) {
        event.getEntity().database = databaseService.getCurrentDatabase()
    }


}
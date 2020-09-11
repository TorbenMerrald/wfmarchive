package dk.bpas.wfmarchive.web.screens.workflows

import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.Workflows

@UiController("wfmarchive_Workflows.browse")
@UiDescriptor("workflows-browse.xml")
@LookupComponent("workflowsTable")
@LoadDataBeforeShow
class WorkflowsBrowse extends StandardLookup<Workflows> {
}
package dk.bpas.wfmarchive.web.screens.workflows

import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.Workflows

@UiController("wfmarchive_Workflows.edit")
@UiDescriptor("workflows-edit.xml")
@EditedEntityContainer("workflowsDc")
@LoadDataBeforeShow
class WorkflowsEdit extends StandardEditor<Workflows> {
}
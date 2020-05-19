package dk.bpas.wfmarchive.web.screens.processsteps

import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.ProcessSteps

@UiController("wfmarchive_ProcessSteps.edit")
@UiDescriptor("process-steps-edit.xml")
@EditedEntityContainer("processStepsDc")
@LoadDataBeforeShow
class ProcessStepsEdit extends StandardEditor<ProcessSteps> {
}
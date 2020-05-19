package dk.bpas.wfmarchive.web.screens.processinstance

import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.ProcessInstance

@UiController("wfmarchive_ProcessInstance.edit")
@UiDescriptor("process-instance-edit.xml")
@EditedEntityContainer("processInstanceDc")
@LoadDataBeforeShow
class ProcessInstanceEdit extends StandardEditor<ProcessInstance> {
}
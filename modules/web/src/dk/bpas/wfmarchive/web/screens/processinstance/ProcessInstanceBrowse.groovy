package dk.bpas.wfmarchive.web.screens.processinstance

import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.ProcessInstance

@UiController("wfmarchive_ProcessInstance.browse")
@UiDescriptor("process-instance-browse.xml")
@LookupComponent("processInstanceTable")
@LoadDataBeforeShow
class ProcessInstanceBrowse extends StandardLookup<ProcessInstance> {
}
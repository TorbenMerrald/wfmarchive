package dk.bpas.wfmarchive.web.screens.process

import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.Process

@UiController("wfmarchive_Process.browse")
@UiDescriptor("process-browse.xml")
@LookupComponent("processTable")
@LoadDataBeforeShow
class ProcessBrowse extends StandardLookup<Process> {
}
package dk.bpas.wfmarchive.web.screens.process

import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.Process

@UiController("wfmarchive_Process.edit")
@UiDescriptor("process-edit.xml")
@EditedEntityContainer("processDc")
@LoadDataBeforeShow
class ProcessEdit extends StandardEditor<Process> {
}
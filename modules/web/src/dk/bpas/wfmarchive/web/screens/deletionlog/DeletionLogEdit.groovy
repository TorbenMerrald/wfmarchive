package dk.bpas.wfmarchive.web.screens.deletionlog

import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.DeletionLog

@UiController("wfmarchive_DeletionLog.edit")
@UiDescriptor("deletion-log-edit.xml")
@EditedEntityContainer("deletionLogDc")
@LoadDataBeforeShow
class DeletionLogEdit extends StandardEditor<DeletionLog> {
}
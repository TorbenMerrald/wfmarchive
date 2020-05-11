package dk.bpas.wfmarchive.web.screens.archivingevents

import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.ArchivingEvents

@UiController("wfmarchive_ArchivingEvents.edit")
@UiDescriptor("archiving-events-edit.xml")
@EditedEntityContainer("archivingEventsDc")
@LoadDataBeforeShow
class ArchivingEventsEdit extends StandardEditor<ArchivingEvents> {
}
package dk.bpas.wfmarchive.web.screens.archivingevents

import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.ArchivingEvents

@UiController("wfmarchive_ArchivingEvents.browse")
@UiDescriptor("archiving-events-browse.xml")
@LookupComponent("archivingEventsTable")
@LoadDataBeforeShow
class ArchivingEventsBrowse extends StandardLookup<ArchivingEvents> {
}
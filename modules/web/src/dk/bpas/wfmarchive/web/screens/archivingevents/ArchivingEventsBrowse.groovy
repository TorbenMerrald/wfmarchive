package dk.bpas.wfmarchive.web.screens.archivingevents

import com.haulmont.cuba.gui.components.Action
import com.haulmont.cuba.gui.components.GroupTable
import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.ArchivingEvents

import javax.inject.Inject

@UiController("wfmarchive_ArchivingEvents.browse")
@UiDescriptor("archiving-events-browse.xml")
@LookupComponent("archivingEventsTable")
@LoadDataBeforeShow
class ArchivingEventsBrowse extends StandardLookup<ArchivingEvents> {

    @Inject
    GroupTable<ArchivingEvents> archivingEventsTable

    @Subscribe("archivingEventsTable.edit")
    void onArchivingEventsTableEdit(Action.ActionPerformedEvent event) {

    }
    @Subscribe("archivingEventsTable.create")
    void onArchivingEventsTableCreate(Action.ActionPerformedEvent event) {

    }

}
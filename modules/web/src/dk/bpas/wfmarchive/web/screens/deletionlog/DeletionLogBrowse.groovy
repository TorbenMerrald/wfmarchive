package dk.bpas.wfmarchive.web.screens.deletionlog

import com.haulmont.cuba.core.global.Messages
import com.haulmont.cuba.gui.Screens
import com.haulmont.cuba.gui.components.Action
import com.haulmont.cuba.gui.components.HtmlBoxLayout
import com.haulmont.cuba.gui.model.CollectionLoader
import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.DeletionLog
import dk.bpas.wfmarchive.service.DatabaseService

import javax.inject.Inject

@UiController("wfmarchive_DeletionLog.browse")
@UiDescriptor("deletion-log-browse.xml")
@LookupComponent("deletionLogTable")
@LoadDataBeforeShow
class DeletionLogBrowse extends StandardLookup<DeletionLog> {


    @Inject
    CollectionLoader<DeletionLog> deletionLogCollectionDl
    @Inject
    DatabaseService databaseService
    @Inject
    Screens screens
    @Inject
    HtmlBoxLayout helpText
    @Inject
    Messages messages


    @Subscribe
    void onBeforeShow(BeforeShowEvent event) {
        deletionLogCollectionDl.setParameter("database", databaseService.getCurrentDatabase())
        deletionLogCollectionDl.load()
        helpText.setTemplateContents(messages.getMessage(getClass(), "deletionLogHelptext"))
    }

    @Subscribe("deletionLogTable.docttodb2")
    void onDeletionLogTableDocttodb2(Action.ActionPerformedEvent event) {
        Docstodb2 screen = screens.create(Docstodb2.class)
        screens.show(screen)
    }

    @Subscribe("deletionLogTable.markfordeletion")
    void onDeletionLogTableMarkfordeletion(Action.ActionPerformedEvent event) {
        Markmongofromdb2 screen = screens.create(Markmongofromdb2.class)
        screens.show(screen)
    }

}
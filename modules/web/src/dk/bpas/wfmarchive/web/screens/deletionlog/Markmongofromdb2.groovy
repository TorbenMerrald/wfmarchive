package dk.bpas.wfmarchive.web.screens.deletionlog

import com.haulmont.addon.sdbmt.MultiTenancyTools
import com.haulmont.cuba.core.global.Messages
import com.haulmont.cuba.gui.Dialogs
import com.haulmont.cuba.gui.components.Button
import com.haulmont.cuba.gui.components.HtmlBoxLayout
import com.haulmont.cuba.gui.screen.Screen
import com.haulmont.cuba.gui.screen.Subscribe
import com.haulmont.cuba.gui.screen.UiController
import com.haulmont.cuba.gui.screen.UiDescriptor
import dk.bpas.wfmarchive.service.ArchiveAgentService
import dk.bpas.wfmarchive.service.DatabaseService

import javax.inject.Inject

@UiController("wfmarchive_Markmongofromdb2")
@UiDescriptor("markmongofromdb2.xml")
class Markmongofromdb2 extends Screen {

    @Inject
    ArchiveAgentService archiveAgentService
    @Inject
    Dialogs dialogs
    @Inject
    MultiTenancyTools multiTenancyTools
    @Inject
    Messages messages
    @Inject
    HtmlBoxLayout helpText
    @Inject
    DatabaseService databaseService

    @Subscribe
    void onBeforeShow(BeforeShowEvent event) {
        helpText.setTemplateContents(messages.getMessage(getClass(), "markfromdb2HelpText"))
    }


    @Subscribe("markdocuments")
    void onMarkdocumentsClick(Button.ClickEvent event) {

        try {

            archiveAgentService.MarkDocumentsUsingDB2Table(multiTenancyTools.getCurrentUserTenantId(), databaseService.getCurrentDatabase().name)

            dialogs.createMessageDialog(Dialogs.MessageType.CONFIRMATION)
                    .withCaption(messages.getMessage(getClass(), "markfromdb2SuccessCaption"))
                    .withMessage(messages.getMessage(getClass(), "markfromdb2SuccessFull"))
                    .show()

            closeWithDefaultAction()


        } catch (RuntimeException e) {

            dialogs.createMessageDialog(Dialogs.MessageType.WARNING)
                    .withCaption(messages.getMessage(getClass(), "markfromdb2WarningCaption"))
                    .withMessage(e.getMessage())
                    .show()

            closeWithDefaultAction()

        }

    }


    @Subscribe("cancel")
    void onCancelClick(Button.ClickEvent event) {
        closeWithDefaultAction()
    }


}
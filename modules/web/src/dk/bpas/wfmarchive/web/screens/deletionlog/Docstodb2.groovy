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

@UiController("wfmarchive_Docstodb2")
@UiDescriptor("docstodb2.xml")
class Docstodb2 extends Screen {

    @Inject
    ArchiveAgentService archiveAgentService

    @Inject
    Button copy
    @Inject
    Messages messages
    @Inject
    MultiTenancyTools multiTenancyTools
    @Inject
    Dialogs dialogs
    @Inject
    DatabaseService databaseService
    @Inject
    HtmlBoxLayout helpText

    @Subscribe
    void onBeforeShow(BeforeShowEvent event) {
        helpText.setTemplateContents(messages.getMessage(getClass(), "extractToDb2Helptext"))
    }


    @Subscribe("copy")
    void onCopyClick(Button.ClickEvent event) {

        try {

            archiveAgentService.ExtractMetadataToDB2Table(multiTenancyTools.getCurrentUserTenantId(), databaseService.getCurrentDatabase().name)

            dialogs.createMessageDialog(Dialogs.MessageType.CONFIRMATION)
                    .withCaption(messages.getMessage(getClass(), "extractSuccessCaption"))
                    .withMessage(messages.getMessage(getClass(), "extractSuccessFull"))
                    .show()

            closeWithDefaultAction()


        } catch (RuntimeException e) {

            dialogs.createMessageDialog(Dialogs.MessageType.WARNING)
                    .withCaption(messages.getMessage(getClass(), "extractWarningCaption"))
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
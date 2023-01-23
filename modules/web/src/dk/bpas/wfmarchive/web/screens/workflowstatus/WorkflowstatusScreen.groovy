package dk.bpas.wfmarchive.web.screens.workflowstatus

import com.haulmont.cuba.core.global.Messages
import com.haulmont.cuba.gui.components.TextArea
import com.haulmont.cuba.gui.components.TextField
import com.haulmont.cuba.gui.screen.Screen
import com.haulmont.cuba.gui.screen.Subscribe
import com.haulmont.cuba.gui.screen.UiController
import com.haulmont.cuba.gui.screen.UiDescriptor
import groovy.util.logging.Slf4j

import javax.inject.Inject

@Slf4j
@UiController("wfmarchive_WorkflowstatusScreen")
@UiDescriptor("workflowstatus-screen.xml")
class WorkflowstatusScreen extends Screen {


    def message
    def wfStatus
    def wfTaskName
    def editorsResolved

    @Inject
    TextArea<String> editorsresolvedField
    @Inject
    TextField<String> wfstatusField
    @Inject
    TextField<String> wftasknameField
    @Inject
    TextArea<String> messageField
    @Inject
    Messages messages


    @Subscribe
    void onBeforeShow(BeforeShowEvent event) {
        if (message == "ONWORKFLOW") {
            messageField.value = messages.getMessage(getClass(), "onworkflow")
        } else {
            messageField.value = message.getMessage(getClass(), "notonworkflow")
        }
        messageField.value = message
        wfstatusField.value = wfStatus.replaceAll(/[]/, '')
        wftasknameField.value = wfTaskName.replaceAll(/[]/, '')
        editorsresolvedField.value = editorsResolved.replaceAll(/[]/, '')
    }


}
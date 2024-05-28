package dk.bpas.wfmarchive.web.screens.senddoccument


import com.haulmont.cuba.core.app.EmailService
import com.haulmont.cuba.core.global.*
import com.haulmont.cuba.gui.Notifications
import com.haulmont.cuba.gui.components.*
import com.haulmont.cuba.gui.screen.*
import com.mchange.io.FileUtils
import dk.bpas.wfmarchive.service.MongoService

import javax.inject.Inject

@UiController("wfmarchive_SenddocumentScreen")
@UiDescriptor("senddocument-screen.xml")
class SenddocumentScreen extends Screen {


    def database
    def documentId


    @Inject
    TextField<String> fromField
    @Inject
    TextField<String> toField
    @Inject
    TextField<String> ccField
    @Inject
    TextField<String> bccField
    @Inject
    TextField<String> subjectField
    @Inject
    TextArea<String> bodyField


    @Inject
    HBoxLayout editActions
    @Inject
    ScreenValidation screenValidation
    @Inject
    Form sendMailForm
    @Inject
    MongoService mongoService
    @Inject
    EmailService emailService
    @Inject
    Notifications notifications
    @Inject
    Messages messages
    @Inject
    Button cancel
    @Inject
    UserSessionSource userSessionSource

    @Subscribe
    void onInit(InitEvent event) {
        def email = userSessionSource.getUserSession().getUser().getEmail()
        if (email && email.trim() != "") {
            fromField.setValue(email)
        } else {
            fromField.setValue("")
        }

        toField.setValue("")
        subjectField.setValue("")
        bodyField.setValue("")
    }

    @Subscribe("sendMail")
    void onSendMailClick(Button.ClickEvent closeEvent) {

        ValidationErrors errors = screenValidation.validateUiComponents(sendMailForm);
        if (!errors.isEmpty()) {
            screenValidation.showValidationErrors(this, errors);
        } else {

            // Send the mail
            String tempFile = mongoService.getTempFilePathFromArchive(database, documentId)
            File oFile = new File(tempFile)
            EmailAttachment emailAttachment = new EmailAttachment(FileUtils.getBytes(oFile), oFile.name)

            String body = bodyField.getValue().toString()

            if (body == null || body.isEmpty()) {
                // Code to handle the case where body is null or empty
                body = ""
            }

            if (fromField.getValue().trim() != "") {

                EmailInfo emailInfo = EmailInfoBuilder.create()
                        .setAddresses(toField.getValue()?.toString())
                        .setFrom(null)
                        .addAttachment(emailAttachment)
                        .setCc(ccField.getValue()?.toString())
                        .setBcc(bccField.getValue()?.toString())
                        .setCaption(subjectField.getValue()?.toString())
                        .setBody(bodyField.getValue()?.toString())
                        .setSendInOneMessage(true)
                        .addHeader(new EmailHeader("Reply-To", fromField.getValue().trim()))
                        .build()

                emailService.sendEmailAsync(emailInfo)

            } else {
                EmailInfo emailInfo = EmailInfoBuilder.create()
                        .setAddresses(toField.getValue()?.toString())
                        .setFrom(null)
                        .addAttachment(emailAttachment)
                        .setCc(ccField.getValue()?.toString())
                        .setBcc(bccField.getValue()?.toString())
                        .setCaption(subjectField.getValue()?.toString())
                        .setBody(bodyField.getValue()?.toString())
                        .setSendInOneMessage(true)
                        .build()

                emailService.sendEmailAsync(emailInfo)

            }


            notifications.create()
                    .withCaption(messages.formatMessage(getClass(), "sendDocumentEmailWasSend"))
                    .show();

            closeWithDefaultAction()

        }
    }

    @Subscribe("cancel")
    void onCancelClick(Button.ClickEvent event) {
        closeWithDefaultAction()
    }

}
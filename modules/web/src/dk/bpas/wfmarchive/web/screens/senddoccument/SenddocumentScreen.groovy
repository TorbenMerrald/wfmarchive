package dk.bpas.wfmarchive.web.screens.senddoccument


import com.haulmont.cuba.core.app.EmailService
import com.haulmont.cuba.core.global.*
import com.haulmont.cuba.gui.Notifications
import com.haulmont.cuba.gui.components.*
import com.haulmont.cuba.gui.screen.*
import com.mchange.io.FileUtils
import dk.bpas.wfmarchive.service.DatabaseService
import dk.bpas.wfmarchive.service.MongoService

import javax.inject.Inject

@UiController("wfmarchive_SenddocumentScreen")
@UiDescriptor("senddocument-screen.xml")
class SenddocumentScreen extends Screen {

    def database
    def documentId


    @Inject
    TextField<String> replyToField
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
    @Inject
    DatabaseService databaseService

    @Subscribe
    void onInit(InitEvent event) {
        def currentDatabase = databaseService.getCurrentDatabase()
        def isUseSharedEmail = currentDatabase.isUseSharedEmail
        def sharedEmail = currentDatabase.sharedEmailAddress

        if (isUseSharedEmail && sharedEmail && sharedEmail.trim() != "") {
            // If a shared email is configured and should be used, set it to the replyToField
            replyToField.setValue(sharedEmail)
        } else {
            // If there is no ReplyTo in the session or it is an empty string, use the user's email
            def email = userSessionSource.getUserSession().getUser().getEmail()
            if (email && email.trim() != "") {
                replyToField.setValue(email)
            } else {
                replyToField.setValue("")
            }
        }
        toField.setValue("")
        subjectField.setValue("")
        bodyField.setValue("")
    }

    @Subscribe
    void onAfterShow(AfterShowEvent event) {
        toField.focus()
    }

    @Subscribe("replyToField")
    void onReplyToFieldValueChange(HasValue.ValueChangeEvent<String> event) {
        // Remember the last Reply To email address that the user want's to use
        userSessionSource.userSession.setAttribute("ReplyTo", event.getValue())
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

            if (replyToField.getValue().trim() != "") {

                EmailInfo emailInfo = EmailInfoBuilder.create()
                        .setAddresses(toField.getValue()?.toString())
                        .addAttachment(emailAttachment)
                        .setCc(ccField.getValue()?.toString())
                        .setBcc(bccField.getValue()?.toString())
                        .setCaption(subjectField.getValue()?.toString())
                        .setBody(bodyField.getValue()?.toString())
                        .setSendInOneMessage(true)
                        .addHeader(new EmailHeader("Reply-To", replyToField.getValue().trim()))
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
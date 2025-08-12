package dk.bpas.wfmarchive.web.screens.fileupload

import com.haulmont.addon.sdbmt.MultiTenancyTools
import com.haulmont.cuba.core.global.DataManager
import com.haulmont.cuba.core.global.Messages
import com.haulmont.cuba.gui.Notifications
import com.haulmont.cuba.gui.UiComponents
import com.haulmont.cuba.gui.components.*
import com.haulmont.cuba.gui.model.CollectionContainer
import com.haulmont.cuba.gui.model.CollectionLoader
import com.haulmont.cuba.gui.screen.Screen
import com.haulmont.cuba.gui.screen.Subscribe
import com.haulmont.cuba.gui.screen.UiController
import com.haulmont.cuba.gui.screen.UiDescriptor
import com.haulmont.cuba.gui.upload.FileUploadingAPI
import dk.bpas.wfmarchive.config.WfmArchiveConfig
import dk.bpas.wfmarchive.entity.DocumentFields
import dk.bpas.wfmarchive.entity.DocumentType
import dk.bpas.wfmarchive.service.DatabaseService
import dk.bpas.wfmarchive.service.FileUploadService
import dk.bpas.wfmarchive.web.components.FileUploadFormFactory
import dk.bpas.wfmarchive.web.components.FileUploadFormValidator
import groovy.util.logging.Slf4j

import javax.inject.Inject

@Slf4j
@UiController("wfmarchive_FileuploadScreen")
@UiDescriptor("fileupload-screen.xml")
class FileuploadScreen extends Screen {

    // UI constants moved to FileUploadFormFactory


    @Inject
    FileUploadingAPI fileUploadingAPI
    @Inject
    Notifications notifications
    @Inject
    CollectionContainer<DocumentType> documentTypeDc
    @Inject
    CollectionLoader<DocumentType> documentTypeDl
    @Inject
    DatabaseService databaseService
    @Inject
    FileUploadField uploadField
    @Inject
    VBoxLayout documentTypeFieldsBox
    @Inject
    DataManager dataManager
    @Inject
    Button saveButton
    @Inject
    LookupField<DocumentType> documentTypeField
    @Inject
    GroupBoxLayout uploadForm
    @Inject
    MultiTenancyTools multiTenancyTools
    @Inject
    Messages messages

    // New service dependencies
    @Inject
    FileUploadService fileUploadService
    @Inject
    FileUploadFormFactory fileUploadFormFactory
    @Inject
    FileUploadFormValidator fileUploadFormValidator
    @Inject
    WfmArchiveConfig wfmArchiveConfig
    @Inject
    UiComponents uiComponents

    File file
    // Collection to track dynamically created fields for validation
    private List<Field> dynamicFields = []

    @Subscribe
    void onInit(InitEvent event) {

        saveButton.setEnabled(false)
        uploadField.setPermittedExtensions(wfmArchiveConfig.getPermittedExtensions() as Set<String>)
        uploadField.addValueChangeListener {fieldevent -> checkAllFieldsValid()
        }

    }


    @Subscribe("uploadField")
    void onUploadFieldFileUploadSucceed(FileUploadField.FileUploadSucceedEvent event) {

        file = fileUploadingAPI.getFile(uploadField.getFileId())

    }

    @Subscribe("uploadField")
    void onUploadFieldFileUploadError(UploadField.FileUploadErrorEvent event) {
        notifications.create()
                .withCaption(messages.formatMessage(FileuploadScreen.class, "FileUploadError"))
                .show()
    }


    @Subscribe
    void onBeforeShow(BeforeShowEvent event) {
        documentTypeDl.setParameter("database", databaseService.getCurrentDatabase())
        documentTypeDl.load()
    }

    @Subscribe("documentTypeField")
    void onDocumentTypeFieldValueChange(HasValue.ValueChangeEvent<DocumentType> event) {
        documentTypeFieldsBox.removeAll()
        dynamicFields.clear()

        List<DocumentFields> documentFields = getDocumentFields(event.getValue())

        def focusField

        int n = 0
        for (DocumentFields field : documentFields) {
            HBoxLayout hbox = uiComponents.create(HBoxLayout.NAME)
            hbox.setSpacing(true)

            hbox.add(fileUploadFormFactory.createCaptionLabel(field.description))

            Component inputComponent = fileUploadFormFactory.createInputComponent(field, n == 0, this)

            // Track field for validation if it's a Field component
            if (inputComponent instanceof Field) {
                Field inputField = (Field) inputComponent
                dynamicFields.add(inputField)
                // Add value change listener to trigger validation on field change
                inputField.addValueChangeListener { fieldEvent ->
                    checkAllFieldsValid()
                }
            } else if (inputComponent instanceof HBoxLayout) {
                // For SQL lookup fields that return HBoxLayout, find the actual field
                inputComponent.getComponents().each {comp ->
                    if (comp instanceof Field) {
                        Field inputField = (Field) comp
                        dynamicFields.add(inputField)
                        // Add value change listener to trigger validation on field change
                        inputField.addValueChangeListener { fieldEvent ->
                            checkAllFieldsValid()
                        }
                    }
                }
            }

            hbox.add(inputComponent)

            // Prepare to focus on the first field
            if (n == 0) {
                focusField = inputComponent
            }

            documentTypeFieldsBox.add(hbox)
            n++
        }

        if (focusField) {
            focusField.requestFocus()
        }

        checkAllFieldsValid()
    }


    // Field creation methods have been moved to FileUploadFormFactory


    private List<DocumentFields> getDocumentFields(DocumentType type) {
        return dataManager.load(DocumentFields.class)
                .query("select e from wfmarchive_DocumentFields e where e.documenttype=:documenttype and (e.manual=true) order by e.manualsort")
                .parameter("documenttype", type)
                .view("documentFields-view")
                .list()
    }

    private void checkAllFieldsValid() {
        log.debug("Validating file upload form")

        FileUploadFormValidator.FormValidationResult result =
                fileUploadFormValidator.validateForm(documentTypeField, uploadField, dynamicFields)

        if (result.isValid()) {
            saveButton.setEnabled(true)
            saveButton.requestFocus()
            log.debug("Form validation passed")
        } else {
            saveButton.setEnabled(false)
            log.debug("Form validation failed: {}", result.getAllErrorsAsString())

            // Don't show notifications here - only enable/disable save button
            // User will see validation errors when they try to save
        }
    }


    // Validation methods moved to FileUploadFormValidator


    @Subscribe("cancelButton")
    void onCancelButtonClick(Button.ClickEvent event) {
        cleanupUploadedFile()
        close(WINDOW_CLOSE_ACTION)
    }

    @Subscribe
    void onBeforeClose(BeforeCloseEvent event) {
        if (event.getCloseAction() != WINDOW_COMMIT_AND_CLOSE_ACTION) {
            cleanupUploadedFile()
        }
    }

    private void cleanupUploadedFile() {
        if (file) {
            boolean cleaned = fileUploadService.cleanupUploadedFile(file)
            if (cleaned) {
                file = null
                log.debug("File cleanup successful")
            } else {
                log.warn("File cleanup failed for: {}", file?.absolutePath)
            }
        }
    }

    @Subscribe("saveButton")
    void onSaveButtonClick(Button.ClickEvent event) {
        log.info("Processing file upload for: {}", uploadField.getFileName())

        // Perform final validation and show errors if needed
        FileUploadFormValidator.FormValidationResult validationResult =
                fileUploadFormValidator.validateForm(documentTypeField, uploadField, dynamicFields)

        if (!validationResult.isValid()) {
            // Show validation errors
            notifications.create()
                    .withCaption("Validation Error")
                    .withDescription(validationResult.getAllErrorsAsString())
                    .withType(Notifications.NotificationType.WARNING)
                    .show()

            // Focus on first error field
            if (validationResult.getFirstErrorField()) {
                validationResult.getFirstErrorField().requestFocus()
            }

            log.debug("Save blocked due to validation errors: {}", validationResult.getAllErrorsAsString())
            return
        }

        try {
            def tenantId = multiTenancyTools.getCurrentUserTenantId()
            def archive = databaseService.getCurrentDatabase().getName()
            def documenttype = documentTypeField.getValue()
            def filename = uploadField.getFileName()

            // Collect field values from dynamic fields
            Map<String, Object> fieldValues = [:]
            dynamicFields.each {field ->
                if (field.getValue() != null) {
                    fieldValues.put(field.getId(), field.getValue())
                }
            }

            // Process file upload using the service
            FileUploadService.FileUploadResult result = fileUploadService.processFileUpload(
                    tenantId, archive, documenttype, file, filename, fieldValues
            )

            if (result.success) {
                log.info("File upload successful, document ID: {}", result.documentId)

                // Show success notification
                notifications.create()
                        .withCaption("Success")
                        .withDescription("File uploaded successfully")
                        .withType(Notifications.NotificationType.TRAY)
                        .show()

                // Show any warnings
                if (!result.warningMessages.isEmpty()) {
                    notifications.create()
                            .withCaption("Warnings")
                            .withDescription(result.warningMessages.join("; "))
                            .withType(Notifications.NotificationType.WARNING)
                            .show()
                }

                // Prepare for next upload
                prepareForNewFile()

            } else {
                log.error("File upload failed: {}", result.errorMessage)

                notifications.create()
                        .withCaption("Upload Failed")
                        .withDescription(result.errorMessage)
                        .withType(Notifications.NotificationType.ERROR)
                        .show()
            }

        } catch (Exception e) {
            log.error("Unexpected error during file upload: {}", e.getMessage(), e)

            notifications.create()
                    .withCaption("Error")
                    .withDescription("Unexpected error occurred: " + e.getMessage())
                    .withType(Notifications.NotificationType.ERROR)
                    .show()
        }
    }

    private void prepareForNewFile() {
        // Clear any previous file reference
        file = null
        uploadField.clear()

        // Clear form fields and dynamic field tracking
        documentTypeFieldsBox.removeAll()
        dynamicFields.clear()

        def prevType = documentTypeField.getValue()
        documentTypeField.setValue(null)
        documentTypeField.setValue(prevType)
        uploadField.setValue(null)

        // Handle save button state
        saveButton.setEnabled(false)

        documentTypeField.requestFocus()

        log.debug("Form prepared for new file upload")
    }
}
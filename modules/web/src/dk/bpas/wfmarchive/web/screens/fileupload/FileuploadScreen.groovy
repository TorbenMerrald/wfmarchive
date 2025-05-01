package dk.bpas.wfmarchive.web.screens.fileupload

import com.haulmont.addon.sdbmt.MultiTenancyTools
import com.haulmont.chile.core.datatypes.Datatypes
import com.haulmont.cuba.core.entity.KeyValueEntity
import com.haulmont.cuba.core.global.DataManager
import com.haulmont.cuba.core.global.Scripting
import com.haulmont.cuba.gui.Notifications
import com.haulmont.cuba.gui.Screens
import com.haulmont.cuba.gui.UiComponents
import com.haulmont.cuba.gui.components.*
import com.haulmont.cuba.gui.model.CollectionContainer
import com.haulmont.cuba.gui.model.CollectionLoader
import com.haulmont.cuba.gui.screen.*
import com.haulmont.cuba.gui.upload.FileUploadingAPI
import dk.bpas.wfmarchive.config.ISeriesConfig
import dk.bpas.wfmarchive.config.WfmArchiveConfig
import dk.bpas.wfmarchive.entity.DocumentFields
import dk.bpas.wfmarchive.entity.DocumentType
import dk.bpas.wfmarchive.entity.FieldType
import dk.bpas.wfmarchive.entity.SqlLookupDefinition
import dk.bpas.wfmarchive.service.ArchiveService
import dk.bpas.wfmarchive.service.DatabaseService
import dk.bpas.wfmarchive.web.validation.ScriptValidator
import groovy.sql.Sql
import org.apache.commons.io.FileUtils
import org.apache.tika.Tika
import org.bson.Document

import javax.inject.Inject
import java.time.LocalDate

@UiController("wfmarchive_FileuploadScreen")
@UiDescriptor("fileupload-screen.xml")
class FileuploadScreen extends Screen {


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
    UiComponents uiComponents
    @Inject
    FileUploadField uploadField
    @Inject
    VBoxLayout documentTypeFieldsBox
    @Inject
    DataManager dataManager
    @Inject
    Button saveButton
    @Inject
    Screens screens
    @Inject
    LookupField<DocumentType> documentTypeField
    @Inject
    GroupBoxLayout uploadForm
    @Inject
    WfmArchiveConfig wfmArchiveConfig
    @Inject
    ArchiveService archiveService
    @Inject
    MultiTenancyTools multiTenancyTools

    File file
    @Inject
    Scripting scripting
    @Inject
    ScreenValidation screenValidation
    @Inject
    ISeriesConfig iSeriesConfig

    @Subscribe
    void onInit(InitEvent event) {

        saveButton.setEnabled(false);
        uploadField.setPermittedExtensions(wfmArchiveConfig.getPermittedExtensions() as Set<String>)
        uploadField.addValueChangeListener {fieldevent -> checkAllFieldsValid()
        }

    }


    @Subscribe("uploadField")
    void onUploadFieldFileUploadSucceed(FileUploadField.FileUploadSucceedEvent event) {

        file = fileUploadingAPI.getFile(uploadField.getFileId());

    }

    @Subscribe("uploadField")
    void onUploadFieldFileUploadError(UploadField.FileUploadErrorEvent event) {
        notifications.create()
                .withCaption("File upload error")
                .show();
    }


    @Subscribe
    void onBeforeShow(BeforeShowEvent event) {
        documentTypeDl.setParameter("database", databaseService.getCurrentDatabase())
        documentTypeDl.load()
    }

    @Subscribe("documentTypeField")
    void onDocumentTypeFieldValueChange(HasValue.ValueChangeEvent<DocumentType> event) {
        documentTypeFieldsBox.removeAll();

        List<DocumentFields> documentFields = getDocumentFields(event.getValue());

        def focusField

        int n = 0;
        for (DocumentFields field : documentFields) {
            HBoxLayout hbox = uiComponents.create(HBoxLayout.NAME);
            hbox.setSpacing(true);

            hbox.add(createCaptionLabel(field.description));

            Component inputComponent = createInputComponent(field, n == 0);

            hbox.add(inputComponent);

            // Prepare to focus on the first field
            if (n == 0) {
                focusField = inputComponent
            }

            documentTypeFieldsBox.add(hbox);
            n++;
        }

        if (focusField) {
            focusField.requestFocus()
        }

        checkAllFieldsValid();
    }


    private Label<String> createCaptionLabel(String caption) {
        Label<String> captionLabel = uiComponents.create(Label.TYPE_STRING);
        captionLabel.setValue(caption);
        captionLabel.setWidth("200px");
        return captionLabel;
    }

    private Component createInputComponent(DocumentFields field, boolean isFirst) {

        def docField = dataManager.reload(field, "documentFieldsValidation-view")

        // 1) If we have a sqlLookupDefinition, use a SuggestionPickerField
        if (docField.sqlLookupDefinition) {

            def defn = docField.sqlLookupDefinition

            // (B) Create the SuggestionPickerField for KeyValueEntity
            SuggestionField<KeyValueEntity> suggestionField =
                    uiComponents.create(SuggestionField.of(KeyValueEntity))
            suggestionField.setId(docField.name)
            suggestionField.setRequired(docField.required)
            suggestionField.setWidth("300px")
            // suggestionField.addLookupAction()
            // suggestionField.addClearAction()


            // (C) Set the SearchExecutor to do partial matching
            suggestionField.setSearchExecutor({String searchString, Map<String, Object> searchParams ->
                return loadMatchesFromSql(defn, searchString)
            })


            // (D) Format how the user sees it in the input box (the displayColumn)
            if (defn.displayColumn) {
                //   suggestionField.setFormatter({KeyValueEntity kv ->
                //       return kv.getValue(defn.displayColumn)
                //   })
            }

            // (E) If script-based validation is also needed
            if (field.fieldvalidationscript) {
                def defaultParams = [
                        "tenantId": field.tenantId
                ]
                suggestionField.addValidator(new ScriptValidator(scripting, field.fieldvalidationscript.script, defaultParams))
            }

            if (isFirst && suggestionField instanceof Component.Focusable) {
                ((Component.Focusable) suggestionField).focus()
            }

            return suggestionField
        } else {
            // 2) Otherwise, fallback to the existing TEXT / DOUBLE / DATE logic
            if (field.fieldtype == FieldType.TEXT) {
                TextField<String> textField = uiComponents.create(TextField.TYPE_STRING)
                textField.setId(field.name)
                textField.setRequired(field.required)

                if (field.fieldvalidationscript) {
                    def defaultParams = [
                            "tenantId": field.tenantId
                    ]
                    textField.addValidator(new ScriptValidator(scripting, field.fieldvalidationscript.script, defaultParams))
                }

                textField.addValueChangeListener {
                    checkAllFieldsValid()
                }

                if (isFirst) {
                    textField.setCursorPosition(0)
                }

                return textField
            } else if (field.fieldtype == FieldType.DOUBLE) {
                TextField<Double> doubleField = uiComponents.create(TextField.TYPE_DOUBLE)
                doubleField.setId(field.name)
                doubleField.setRequired(field.required)
                doubleField.setDatatype(Datatypes.get(Double.class))

                if (field.fieldvalidationscript) {
                    def defaultParams = [
                            "tenantId": field.tenantId
                    ]
                    doubleField.addValidator(new ScriptValidator(scripting, field.fieldvalidationscript.script, defaultParams))
                }

                if (isFirst) {
                    doubleField.setCursorPosition(0)
                }

                return doubleField
            } else if (field.fieldtype == FieldType.DATE) {
                DateField<LocalDate> dateField = uiComponents.create(DateField.TYPE_LOCALDATE)
                dateField.setId(field.name)
                dateField.setResolution(DateField.Resolution.DAY)
                dateField.setRequired(field.required)

                if (field.fieldvalidationscript) {
                    def defaultParams = [
                            "tenantId": field.tenantId
                    ]
                    dateField.addValidator(new ScriptValidator(scripting, field.fieldvalidationscript.script, defaultParams))
                }

                return dateField
            }
            throw new IllegalArgumentException("Unsupported field type: " + field.fieldtype)
        }
    }

    private ArrayList<KeyValueEntity> loadMatchesFromSql(SqlLookupDefinition defn, String partial) {

        ArrayList<KeyValueEntity> result = []

        Sql.withInstance(iSeriesConfig.jdbcUrl, iSeriesConfig.userName, iSeriesConfig.password, iSeriesConfig.jdbcDriverClassName) {Sql sql ->

            def rows = sql.rows(defn.sqlQuery)

            rows.each {rowMap ->
                KeyValueEntity kve = new KeyValueEntity()

                // For each column in the row, store it in the KVE
                rowMap.each {key, val ->
                    kve.setValue(key.toString(), val.toString())
                }

                result.add(kve)
            }
        }
        return result
    }

    private List<DocumentFields> getDocumentFields(DocumentType type) {
        return dataManager.load(DocumentFields.class)
                .query("select e from wfmarchive_DocumentFields e where e.documenttype=:documenttype and (e.manual=true) order by e.manualsort")
                .parameter("documenttype", type)
                .view("documentFields-view")
                .list();
    }

    private void checkAllFieldsValid() {
        // Check all individual field conditions
        boolean allFieldsValid = isDocumentTypeSelected() && isUploadFieldValid()

        // Perform screen validation for UI components
        ValidationErrors errors = screenValidation.validateUiComponents(uploadForm)

        // Handle cases where all validations fail or succeed
        if (!errors.isEmpty() || !allFieldsValid) {
            // Merge custom error logic or display validation errors
            screenValidation.showValidationErrors(this, errors)
            saveButton.setEnabled(false)
            if (errors.getFirstComponent()) {
                errors.getFirstComponent().requestFocus()
            }

        } else {
            // Validation passed; proceed with desired operation
            saveButton.setEnabled(true)
            saveButton.requestFocus()
        }
    }


    private boolean isDocumentTypeSelected() {
        return documentTypeField.getValue() != null;
    }

    private boolean isUploadFieldValid() {
        return uploadField.getFileName() != null; // You might have other validation criteria.
    }


    @Subscribe("cancelButton")
    void onCancelButtonClick(Button.ClickEvent event) {
        close(WINDOW_CLOSE_ACTION)
    }

    @Subscribe("saveButton")
    void onSaveButtonClick(Button.ClickEvent event) {

        def tenantId = multiTenancyTools.getCurrentUserTenantId()
        def archive = databaseService.getCurrentDatabase().getName()
        def documenttype = documentTypeField.getValue()
        def filename = uploadField.getFileName()
        Tika tika = new Tika()
        def contenttype = tika.detect(filename)

        Document metaData = new Document()

        uploadForm.getComponents().stream()
                .filter({component -> component instanceof Field
                })
                .forEach({component ->
                    Field<?> field = (Field<?>) component;
                    if (field.getValue() instanceof KeyValueEntity) {
                        KeyValueEntity kve = (KeyValueEntity) field.getValue()
                        metaData.put(field.getId(), kve.getValue(field.sqlLookupDefinition.returnColumn))
                    } else {
                        metaData.put(field.getId(), field.getValue())
                    }
                });

        // Archive using the temporary file which was uploaded, as an input stream can not be in the frontend
        archiveService.AddDocument(tenantId, archive, documenttype, file, filename, contenttype, metaData)

        FileUtils.deleteQuietly(file)

        // close(WINDOW_CLOSE_ACTION)

        // Preparation for a new file after submission
        prepareForNewFile()
    }

    private void prepareForNewFile() {
        // Clear any previous file reference
        file = null
        uploadField.clear()

        // Clear form fields
        documentTypeFieldsBox.removeAll()
        def prevType = documentTypeField.getValue()
        documentTypeField.setValue(null)
        documentTypeField.setValue(prevType)
        uploadField.setValue(null)

        // Handle save button state
        saveButton.setEnabled(false)

        // Optionally reset validations or states
        //notifications.create()
        //        .withCaption("Ready for a new file upload.")
        //        .show()

        documentTypeField.requestFocus()
    }
}
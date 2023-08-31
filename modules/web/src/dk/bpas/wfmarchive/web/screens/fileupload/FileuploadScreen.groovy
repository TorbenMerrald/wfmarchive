package dk.bpas.wfmarchive.web.screens.fileupload

import com.haulmont.addon.sdbmt.MultiTenancyTools
import com.haulmont.chile.core.datatypes.Datatypes
import com.haulmont.cuba.core.global.DataManager
import com.haulmont.cuba.gui.Notifications
import com.haulmont.cuba.gui.Screens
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
import dk.bpas.wfmarchive.entity.FieldType
import dk.bpas.wfmarchive.service.ArchiveService
import dk.bpas.wfmarchive.service.DatabaseService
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

        int n = 0;
        for (DocumentFields field : documentFields) {
            HBoxLayout hbox = uiComponents.create(HBoxLayout.NAME);
            hbox.setSpacing(true);

            hbox.add(createCaptionLabel(field.description));

            Component inputComponent = createInputComponent(field, n == 0);
            hbox.add(inputComponent);

            documentTypeFieldsBox.add(hbox);
            n++;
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
        // Field Type: TEXT
        if (field.fieldtype == FieldType.TEXT) {
            TextField<String> textField = uiComponents.create(TextField.TYPE_STRING);
            textField.setId(field.name);
            textField.setRequired(field.required);
            if (field.required) {
                textField.setInputPrompt("The field is required");
            }

            textField.addValueChangeListener({fieldevent -> checkAllFieldsValid()
            });

            if (isFirst) {
                textField.setCursorPosition(0);
            }

            return textField;
        }

        // Field Type: DOUBLE
        else if (field.fieldtype == FieldType.DOUBLE) {
            TextField<Double> doubleField = uiComponents.create(TextField.TYPE_DOUBLE);
            doubleField.setId(field.name);
            doubleField.setRequired(field.required);
            if (field.required) {
                doubleField.setInputPrompt("The field is required");
            }
            doubleField.setDatatype(Datatypes.get(Double.class));

            if (isFirst) {
                doubleField.setCursorPosition(0);
            }

            return doubleField;
        }

        // Field Type: DATE
        else if (field.fieldtype == FieldType.DATE) {
            DateField<LocalDate> dateField = uiComponents.create(DateField.TYPE_LOCALDATE);
            dateField.setId(field.name);
            dateField.setResolution(DateField.Resolution.DAY);
            dateField.setRequired(field.required);
            if (field.required) {
                dateField.setRequiredMessage("The field is required");
            }

            return dateField;
        }

        // For unsupported field types, either return null or throw an exception.
        throw new IllegalArgumentException("Unsupported field type: " + field.fieldtype);
    }


    private List<DocumentFields> getDocumentFields(DocumentType type) {
        return dataManager.load(DocumentFields.class)
                .query("select e from wfmarchive_DocumentFields e where e.documenttype=:documenttype and (e.manual=true or e.required=true) order by e.manualsort")
                .parameter("documenttype", type)
                .view("documentFields-view")
                .list();
    }

    private void checkAllFieldsValid() {
        boolean allFieldsValid = isDocumentTypeSelected() && isUploadFieldValid() && areAllFieldsInUploadFormValid();
        saveButton.setEnabled(allFieldsValid);
    }

    private boolean isDocumentTypeSelected() {
        return documentTypeField.getValue() != null;
    }

    private boolean isUploadFieldValid() {
        return uploadField.getFileName() != null; // You might have other validation criteria.
    }

    private boolean areAllFieldsInUploadFormValid() {
        return uploadForm.getOwnComponents().stream()
                .filter({component -> component instanceof Field
                })
                .allMatch({component -> ((Field<?>) component).isValid()
                });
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

/*
        documentTypeFieldsBox.getOwnComponents().each {component ->
            if (component instanceof Field) {
                Field<?> field = (Field<?>) component;
                metaData.put(field.getId(), field.getValue())
            }
        }
*/

        uploadForm.getComponents().stream()
                .filter({component -> component instanceof Field
                })
                .forEach({component ->
                    Field<?> field = (Field<?>) component;
                    metaData.put(field.getId(), field.getValue())
                });

        // Archive using the temporary file which was uploaded, as an input stream can not be in the frontend
        archiveService.AddDocument(tenantId, archive, documenttype, file, filename, contenttype, metaData)

        FileUtils.deleteQuietly(file)

        close(WINDOW_CLOSE_ACTION)
    }


}
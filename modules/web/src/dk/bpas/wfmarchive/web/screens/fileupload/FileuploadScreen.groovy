package dk.bpas.wfmarchive.web.screens.fileupload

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
import dk.bpas.wfmarchive.entity.DocumentType
import dk.bpas.wfmarchive.service.DatabaseService

import javax.inject.Inject

@UiController("wfmarchive_FileuploadScreen")
@UiDescriptor("fileupload-screen.xml")
class FileuploadScreen extends Screen {


    //  @Inject
    //  FileUploadField uploadField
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
    VBoxLayout documentTypeFields
    @Inject
    FileUploadField uploadField

    @Subscribe("uploadField")
    void onUploadFieldFileUploadSucceed(FileUploadField.FileUploadSucceedEvent event) {
        File file = fileUploadingAPI.getFile(uploadField.getFileId());
        if (file != null) {
            notifications.create()
                    .withCaption("File is uploaded to temporary storage at " + file.getAbsolutePath())
                    .show();
        }

//        FileDescriptor fd = uploadField.getFileDescriptor();
//        try {
//            fileUploadingAPI.putFileIntoStorage(uploadField.getFileId(), fd);
//        } catch (FileStorageException e) {
//            throw new RuntimeException("Error saving file to FileStorage", e);
//        }
//        dataManager.commit(fd);

        notifications.create()
                .withCaption("Uploaded file: " + uploadField.getFileName())
                .show();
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

        documentTypeFields.each {vBoxLayout ->
            vBoxLayout.removeAll()
        }

        event.getValue().documentfields.each {field ->
            TextField textField = uiComponents.create(TextField.class)
            textField.id = field.name
            textField.caption = field.description
            textField.required = field.required
            documentTypeFields.add(textField)
        }


    }


}
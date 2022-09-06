package dk.bpas.wfmarchive.web.screens.documenttype

import com.haulmont.cuba.core.global.Messages
import com.haulmont.cuba.gui.Dialogs
import com.haulmont.cuba.gui.Notifications
import com.haulmont.cuba.gui.ScreenBuilders
import com.haulmont.cuba.gui.components.Action
import com.haulmont.cuba.gui.components.ActionsAwareDialogFacet
import com.haulmont.cuba.gui.components.Button
import com.haulmont.cuba.gui.components.Frame
import com.haulmont.cuba.gui.components.GroupTable
import com.haulmont.cuba.gui.components.actions.BaseAction
import com.haulmont.cuba.gui.model.CollectionLoader
import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.DocumentType
import dk.bpas.wfmarchive.service.DatabaseService
import dk.bpas.wfmarchive.service.DocumentTypeService
import dk.bpas.wfmarchive.web.screens.documentfields.DocumentAllFieldsBrowse

import javax.inject.Inject
import javax.inject.Named

@UiController("wfmarchive_DocumentType.browse")
@UiDescriptor("document-type-browse.xml")
@LookupComponent("documentTypeTable")
class DocumentTypeBrowse extends StandardLookup<DocumentType> {

    @Inject
    CollectionLoader<DocumentType> documentTypeCollectionDl
    @Inject
    DatabaseService databaseService
    @Inject
    GroupTable<DocumentType> documentTypeTable
    @Inject
    ScreenBuilders screenBuilders
    @Inject
    DocumentTypeService documentTypeService
    @Inject
    Notifications notifications
    @Inject
    Dialogs dialogs
    @Inject
    Messages messages


    @Subscribe("documentTypeTableVerifyAllFieldsBtn")
    void onDocumentTypeTableVerifyAllFieldsBtnClick(Button.ClickEvent event) {
        screenBuilders.screen(this)
                .withScreenClass(DocumentAllFieldsBrowse.class)
                .build()
                .show()
    }

    @Subscribe("documentTypeTable.create")
    void onDocumentTypeTableCreate(Action.ActionPerformedEvent event) {

        screenBuilders.editor(documentTypeTable)
                .newEntity()
                .withInitializer({documentType ->
                    documentType.database = databaseService.getCurrentDatabase()
                })
                .build()
                .show()

    }


    @Subscribe("documentTypeTable.copy")
    void onDocumentTypeTableCopy(Action.ActionPerformedEvent event) {

        DocumentType documentType = documentTypeTable.getSingleSelected()

        if (documentType) {

            if (documentTypeService.CopyDocumentType(documentType)) {
                documentTypeCollectionDl.load()
            } else {
                notifications.create(Notifications.NotificationType.TRAY).withCaption("Unable to copy documenttype!").show();
            }

        }

    }

    @Subscribe("documentTypeTable.createRestMapping")
    void onDocumentTypeTableCreateRestMapping(Action.ActionPerformedEvent event) {

        DocumentType documentType = documentTypeTable.getSingleSelected()

        if (documentType) {

            try {
                if (documentTypeService.CreateRestMapping(documentType)) {

                    dialogs.createMessageDialog(Dialogs.MessageType.CONFIRMATION)
                            .withCaption(messages.getMessage(getClass(), "createRestMappingCaption"))
                            .withMessage(messages.getMessage(getClass(), "createRestMappingSuccessFull"))
                            .show()
                    
                } else {

                    dialogs.createMessageDialog(Dialogs.MessageType.WARNING)
                            .withCaption(messages.getMessage(getClass(), "createRestMappingCaption"))
                            .withMessage(messages.getMessage(getClass(), "createRestMappingWarning"))
                            .show()

                }
            } catch (Exception e) {

                dialogs.createMessageDialog(Dialogs.MessageType.WARNING)
                        .withCaption(messages.getMessage(getClass(), "createRestMappingCaption"))
                        .withMessage(messages.getMessage(getClass(), e.getMessage()))
                        .show()

            }


        }

    }

    @Subscribe
    void onBeforeShow(BeforeShowEvent event) {

        documentTypeCollectionDl.setParameter("database", databaseService.getCurrentDatabase())
        documentTypeCollectionDl.load()

    }


}
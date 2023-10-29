package dk.bpas.wfmarchive.web.screens.documenttype

import com.haulmont.cuba.core.global.Messages
import com.haulmont.cuba.gui.ScreenBuilders
import com.haulmont.cuba.gui.components.*
import com.haulmont.cuba.gui.model.CollectionPropertyContainer
import com.haulmont.cuba.gui.model.DataContext
import com.haulmont.cuba.gui.model.InstanceContainer
import com.haulmont.cuba.gui.model.InstanceLoader
import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.ArchivingEvents
import dk.bpas.wfmarchive.entity.DocumentType
import dk.bpas.wfmarchive.entity.DocumentTypeAccessRole
import dk.bpas.wfmarchive.service.ArchiveService
import dk.bpas.wfmarchive.service.DatabaseService
import dk.bpas.wfmarchive.service.DocumentTypeService
import dk.bpas.wfmarchive.web.screens.archivingevents.ArchivingEventsEdit
import groovy.util.logging.Slf4j

import javax.inject.Inject
import java.time.LocalDate

@UiController("wfmarchive_DocumentType.edit")
@UiDescriptor("document-type-edit.xml")
@EditedEntityContainer("documentTypeDc")
@LoadDataBeforeShow
@Slf4j
class DocumentTypeEdit extends StandardEditor<DocumentType> {


    @Inject
    Table<ArchivingEvents> archivingeventsTable
    @Inject
    ScreenBuilders screenBuilders
    @Inject
    InstanceContainer<DocumentType> documentTypeDc
    @Inject
    DatabaseService databaseService
    @Inject
    TextField<Integer> deleteaftermonthsField
    @Inject
    TextField<LocalDate> deleteafterdate
    @Inject
    ArchiveService archiveService
    @Inject
    ScreenValidation screenValidation
    @Inject
    Messages messages
    @Inject
    DocumentTypeService documentTypeService
    @Inject
    CollectionPropertyContainer<DocumentTypeAccessRole> documenttypeaccessDc
    @Inject
    Table<DocumentTypeAccessRole> documenttypeaccessTable
    @Inject
    InstanceLoader<DocumentType> documentTypeDl
    @Inject
    DataContext dataContext

    @Subscribe("archivingeventsTable.edit")
    void onArchivingeventsTableEdit(Action.ActionPerformedEvent event) {

        DocumentType item = documentTypeDc.getItem()

        ArchivingEventsEdit screen = screenBuilders.editor(archivingeventsTable)
                .withScreenClass(ArchivingEventsEdit.class)
                .build()

        screen.setParentDocumenttype(item)

        screen.show()

    }

    @Subscribe("archivingeventsTable.create")
    void onArchivingeventsTableCreate(Action.ActionPerformedEvent event) {

        DocumentType item = documentTypeDc.getItem()

        ArchivingEventsEdit screen = screenBuilders.editor(archivingeventsTable)
                .withScreenClass(ArchivingEventsEdit.class)
                .newEntity()
                .build()

        screen.setParentDocumenttype(item)
        screen.show()

    }

    @Subscribe
    void onInitEntity(InitEntityEvent<DocumentType> event) {
        event.getEntity().database = databaseService.getCurrentDatabase()
    }

    @Subscribe("deleteaftermonthsField")
    void onDeleteaftermonthsFieldValueChange(HasValue.ValueChangeEvent<Integer> event) {
        if (event.getValue() != null) {
            def deleteBefore = archiveService.calculatedCutOffDate(event.getValue())
            deleteafterdate.setValue(deleteBefore)
        }
    }

    @Subscribe
    void onBeforeShow(BeforeShowEvent event) {

        if (getEditedEntity().deleteaftermonths != null) {
            def deleteBefore = archiveService.calculatedCutOffDate(getEditedEntity().deleteaftermonths.toLong())
            deleteafterdate.setValue(deleteBefore)
        }

    }

    @Override
    protected void validateAdditionalRules(ValidationErrors errors) {
        DocumentType entity = getEditedEntity();
        if (entity.deleteolddocs && entity.deleteaftermonths < 24) {
            errors.add(deleteaftermonthsField, messages.getMessage(getClass(), "deleteAfMonthsAboveLimit"));
        }
    }

    @Subscribe("createRole")
    void onCreateRoleClick(Button.ClickEvent event) {
        documentTypeService.createDocumentTypeRole(getEditedEntity());

        // Commit created changes to the database
        dataContext.commit();

        // Reload the data into the data container
        documentTypeDl.load();
    }


}
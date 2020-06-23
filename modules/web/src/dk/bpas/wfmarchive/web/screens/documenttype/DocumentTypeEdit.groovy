package dk.bpas.wfmarchive.web.screens.documenttype

import com.haulmont.cuba.gui.ScreenBuilders
import com.haulmont.cuba.gui.components.Action
import com.haulmont.cuba.gui.components.Table
import com.haulmont.cuba.gui.model.InstanceContainer
import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.ArchivingEvents
import dk.bpas.wfmarchive.entity.Database
import dk.bpas.wfmarchive.entity.DocumentType
import dk.bpas.wfmarchive.entity.Mapping
import dk.bpas.wfmarchive.service.DatabaseService
import dk.bpas.wfmarchive.web.screens.archivingevents.ArchivingEventsEdit
import dk.bpas.wfmarchive.web.screens.mappingfields.MappingFieldsEdit

import javax.inject.Inject

@UiController("wfmarchive_DocumentType.edit")
@UiDescriptor("document-type-edit.xml")
@EditedEntityContainer("documentTypeDc")
@LoadDataBeforeShow
class DocumentTypeEdit extends StandardEditor<DocumentType> {

    @Inject
    Table<ArchivingEvents> archivingeventsTable
    @Inject
    ScreenBuilders screenBuilders
    @Inject
    InstanceContainer<DocumentType> documentTypeDc
    @Inject
    DatabaseService databaseService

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



}
package dk.bpas.wfmarchive.web.screens.archivingevents

import com.haulmont.cuba.gui.ScreenBuilders
import com.haulmont.cuba.gui.components.Action
import com.haulmont.cuba.gui.components.HasValue
import com.haulmont.cuba.gui.components.LookupPickerField
import com.haulmont.cuba.gui.model.CollectionLoader
import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.ArchivingEvents
import dk.bpas.wfmarchive.entity.DocumentFields
import dk.bpas.wfmarchive.entity.DocumentType
import dk.bpas.wfmarchive.web.screens.documentfields.DocumentFieldsBrowse
import org.slf4j.Logger

import javax.inject.Inject

@UiController("wfmarchive_ArchivingEvents.edit")
@UiDescriptor("archiving-events-edit.xml")
@EditedEntityContainer("archivingEventsDc")
@LoadDataBeforeShow
class ArchivingEventsEdit extends StandardEditor<ArchivingEvents> {


    @Inject
    CollectionLoader<DocumentFields> documentFieldsDl

    DocumentType parentDocumenttype

    @Inject
    Logger log
    @Inject
    ScreenBuilders screenBuilders

    @Inject
    LookupPickerField<DocumentFields> keyfieldField
    @Inject
    LookupPickerField<DocumentFields> descfieldField
    @Inject
    LookupPickerField<DocumentFields> orgfieldField
    @Inject
    CollectionLoader<DocumentFields> documentFieldsRequiredDl


    @Subscribe
    void onBeforeShow(BeforeShowEvent event) {


        if (parentDocumenttype == null)
            throw new IllegalStateException("parentDocumenttype parameter is null");

        documentFieldsDl.setParameter("parentDocumenttype", parentDocumenttype)
        documentFieldsDl.load()
        documentFieldsRequiredDl.setParameter("parentDocumenttype", parentDocumenttype)
        documentFieldsRequiredDl.load()

    }


    @Subscribe("keyfieldField")
    void onKeyfieldFieldValueChange(HasValue.ValueChangeEvent<DocumentFields> event) {
        DocumentFields documentFields = event.getValue();
        if (documentFields != null) {
            if (documentFields.isarray) {
                getEditedEntity().isarray = true
            } else {
                getEditedEntity().isarray = false
            }
        }
    }

    @Subscribe("keyfieldField.clear")
    void onKeyfieldFieldClear(Action.ActionPerformedEvent event) {
        getEditedEntity().keyfield = null
        getEditedEntity().isarray = false
    }

    @Subscribe("keyfieldField.lookup")
    void onKeyfieldFieldLookup(Action.ActionPerformedEvent event) {

        // Manually calling the lookup screen
        DocumentFieldsBrowse screen = screenBuilders.lookup(keyfieldField)
                .withScreenClass(DocumentFieldsBrowse.class)
                .build()

        screen.setRequiredField(true)
        // Setting the destination to use for filtering the fields
        screen.setDocumentType(parentDocumenttype)
        screen.show()

    }

    @Subscribe("descfieldField.lookup")
    void onDescfieldFieldLookup(Action.ActionPerformedEvent event) {

        // Manually calling the lookup screen
        DocumentFieldsBrowse screen = screenBuilders.lookup(descfieldField)
                .withScreenClass(DocumentFieldsBrowse.class)
                .build()

        screen.setRequiredField(false)
        // Setting the destination to use for filtering the fields
        screen.setDocumentType(parentDocumenttype)
        screen.show()

    }

    @Subscribe("orgfieldField.lookup")
    void onOrgfieldFieldLookup(Action.ActionPerformedEvent event) {
        // Manually calling the lookup screen
        DocumentFieldsBrowse screen = screenBuilders.lookup(orgfieldField)
                .withScreenClass(DocumentFieldsBrowse.class)
                .build()

        screen.setRequiredField(true)
        // Setting the destination to use for filtering the fields
        screen.setDocumentType(parentDocumenttype)
        screen.show()
    }

}
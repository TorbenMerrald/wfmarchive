package dk.bpas.wfmarchive.web.screens.restmappingfields

import com.haulmont.cuba.gui.ScreenBuilders
import com.haulmont.cuba.gui.actions.picker.LookupAction
import com.haulmont.cuba.gui.components.Action
import com.haulmont.cuba.gui.components.LookupPickerField
import com.haulmont.cuba.gui.model.CollectionLoader
import com.haulmont.cuba.gui.model.InstanceLoader
import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.*
import dk.bpas.wfmarchive.web.screens.documentfields.DocumentFieldsBrowse
import dk.bpas.wfmarchive.web.screens.restfields.RestFieldsBrowse
import org.slf4j.Logger

import javax.inject.Inject
import javax.inject.Named

@UiController("wfmarchive_RestMappingFields.edit")
@UiDescriptor("rest-mapping-fields-edit.xml")
@EditedEntityContainer("restMappingFieldsDc")
@LoadDataBeforeShow
class RestMappingFieldsEdit extends StandardEditor<RestMappingFields> {


    @Inject
    Logger log

    DocumentType parentDocumenttype
    Rest parentRest
    @Inject
    CollectionLoader<RestFields> restfieldsDl
    @Inject
    CollectionLoader<DocumentFields> documentFieldsDl
    @Inject
    InstanceLoader<RestMappingFields> restMappingFieldsDl
    @Inject
    ScreenBuilders screenBuilders

    @Inject
    LookupPickerField<DocumentFields> documentfieldField
  
    @Inject
    LookupPickerField<RestFields> restFieldsField

    @Subscribe
    void onBeforeShow(BeforeShowEvent event) {

        if (parentRest == null)
            throw new IllegalStateException("parentRest parameter is null");

        if (parentDocumenttype == null)
            throw new IllegalStateException("parentDocumenttype parameter is null");

        restfieldsDl.setParameter("parentRest", parentRest)
        restfieldsDl.load()

        documentFieldsDl.setParameter("parentDocumenttype", parentDocumenttype)
        documentFieldsDl.load()

        restMappingFieldsDl.load()
    }


    @Subscribe("documentfieldField.lookup")
    void onDocumentfieldFieldLookup(Action.ActionPerformedEvent event) {

        // Manually calling the lookup screen
        DocumentFieldsBrowse screen = screenBuilders.lookup(documentfieldField)
                .withScreenClass(DocumentFieldsBrowse.class)
                .build()

        // Setting the destination to use for filtering the fields
        screen.setDocumentType(parentDocumenttype)
        screen.show()
    }

    @Subscribe("restFieldsField.lookup")
    void onRestFieldsFieldLookup(Action.ActionPerformedEvent event) {
        // Manually calling the lookup screen
        RestFieldsBrowse screen = screenBuilders.lookup(restFieldsField)
                .withScreenClass(RestFieldsBrowse.class)
                .build()

        // Setting the destination to use for filtering the fields
        screen.setRest(parentRest)
        screen.show()
    }

}
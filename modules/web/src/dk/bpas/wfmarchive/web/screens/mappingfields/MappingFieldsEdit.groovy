package dk.bpas.wfmarchive.web.screens.mappingfields

import com.haulmont.cuba.gui.ScreenBuilders
import com.haulmont.cuba.gui.components.Action
import com.haulmont.cuba.gui.components.LookupPickerField
import com.haulmont.cuba.gui.screen.EditedEntityContainer
import com.haulmont.cuba.gui.screen.StandardEditor
import com.haulmont.cuba.gui.screen.Subscribe
import com.haulmont.cuba.gui.screen.UiController
import com.haulmont.cuba.gui.screen.UiDescriptor
import dk.bpas.wfmarchive.entity.*
import dk.bpas.wfmarchive.web.screens.documentfields.DocumentFieldsBrowse
import dk.bpas.wfmarchive.web.screens.xmltags.XmlTagsBrowse
import org.slf4j.Logger

import javax.inject.Inject

@UiController("wfmarchive_MappingFields.edit")
@UiDescriptor("mapping-fields-edit.xml")
@EditedEntityContainer("mappingFieldsDc")
class MappingFieldsEdit extends StandardEditor<MappingFields> {

    DocumentType parentDocumenttype
    Xml parentXml

    @Inject
    Logger log

    @Inject
    ScreenBuilders screenBuilders

    @Inject
    LookupPickerField<DocumentFields> documentfieldField

    @Inject
    LookupPickerField<XmlTags> xmltagField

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

    @Subscribe("xmltagField.lookup")
    void onXmltagFieldLookup(Action.ActionPerformedEvent event) {

        // Manually calling the lookup screen
        XmlTagsBrowse screen = screenBuilders.lookup(xmltagField)
                .withScreenClass(XmlTagsBrowse.class)
                .build()

        // Setting the destination to use for filtering the fields
        screen.setXml(parentXml)
        screen.show()

    }


}
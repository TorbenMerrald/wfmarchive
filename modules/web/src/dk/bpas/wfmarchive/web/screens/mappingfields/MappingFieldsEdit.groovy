package dk.bpas.wfmarchive.web.screens.mappingfields

import com.haulmont.cuba.gui.components.HasValue
import com.haulmont.cuba.gui.model.CollectionContainer
import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.DocumentFields
import dk.bpas.wfmarchive.entity.DocumentType
import dk.bpas.wfmarchive.entity.MappingFields

import javax.inject.Inject

@UiController("wfmarchive_MappingFields.edit")
@UiDescriptor("mapping-fields-edit.xml")
@EditedEntityContainer("mappingFieldsDc")
@LoadDataBeforeShow
class MappingFieldsEdit extends StandardEditor<MappingFields> {
    @Inject
    CollectionContainer<DocumentType> documentTypeCol

    @Subscribe("documentfieldField")
    void onDocumentfieldFieldValueChange(HasValue.ValueChangeEvent<DocumentFields> event) {
        if (event.getValue() != null) {
            documentTypeCol.setParameter("documenttype", event.getValue().documenttype);
        } else {
            documentTypeCol.removeParameter("documenttype");
        }
        documentTypeCol.load();
    }
}
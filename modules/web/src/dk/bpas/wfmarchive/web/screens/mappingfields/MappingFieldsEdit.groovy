package dk.bpas.wfmarchive.web.screens.mappingfields

import com.haulmont.cuba.gui.components.HasValue
import com.haulmont.cuba.gui.model.CollectionContainer
import com.haulmont.cuba.gui.model.CollectionLoader
import com.haulmont.cuba.gui.model.DataComponents
import com.haulmont.cuba.gui.model.InstanceContainer
import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.DocumentFields
import dk.bpas.wfmarchive.entity.DocumentType
import dk.bpas.wfmarchive.entity.Mapping
import dk.bpas.wfmarchive.entity.MappingFields
import dk.bpas.wfmarchive.entity.XmlTags

import javax.inject.Inject

@UiController("wfmarchive_MappingFields.edit")
@UiDescriptor("mapping-fields-edit.xml")
@EditedEntityContainer("mappingFieldsDc")
class MappingFieldsEdit extends StandardEditor<MappingFields> {

    @Inject
    CollectionLoader<DocumentFields> documentFieldsDl

    @Inject
    CollectionLoader<XmlTags> xmlTagsDl
    @Inject
    DataComponents dataComponents

    @Inject
    InstanceContainer<MappingFields> mappingFieldsDc

    @Subscribe
    void onBeforeShow(BeforeShowEvent event) {

        CollectionLoader<DocumentFields> loader =  dataComponents.createCollectionLoader()
        loader.setQuery("select e from wfmarchive_DocumentFields e")

        MappingFields mappingFields = (MappingFields) this.getEditedEntity()
        documenttypeFieldsDc
        documentFieldsDl.setQuery()
        documentFieldsDl.setParameter("documenttype", mappingFields.mapping.documenttype)
        documentFieldsDl.load()
        xmlTagsDl.setParameter("xml", mappingFields.mapping.xml)
        xmlTagsDl.load()

    }

  /*  @Subscribe("documentfieldField")
    void onDocumentfieldFieldValueChange(HasValue.ValueChangeEvent<DocumentFields> event) {
        if (event.getValue() != null) {
            documentTypeCol.setParameter("documenttype", event.getValue().documenttype);
        } else {
            documentTypeCol.removeParameter("documenttype");
        }
        documentTypeCol.load();
    }*/
}
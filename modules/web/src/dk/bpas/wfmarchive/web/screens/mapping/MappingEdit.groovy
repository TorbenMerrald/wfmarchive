package dk.bpas.wfmarchive.web.screens.mapping

import com.haulmont.cuba.gui.ScreenBuilders
import com.haulmont.cuba.gui.components.Action
import com.haulmont.cuba.gui.components.Table
import com.haulmont.cuba.gui.model.CollectionLoader
import com.haulmont.cuba.gui.model.InstanceContainer
import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.Database
import dk.bpas.wfmarchive.entity.DocumentType
import dk.bpas.wfmarchive.entity.Mapping
import dk.bpas.wfmarchive.entity.MappingFields
import dk.bpas.wfmarchive.entity.Xml
import dk.bpas.wfmarchive.service.DatabaseService
import dk.bpas.wfmarchive.web.screens.mappingfields.MappingFieldsEdit

import javax.inject.Inject

@UiController("wfmarchive_Mapping.edit")
@UiDescriptor("mapping-edit.xml")
@EditedEntityContainer("mappingDc")
@LoadDataBeforeShow
class MappingEdit extends StandardEditor<Mapping> {

    @Inject
    ScreenBuilders screenBuilders
    @Inject
    InstanceContainer<Mapping> mappingDc
    @Inject
    Table<MappingFields> mappingfieldsTable

    @Subscribe("mappingfieldsTable.edit")
    void onMappingfieldsTableEdit(Action.ActionPerformedEvent event) {

        Mapping item = mappingDc.getItem()

        MappingFieldsEdit screen = screenBuilders.editor(mappingfieldsTable)
                .withScreenClass(MappingFieldsEdit.class)
                .build()

        screen.setParentDocumenttype(item.documenttype)
        screen.setParentXml(item.xml)

        screen.show()

    }
    @Subscribe("mappingfieldsTable.create")
    void onMappingfieldsTableCreate1(Action.ActionPerformedEvent event) {
        Mapping item = mappingDc.getItem()

        MappingFieldsEdit screen = screenBuilders.editor(mappingfieldsTable)
                .withScreenClass(MappingFieldsEdit.class)
                .newEntity()
                .build()

        screen.setParentDocumenttype(item.documenttype)
        screen.setParentXml(item.xml)
        screen.show()
    }


    @Inject
    CollectionLoader<DocumentType> documentTypeDl
    @Inject
    CollectionLoader<Xml> xmlDl


    @Subscribe
    void onBeforeShow(BeforeShowEvent event) {

        Database database = databaseService.getCurrentDatabase()

        documentTypeDl.setParameter("database", database)
        documentTypeDl.load()
        xmlDl.setParameter("database", database)
        xmlDl.load()

    }


    @Inject
    DatabaseService databaseService

    @Subscribe
    void onInitEntity(InitEntityEvent<DocumentType> event) {
        event.getEntity().database = databaseService.getCurrentDatabase()
    }


}
package dk.bpas.wfmarchive.web.screens.restmapping

import com.haulmont.cuba.gui.ScreenBuilders
import com.haulmont.cuba.gui.components.Action
import com.haulmont.cuba.gui.components.Table
import com.haulmont.cuba.gui.model.CollectionLoader
import com.haulmont.cuba.gui.model.InstanceContainer
import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.*
import dk.bpas.wfmarchive.service.DatabaseService
import dk.bpas.wfmarchive.web.screens.restmappingfields.RestMappingFieldsEdit

import javax.inject.Inject

@UiController("wfmarchive_RestMapping.edit")
@UiDescriptor("rest-mapping-edit.xml")
@EditedEntityContainer("restMappingDc")
@LoadDataBeforeShow
class RestMappingEdit extends StandardEditor<RestMapping> {


    @Inject
    DatabaseService databaseService

    @Inject
    CollectionLoader<DocumentType> documentTypeDl
    @Inject
    InstanceContainer<RestMapping> restMappingDc
    @Inject
    ScreenBuilders screenBuilders
    @Inject
    Table<RestMappingFields> restmappingfieldsTable
    @Inject
    CollectionLoader<Rest> restDl


    @Subscribe
    void onInitEntity(InitEntityEvent<DocumentType> event) {
        event.getEntity().database = databaseService.getCurrentDatabase()
    }


    @Subscribe("restmappingfieldsTable.edit")
    void onRestmappingfieldsTableEdit(Action.ActionPerformedEvent event) {

        RestMapping item = restMappingDc.getItem()

        RestMappingFieldsEdit screen = screenBuilders.editor(restmappingfieldsTable)
                .withScreenClass(RestMappingFieldsEdit.class)
                .build()

        screen.setParentDocumenttype(item.documenttype)
        screen.setParentRest(item.rest)

        screen.show()

    }

    @Subscribe("restmappingfieldsTable.create")
    void onRestmappingfieldsTableCreate(Action.ActionPerformedEvent event) {
        RestMapping item = restMappingDc.getItem()

        RestMappingFieldsEdit screen = screenBuilders.editor(restmappingfieldsTable)
                .withScreenClass(RestMappingFieldsEdit.class)
                .newEntity()
                .build()

        screen.setParentDocumenttype(item.documenttype)
        screen.setParentRest(item.rest)
        screen.show()
    }


    @Subscribe
    void onBeforeShow(BeforeShowEvent event) {

        Database database = databaseService.getCurrentDatabase()

        documentTypeDl.setParameter("database", database)
        documentTypeDl.load()
        restDl.setParameter("database", database)
        restDl.load()

    }


}
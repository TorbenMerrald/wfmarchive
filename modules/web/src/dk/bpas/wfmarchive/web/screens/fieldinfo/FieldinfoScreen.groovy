package dk.bpas.wfmarchive.web.screens.fieldinfo

import com.haulmont.cuba.core.entity.KeyValueEntity
import com.haulmont.cuba.core.global.MessageTools
import com.haulmont.cuba.core.global.Messages
import com.haulmont.cuba.core.global.ValueLoadContext
import com.haulmont.cuba.gui.components.DataGrid
import com.haulmont.cuba.gui.model.KeyValueCollectionContainer
import com.haulmont.cuba.gui.screen.Install
import com.haulmont.cuba.gui.screen.LoadDataBeforeShow
import com.haulmont.cuba.gui.screen.Screen
import com.haulmont.cuba.gui.screen.Subscribe
import com.haulmont.cuba.gui.screen.Target
import com.haulmont.cuba.gui.screen.UiController
import com.haulmont.cuba.gui.screen.UiDescriptor
import dk.bpas.wfmarchive.service.MongoService
import org.bson.Document

import javax.inject.Inject
import java.text.SimpleDateFormat

@UiController("wfmarchive_FieldinfoScreen")
@UiDescriptor("fieldinfo-screen.xml")
@LoadDataBeforeShow
class FieldinfoScreen extends Screen {

    String database
    String documentid

    @Inject
    KeyValueCollectionContainer fieldValuesDc

    @Inject
    MongoService mongoService
    @Inject
    DataGrid fieldsDataGrid
    @Inject
    MessageTools messageTools
    @Inject
    Messages messages

    @Install(to = "fieldValuesDl", target = Target.DATA_LOADER)
    private List<KeyValueEntity> fieldValuesDlLoadDelegate(ValueLoadContext valueLoadContext) {

        List<KeyValueEntity> keyValueEntityList = []

        // Get this 1 document
        Document doc = mongoService.getMongoDataOne(database, documentid)

        if (!doc) {
            throw new RuntimeException("The documentid was not found in the database")
        }

        // Only interested in the metadata
        Document metaData = doc.get("metadata")

        metaData.keySet().each {key ->

            // Objektets type
            def o = metaData.get(key)

            KeyValueEntity entity = new KeyValueEntity()

            entity.setValue("Name", key)
            entity.setValue("Datatype", o.getClass().getSimpleName())

            switch (o.getClass().getSimpleName()) {
                case "String":
                    entity.setValue("Value", metaData.getString(key).toString())
                    break
                case "Double":
                    entity.setValue("Value", metaData.getDouble(key).toString())
                    break
                case "Date":
                    entity.setValue("Value", new SimpleDateFormat("yyyyMMdd").format(metaData.getDate(key)).toString())
                    break
                default:
                    entity.setValue("Value", metaData.get(key).toString())
                    break
            }

            keyValueEntityList.add(entity)

        }

/*
        KeyValueEntity entity = new KeyValueEntity()
        entity.setValue("id", doc.get("_id").toString())
        keyValueEntityList.add(entity)
*/

        return keyValueEntityList.sort{it.getValue("Name")}
    }

    @Subscribe
    void onAfterShow(AfterShowEvent event) {

        fieldValuesDc.addProperty("Name", String.class)
        fieldsDataGrid.addColumn( messages.getMessage(getClass(),"fieldName"), fieldValuesDc.getEntityMetaClass().getPropertyPath("Name"))

        fieldValuesDc.addProperty("Value", String.class)
        fieldsDataGrid.addColumn(messages.getMessage(getClass(), "fieldValue"), fieldValuesDc.getEntityMetaClass().getPropertyPath("Value"))

        fieldValuesDc.addProperty("Datatype", String.class)
        fieldsDataGrid.addColumn(messages.getMessage(getClass(), "fieldDatatype"), fieldValuesDc.getEntityMetaClass().getPropertyPath("Datatype"))

    }

}
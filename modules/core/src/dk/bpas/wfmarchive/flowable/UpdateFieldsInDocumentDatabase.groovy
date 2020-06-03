package dk.bpas.wfmarchive.flowable

import com.haulmont.cuba.core.global.AppBeans
import com.haulmont.cuba.core.global.DataManager
import com.mongodb.client.MongoCollection
import com.mongodb.client.MongoDatabase
import dk.bpas.wfmarchive.entity.DocumentFields
import dk.bpas.wfmarchive.entity.DocumentType
import dk.bpas.wfmarchive.entity.FieldType
import dk.bpas.wfmarchive.service.MongoService
import groovy.util.logging.Slf4j
import org.bson.Document
import org.bson.types.ObjectId
import org.flowable.common.engine.api.delegate.Expression
import org.flowable.engine.delegate.DelegateExecution
import org.flowable.engine.delegate.JavaDelegate

import java.text.SimpleDateFormat

import static com.mongodb.client.model.Filters.eq
import static com.mongodb.client.model.Updates.set;

@Slf4j
public class UpdateFieldsInDocumentDatabase implements JavaDelegate {

    private Expression database
    private Expression documentId
    private Expression documentType

    @Override
    void execute(DelegateExecution execution) {

        DataManager dataManager = AppBeans.get(DataManager.class)
        MongoService mongoService = AppBeans.get(MongoService.class)

        String database = database.getValue(execution)
        String documentid = documentId.getValue(execution)
        DocumentType documentType = documentType.getValue(execution)

        MongoDatabase mongoDatabase = mongoService.getMongoDatabase(database)
        MongoCollection mongoCollection = mongoDatabase.getCollection("fs.files")

        ObjectId objectId = new ObjectId(documentid)

        Document mongoDocument = mongoCollection.find(eq("_id", objectId)).first()

        DocumentType documentTypeInstance = dataManager.reload(documentType, "documentType-view")

        def variablesMap = execution.getVariables()

        // Only update the fields which are defined on the documenttype
        documentTypeInstance.documentfields.each {DocumentFields documentFields ->
            // Document fieldname
            String field = documentFields.name
            // Does this fieldname exist on the process instance
            if (variablesMap.containsKey(field)) {
                def value = execution.getVariable(field)
                switch (documentFields.documenttype) {
                    case FieldType.DATE:
                        // Convert an integer value of 20200520 to a real date
                        mongoCollection.updateOne(mongoDocument, set("metadata.${field}", new SimpleDateFormat("yyyyMMdd").parse(value.toString())))
                        break
                    case FieldType.DOUBLE:
                        mongoCollection.updateOne(mongoDocument, set("metadata.${field}", (Double) value))
                        break
                    default:
                        mongoCollection.updateOne(mongoDocument, set("metadata.${field}", value.toString()))
                }
            }
        }


    }
}

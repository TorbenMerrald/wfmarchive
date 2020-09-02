package dk.bpas.wfmarchive.flowable

import com.haulmont.cuba.core.global.AppBeans
import com.haulmont.cuba.core.global.DataManager
import com.mongodb.client.MongoCollection
import com.mongodb.client.MongoDatabase
import com.mongodb.client.model.UpdateOptions
import dk.bpas.wfmarchive.entity.DocumentFields
import dk.bpas.wfmarchive.entity.DocumentType
import dk.bpas.wfmarchive.entity.FieldType
import dk.bpas.wfmarchive.service.ArchiveService
import dk.bpas.wfmarchive.service.MongoService
import groovy.util.logging.Slf4j
import org.bson.Document
import org.bson.types.ObjectId
import org.flowable.common.engine.api.FlowableException
import org.flowable.common.engine.api.delegate.Expression
import org.flowable.engine.delegate.DelegateExecution
import org.flowable.engine.delegate.JavaDelegate

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter

import static com.mongodb.client.model.Filters.eq
import static com.mongodb.client.model.Updates.set;

@Slf4j
public class UpdateFieldsInDocumentDatabase implements JavaDelegate {

    private Expression database
    private Expression documentId
    private Expression documentType

    @Override
    void execute(DelegateExecution execution) {

        try {


            String dateFormatStr = "yyyyMMdd"

            DateTimeFormatter fDate = DateTimeFormatter.ofPattern(dateFormatStr)

            DataManager dataManager = AppBeans.get(DataManager.class)
            MongoService mongoService = AppBeans.get(MongoService.class)
            ArchiveService archiveService = AppBeans.get(ArchiveService.class)

            String database = database.getValue(execution)
            String documentid = documentId.getValue(execution)
            String documentType = documentType.getValue(execution)

            MongoDatabase mongoDatabase = mongoService.getMongoDatabase(database)
            MongoCollection mongoCollection = mongoDatabase.getCollection("fs.files")

            ObjectId objectId = new ObjectId(documentid)

            Document mongoDocument = mongoCollection.find(eq("_id", objectId)).first()

            List<DocumentType> docTypeList = dataManager.load(DocumentType.class)
                    .query("select e from wfmarchive_DocumentType e where e.database.name = :database and e.name = :doctype")
                    .parameter("database", database)
                    .parameter("doctype", documentType)
                    .view("documentType-view")
                    .list()

            DocumentType documentTypeInstance = docTypeList[0]

            def variablesMap = execution.getVariables()

            if (!documentTypeInstance) throw new RuntimeException("The documentType: ${documentType} was not found in the configuration for ${database}")

            log.info("Updating the fields in Mongo for the ${documentType} - documentid - ${documentid}")

            // Only update the fields which are defined on the documenttype
            documentTypeInstance.documentfields.each {DocumentFields documentFields ->
                // Document fieldname
                String field = documentFields.name

                // Does this fieldname exist on the process instance
                if (variablesMap.containsKey(field)) {
                    def value = execution.getVariable(field)

                    log.debug("The field ${field} with value ${value.toString()} exist on the documenttype - Lets update it")

                    switch (documentFields.fieldtype) {
                        case FieldType.TEXT:
                            def ret = mongoCollection.findOneAndUpdate(eq("_id", objectId), set("metadata." + field, value.toString()))
                            log.info(ret.dump())
                            break
                        case FieldType.DOUBLE:
                            mongoCollection.findOneAndUpdate(eq("_id", objectId), set("metadata." + field, value))
                            break
                        case FieldType.DATE:
                            // Convert an integer value of 20200520 to a real localdate
                            if (value.toString().length() == 8) {
                                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMdd")
                                LocalDate dateValue = LocalDate.parse(value.toString(), formatter)
                                mongoCollection.findOneAndUpdate(eq("_id", objectId), set("metadata." + field, dateValue))
                            } else {
                                mongoCollection.findOneAndUpdate(eq("_id", objectId), set("metadata." + field, value))
                            }
                            break

                        default:
                            def ret = mongoCollection.findOneAndUpdate(eq("_id", objectId), set("metadata." + field, value.toString()))
                            log.info(ret.dump())
                            break
                    }

                } else {
                    log.debug("The field ${field} does not exist on the documenttype - Just ignoring it")
                }
            }

            // Always update the folders on this document
            archiveService.UpdateFolder(database, documentid)


        } catch (RuntimeException ex) {
            throw new FlowableException(ex.getMessage())
        }


    }
}

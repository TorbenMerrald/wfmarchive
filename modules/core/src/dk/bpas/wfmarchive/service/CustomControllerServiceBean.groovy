package dk.bpas.wfmarchive.service


import dk.bpas.wfmarchive.pojos.Field
import dk.bpas.wfmarchive.pojos.GetDocumentFields
import dk.bpas.wfmarchive.pojos.GetDocumentFieldsReply
import dk.bpas.wfmarchive.pojos.StartDocumentOnPostProcess
import dk.bpas.wfmarchive.pojos.StartDocumentOnPostProcessReply
import dk.bpas.wfmarchive.pojos.UpdateFieldsOnDocument
import dk.bpas.wfmarchive.pojos.UpdateFieldsOnDocumentReply
import dk.bpas.wfmarchive.pojos.UpdateFolderOnDocument
import dk.bpas.wfmarchive.pojos.UpdateFolderOnDocumentReply
import org.bson.Document
import org.springframework.stereotype.Service

import javax.inject.Inject
import java.text.SimpleDateFormat

@Service(CustomControllerService.NAME)
public class CustomControllerServiceBean implements CustomControllerService {

    @Inject
    MongoService mongoService
    @Inject
    ArchiveService archiveService

    @Override
    GetDocumentFieldsReply GetDocumentFields(GetDocumentFields getDocumentFields) {

        GetDocumentFieldsReply getDocumentFieldsReply = new GetDocumentFieldsReply()

        def fieldsList = []

        try {

            getDocumentFieldsReply.database = getDocumentFields.database
            getDocumentFieldsReply.documentid = getDocumentFields.documentid

            // Get this 1 document
            Document doc = mongoService.getMongoDataOne(getDocumentFields.database, getDocumentFields.documentid)

            if (!doc) {
                throw new RuntimeException("The documentid was not found in the database")
            }

            // Only interested in the metadata
            Document metaData = doc.get("metadata")


            metaData.keySet().each {key ->

                def o = metaData.get(key)

                Field field = new Field()

                String fieldType = o.getClass().getSimpleName()
                field.name = key

                switch (fieldType) {
                    case "String":
                        field.type = "string"
                        field.value = metaData.getString(key)
                        fieldsList.add(field)
                        break
                    case "Double":
                        field.type = "double"
                        field.value = metaData.getDouble(key)
                        fieldsList.add(field)
                        break
                    case "Date":
                        field.type = "date"
                        field.value = new SimpleDateFormat("yyyyMMdd").format(metaData.getDate(key))
                        fieldsList.add(field)
                        break
                }

            }

            getDocumentFieldsReply.setErrordescription("")
            getDocumentFieldsReply.setRequeststatus("true")
            getDocumentFieldsReply.setFields(fieldsList)


        } catch (RuntimeException e) {

            getDocumentFieldsReply.setErrordescription(e.getMessage())
            getDocumentFieldsReply.setRequeststatus("true")

            Field errorField = new Field()
            errorField.type = "string"
            errorField.name = "errordescription"
            errorField.value = e.getMessage()

            fieldsList.add(errorField)

            Field requestField = new Field()
            requestField.type = "string"
            requestField.name = "requeststatus"
            requestField.value = "false"

            fieldsList.add(requestField)

            getDocumentFieldsReply.setFields(fieldsList)

        }


        return getDocumentFieldsReply
    }

    @Override
    UpdateFolderOnDocumentReply UpdateFolderOnDocument(UpdateFolderOnDocument updateFolderOnDocument) {
        UpdateFolderOnDocumentReply updateFolderOnDocumentReply = new UpdateFolderOnDocumentReply()

        def fieldsList = []

        try {

            // Check for null or empty values in tenant, database, and documentid
            if (!updateFolderOnDocument.tenant) {
                throw new IllegalArgumentException("<tenant> cannot be null or empty.")
            }
            if (!updateFolderOnDocument.database) {
                throw new IllegalArgumentException("<database> cannot be null or empty.")
            }
            if (!updateFolderOnDocument.documentid) {
                throw new IllegalArgumentException("<documentid> cannot be null or empty.")
            }

            updateFolderOnDocumentReply.tenant = updateFolderOnDocument.tenant
            updateFolderOnDocumentReply.database = updateFolderOnDocument.database
            updateFolderOnDocumentReply.documentid = updateFolderOnDocument.documentid

            archiveService.UpdateFolder(updateFolderOnDocument.tenant, updateFolderOnDocument.database, updateFolderOnDocument.documentid)

            Field errorField = new Field()
            errorField.type = "string"
            errorField.name = "errordescription"
            errorField.value = ""

            fieldsList.add(errorField)

            Field requestField = new Field()
            requestField.type = "string"
            requestField.name = "requeststatus"
            requestField.value = "true"

            fieldsList.add(requestField)

            updateFolderOnDocumentReply.setFields(fieldsList)


        } catch (RuntimeException e) {

            updateFolderOnDocumentReply.setErrordescription(e.getMessage())
            updateFolderOnDocumentReply.setRequeststatus("true")

            Field errorField = new Field()
            errorField.type = "string"
            errorField.name = "errordescription"
            errorField.value = e.getMessage()

            fieldsList.add(errorField)

            Field requestField = new Field()
            requestField.type = "string"
            requestField.name = "requeststatus"
            requestField.value = "false"

            fieldsList.add(requestField)

            updateFolderOnDocumentReply.setFields(fieldsList)

        }


        return updateFolderOnDocumentReply
    }

    @Override
    StartDocumentOnPostProcessReply StartDocumentOnPostProcess(StartDocumentOnPostProcess startDocumentOnPostProcess) {
        StartDocumentOnPostProcessReply startDocumentOnPostProcessReply = new StartDocumentOnPostProcessReply()

        def fieldsList = []

        try {

            startDocumentOnPostProcessReply.database = startDocumentOnPostProcess.database
            startDocumentOnPostProcessReply.documentid = startDocumentOnPostProcess.documentid
            startDocumentOnPostProcessReply.postprocess = startDocumentOnPostProcess.postprocess
            startDocumentOnPostProcessReply.workflow = startDocumentOnPostProcess.workflow
            startDocumentOnPostProcessReply.setRequeststatus("true")


            archiveService.StartDocumentOnPostProcess("", startDocumentOnPostProcess.database,
                    startDocumentOnPostProcess.documentid, startDocumentOnPostProcess.postprocess, startDocumentOnPostProcess.workflow)

            Field errorField = new Field()
            errorField.type = "string"
            errorField.name = "errordescription"
            errorField.value = ""

            fieldsList.add(errorField)

            Field requestField = new Field()
            requestField.type = "string"
            requestField.name = "requeststatus"
            requestField.value = "true"

            fieldsList.add(requestField)

            startDocumentOnPostProcessReply.setFields(fieldsList)


        } catch (RuntimeException e) {

            startDocumentOnPostProcessReply.setErrordescription(e.getMessage())
            startDocumentOnPostProcessReply.setRequeststatus("true")

            Field errorField = new Field()
            errorField.type = "string"
            errorField.name = "errordescription"
            errorField.value = e.getMessage()

            fieldsList.add(errorField)

            Field requestField = new Field()
            requestField.type = "string"
            requestField.name = "requeststatus"
            requestField.value = "false"

            fieldsList.add(requestField)

            startDocumentOnPostProcessReply.setFields(fieldsList)

        }

        return startDocumentOnPostProcessReply

    }

    @Override
    UpdateFieldsOnDocumentReply UpdateFieldsOnDocument(UpdateFieldsOnDocument updateFieldsOnDocument) {
        UpdateFieldsOnDocumentReply updateFieldsOnDocumentReply = new UpdateFieldsOnDocumentReply()

        def fieldsList = []

        try {

            updateFieldsOnDocumentReply.tenant = updateFieldsOnDocument.tenant
            updateFieldsOnDocumentReply.database = updateFieldsOnDocument.database
            updateFieldsOnDocumentReply.documentid = updateFieldsOnDocument.documentid
            updateFieldsOnDocumentReply.setRequeststatus("true")

            archiveService.UpdateFieldsOnDocument(updateFieldsOnDocument.tenant, updateFieldsOnDocument.database, updateFieldsOnDocument.documentid, updateFieldsOnDocument.fields)

            Field errorField = new Field()
            errorField.type = "string"
            errorField.name = "errordescription"
            errorField.value = ""

            fieldsList.add(errorField)

            Field requestField = new Field()
            requestField.type = "string"
            requestField.name = "requeststatus"
            requestField.value = "true"

            fieldsList.add(requestField)

            updateFieldsOnDocumentReply.setFields(fieldsList)


        } catch (RuntimeException e) {

            updateFieldsOnDocumentReply.setErrordescription(e.getMessage())
            updateFieldsOnDocumentReply.setRequeststatus("true")

            Field errorField = new Field()
            errorField.type = "string"
            errorField.name = "errordescription"
            errorField.value = e.getMessage()

            fieldsList.add(errorField)

            Field requestField = new Field()
            requestField.type = "string"
            requestField.name = "requeststatus"
            requestField.value = "false"

            fieldsList.add(requestField)

            updateFieldsOnDocumentReply.setFields(fieldsList)

        }


        return updateFieldsOnDocumentReply
    }
}
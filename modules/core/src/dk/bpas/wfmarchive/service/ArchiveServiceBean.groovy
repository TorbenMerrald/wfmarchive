package dk.bpas.wfmarchive.service

import com.haulmont.addon.bproc.service.BprocManagementService
import com.haulmont.addon.bproc.service.BprocRepositoryService
import com.haulmont.addon.bproc.service.BprocRuntimeService
import com.haulmont.addon.bproc.service.BprocTaskService
import com.haulmont.cuba.core.app.UniqueNumbersAPI
import com.haulmont.cuba.core.global.DataManager
import com.mongodb.client.MongoCollection
import com.mongodb.client.MongoDatabase
import com.mongodb.client.gridfs.GridFSBucket
import com.mongodb.client.gridfs.GridFSBuckets
import com.mongodb.client.gridfs.model.GridFSUploadOptions
import dk.bpas.wfmarchive.entity.ArchivingEvents
import dk.bpas.wfmarchive.entity.DocumentType
import dk.bpas.wfmarchive.entity.FolderKeys
import dk.bpas.wfmarchive.entity.FolderPolling
import org.bson.Document
import org.bson.types.BasicBSONList
import org.bson.types.ObjectId
import org.slf4j.Logger;
import org.springframework.stereotype.Service

import javax.inject.Inject

import static com.mongodb.client.model.Filters.eq
import static com.mongodb.client.model.Updates.set;
import static com.mongodb.client.model.Updates.unset;


@Service(ArchiveService.NAME)
public class ArchiveServiceBean implements ArchiveService {

    @Inject
    UniqueNumbersAPI uniqueNumbersAPI
    @Inject
    Logger log
    @Inject
    MongoService mongoService
    @Inject
    DataManager dataManager
    @Inject
    BprocRuntimeService bprocRuntimeService
    @Inject
    BprocTaskService bprocTaskService
    @Inject
    BprocRepositoryService bprocRepositoryService

    @Override
    def AddDocument(MongoDatabase mongoDatabase, DocumentType documentType, FileInputStream fileInputStream, String fileName, String contentType, Document metaData) {

        try {

            DocumentType documentTypeInstance = dataManager.reload(documentType, "documentType-view")

            metaData.put("uniqueId", uniqueNumbersAPI.getNextNumber(documentTypeInstance.database.name))

            GridFSBucket bucket = GridFSBuckets.create(mongoDatabase)
            GridFSUploadOptions options = new GridFSUploadOptions().metadata(metaData)

            ObjectId fileId = bucket.uploadFromStream(fileName, fileInputStream, options)

            log.info("A document was archived with the id: ${fileId.toString()} ")

            fileInputStream.close()

            // Update fields on a level higher than metadata
            MongoCollection fsFilesCollection = mongoDatabase.getCollection("fs.files")
            fsFilesCollection.updateOne(eq("_id", fileId), set("contentType", contentType))

            // Now see if there are any archiving events to fire
            AddToFolder(documentTypeInstance, fsFilesCollection, fileId)

            // See if there is any Post Processing involved
            if (documentTypeInstance.postprocessing.trim() != "") {

                try {

                    Map<String, Object> processVariables = new HashMap<>()
                    processVariables.put("database", documentTypeInstance.database.name)
                    processVariables.put("documentid", fileId.toString())
                    processVariables.put("documentType", documentTypeInstance)
                    // Send all other fields on the document as processVariables
                    metaData.each {field ->
                        processVariables.put(field.key, field.value)
                    }
                    bprocRuntimeService.startProcessInstanceByKey(documentTypeInstance.postprocessing, fileId.toString(), processVariables)

                } catch (RuntimeException ex) {

                    throw ex

                }


            }

            return fileId

        } catch (RuntimeException ex) {

            throw ex

        }


    }

    private def AddToFolder(DocumentType documentType, MongoCollection fsFilesCollection, ObjectId fileId) {

        try {

            Document doc = (Document) fsFilesCollection.find(eq("_id", fileId)).first()
            Document metaData = doc.get("metadata")

            Document docFolder

            // Delete old folders on the document if any exists
            fsFilesCollection.updateOne(doc, unset("folders"))

            // Now see if there are any archiving events to fire
            documentType.archivingevents.each {ArchivingEvents archivingEvents ->

                log.info("Ready to save to folder ... ")

                ArchivingEvents archivingEventsInstance = dataManager.reload(archivingEvents, "archivingEvents-view")

                def folderName = archivingEventsInstance.foldertype.name
                def keyValue = metaData.getString(archivingEventsInstance.keyfield.name)
                def descrValue = metaData.getString(archivingEventsInstance.descfield.name)

                // Do not try to archive in the folder if there is actually no keyValue for the folder
                if (keyValue) {

                    def folderMap = [name: folderName, key: keyValue.toString()]

                    docFolder = new Document()
                    docFolder.append("folders", folderMap)

                    fsFilesCollection.updateOne(eq("_id", fileId), new Document('$push', docFolder))

                    UpdateFolderKeys(archivingEventsInstance, keyValue, descrValue)

                }


            }


        } catch (RuntimeException ex) {

            throw ex

        }


    }

    private def UpdateFolderKeys(ArchivingEvents archivingEvents, String key, String description) {

        try {

            List<FolderKeys> folderKeys = dataManager.load(FolderKeys.class)
                    .query("select e from wfmarchive_FolderKeys e where e.foldertype = :foldertype and e.key = :key")
                    .parameter("foldertype", archivingEvents.foldertype)
                    .parameter("key", key)
                    .view("folderKeys-view")
                    .list()

            if (folderKeys) {

                FolderKeys folderK = folderKeys[0]

                if (description.trim() != "") {
                    // If the description is not empty, then update it
                    folderK.description = description
                    dataManager.commit(folderK)
                }
            } else {

                FolderKeys folderKeysInstance = dataManager.create(FolderKeys.class)
                folderKeysInstance.foldertype = archivingEvents.foldertype
                folderKeysInstance.key = key
                folderKeysInstance.description = description
                dataManager.commit(folderKeysInstance)

            }

        } catch (RuntimeException ex) {
            throw ex
        }


    }


    @Override
    def DeleteDocument(def database, ObjectId objectId) {

        GridFSBucket bucket = GridFSBuckets.create(database)
        bucket.delete(objectId)

    }
}
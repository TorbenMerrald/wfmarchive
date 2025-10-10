package dk.bpas.wfmarchive.service

import com.haulmont.addon.bproc.service.BprocRepositoryService
import com.haulmont.addon.bproc.service.BprocTaskService
import com.haulmont.addon.bproc.util.EngineEntitiesConverter
import com.haulmont.addon.sdbmt.core.global.TenantEntityOperation
import com.haulmont.cuba.core.EntityManager
import com.haulmont.cuba.core.Persistence
import com.haulmont.cuba.core.Query
import com.haulmont.cuba.core.Transaction
import com.haulmont.cuba.core.app.FileStorageAPI
import com.haulmont.cuba.core.app.UniqueNumbersAPI
import com.haulmont.cuba.core.global.DataManager
import com.haulmont.cuba.core.global.Metadata
import com.haulmont.cuba.core.global.UserSessionSource
import com.haulmont.cuba.security.app.Authentication
import com.haulmont.cuba.security.entity.User
import com.mongodb.BasicDBObject
import com.mongodb.client.ClientSession
import com.mongodb.client.MongoCollection
import com.mongodb.client.MongoCursor
import com.mongodb.client.MongoDatabase
import com.mongodb.client.gridfs.GridFSBucket
import com.mongodb.client.gridfs.GridFSBuckets
import com.mongodb.client.gridfs.model.GridFSUploadOptions
import com.mongodb.client.model.Filters
import com.mongodb.client.model.Updates
import dk.bpas.wfmarchive.config.AmazonS3Config
import dk.bpas.wfmarchive.config.ISeriesConfig
import dk.bpas.wfmarchive.config.WfmArchiveConfig
import dk.bpas.wfmarchive.entity.*
import dk.bpas.wfmarchive.pojos.Field
import groovy.json.JsonSlurper
import groovy.sql.GroovyRowResult
import groovy.sql.Sql
import groovy.time.TimeCategory
import groovy.util.slurpersupport.GPathResult
import org.apache.commons.lang3.StringUtils
import org.bson.BsonDocument
import org.bson.Document
import org.bson.types.ObjectId
import org.slf4j.Logger
import org.springframework.stereotype.Service

import javax.inject.Inject
import java.nio.charset.StandardCharsets
import java.sql.Connection
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

import static com.mongodb.client.model.Filters.eq
import static com.mongodb.client.model.Filters.exists
import static com.mongodb.client.model.Updates.*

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
    BprocTaskService bprocTaskService
    @Inject
    BprocRepositoryService bprocRepositoryService
    @Inject
    ArchiveService archiveService
    @Inject
    Persistence persistence

    final FOLDERSFIELDDOT = "maps."
    final FOLDERSFIELD = "maps"
    @Inject
    DocumentMigrationService documentMigrationService
    @Inject
    ISeriesConfig iSeriesConfig
    @Inject
    SqlDataService sqlDataService
    @Inject
    DatabaseService databaseService
    @Inject
    FileStorageAPI fileStorageAPI
    @Inject
    ArchiveCacheService archiveCacheService
    @Inject
    TenantEntityOperation tenantEntityOperation
    @Inject
    UserSessionSource userSessionSource


    @Inject
    protected EngineEntitiesConverter engineEntitiesConverter;

    @Inject
    ProcessRuntimeService processRuntimeService
    @Inject
    AmazonS3Config amazonS3Config
    @Inject
    AmazonS3Service amazonS3Service
    @Inject
    Authentication authentication
    @Inject
    Metadata metadata
    @Inject
    WfmArchiveConfig wfmArchiveConfig
    @Inject
    FolderKeysService folderKeysService

    LocalDate calculatedCutOffDate(Long deleteAfterMonths) {
        def deleteBefore = LocalDate.now().minusMonths(deleteAfterMonths.toInteger() + 1).withDayOfMonth(1)
        return deleteBefore
    }

    @Override
    def AddDocument(String tenant, String archive, DocumentType docType, File file, String fileName, String contentType, Document metadata) {
        AddDocument(tenant, mongoService.getMongoDatabase(archive) as MongoDatabase, docType as DocumentType, new FileInputStream(file), fileName, file.size(), contentType, metadata, true)
    }


    @Override
    def AddDocument(String tenant, MongoDatabase database, DocumentType documentType, InputStream fileInputStream, String fileName, String contentType) {
        AddDocument(tenant, database, documentType, fileInputStream, fileName, contentType, new Document(), true)
    }

    @Override
    def AddDocument(String tenant, MongoDatabase database, DocumentType documentType, InputStream fileInputStream, String fileName, String contentType, Document metadata) {
        AddDocument(tenant, database, documentType, fileInputStream, fileName, null, contentType, metadata, true)
    }


    /*
        * This method will add a document to the archive
        * It will store the document in the database, and then start the process
        * This is the method that has been used for many years, and is the one that is used by the archive web service
     */

    @Override
    def AddDocument(String tenant, MongoDatabase mongoDatabase, DocumentType documentType, InputStream fileInputStream, String fileName, String contentType, Document metaData, Boolean startOnProcess) {

        log.debug "Tenant: $tenant"
        log.debug "MongoDatabase: $mongoDatabase"
        log.debug "DocumentType: $documentType"
        log.debug "FileName: $fileName"
        log.debug "ContentType: $contentType"
        log.debug "MetaData: $metaData"
        log.debug "StartOnProcess: $startOnProcess"

        AddDocument(tenant, mongoDatabase, documentType, fileInputStream, fileName, null, contentType, metaData, startOnProcess)
    }


    @Override
    def AddDocument(String tenant, String archive, DocumentType documentType, InputStream fileInputStream, String fileName, def fileLength, String contentType, Document metaData, Boolean startOnProcess) {
        AddDocument(tenant, mongoService.getMongoDatabase(archive) as MongoDatabase, documentType as DocumentType, fileInputStream, fileName, fileLength, contentType, metaData, startOnProcess)
    }

    /*
        * This method will add a document to the archive
        * It will store the document in the database, and then start the process
        * fileLength haa been added to support the S3 upload, which is too slow without it
     */

    @Override
    def AddDocument(String tenant, MongoDatabase mongoDatabase, DocumentType documentType, InputStream fileInputStream, String fileName, def fileLength, String contentType, Document metaData, Boolean startOnProcess) {

        ObjectId fileId

        try {

            MongoCollection fsFilesCollection = mongoDatabase.getCollection("fs.files")

            DocumentType documentTypeInstance = dataManager.reload(documentType, "documentType-view")
            Database database = databaseService.getDatabase(tenant, mongoDatabase.name)

            if (database) {
                log.info(database.toString())

            } else {
                log.error("Database is null !!! - so expect an error to occur")
            }

            try {
                def domain = database.name
                log.info("Domain: ${domain}")
                def nextNumber = uniqueNumbersAPI.getNextNumber(domain)
                log.info("Next number: ${nextNumber?.toString()}")
                metaData.put("uniqueId", nextNumber)
            } catch (Exception e) {
                log.error("An error occurred while retrieving the next unique number: ${e.message}")
                throw e
            }

            metaData.put("documentType", documentTypeInstance.name)
            metaData.put("documentTypeDesc", documentTypeInstance.description)

            GridFSBucket bucket = GridFSBuckets.create(mongoDatabase)


            log.info("Ready to upload the document to MongoDB or to S3")

            // If we have configured that this document in this database should be stored in S3, then do it
            // Otherwise store it in MongoDB
            // When doing document migration the fileLength will be null, so we need to temporary store the file in MongoDB
            if (database.isS3enabled != null && database.isS3enabled && fileLength != null) {

                log.info("Uploading to S3")
                // We then need to store an empty file in MongoDb and then upload the correct file to S3

                // First we store an empty file in MongoDb, as this will fake gridFs into thinking that the file is stored in MongoDb
                InputStream emptyFileInputStream = new ByteArrayInputStream("".getBytes(StandardCharsets.UTF_8))
                // We need to add some additional metadata to the empty file, so that we reflect that the file is stored in S3
                GridFSUploadOptions options = new GridFSUploadOptions().metadata(metaData)
                fileId = bucket.uploadFromStream(fileName, emptyFileInputStream, options)
                emptyFileInputStream.close()

                // Now store the correct file in S3, using the present bucket and calculated key
                def s3_bucket = amazonS3Config.getS3Bucketname()
                // Replace certain chars with underscores, as S3 does not allow them. Then URL encode the filename
                def s3_key = "${tenant}/${mongoDatabase.getName()}/${getStorageDir(getSortDate(metaData))}/${fileId.toString()}_${sanitizeForS3(fileName)}".toString()

                if (fileLength) {
                    log.info("Ready to uploading the file to S3 using the faster method")
                    amazonS3Service.saveFile(s3_bucket, s3_key, contentType, fileInputStream, (long) fileLength)
                    log.info("File uploaded to S3")
                } else {
                    log.info("Ready to uploading the file to S3 using the slower method")
                    amazonS3Service.saveStream(s3_bucket, s3_key, contentType, fileInputStream)
                    log.info("File uploaded to S3")
                }

                metaData.put("S3_enabled", "1")
                metaData.put("S3_bucket", s3_bucket)
                metaData.put("S3_key", s3_key)

                // Modifying the metadata on the empty file in MongoDb, so that we can find the file in S3
                fsFilesCollection.updateOne(eq("_id", fileId), set("metadata", metaData))


            } else {
                log.info("Uploading to MongoDB")
                GridFSUploadOptions options = new GridFSUploadOptions().metadata(metaData)
                fileId = bucket.uploadFromStream(fileName, fileInputStream, options)

                // Set sortdate on fs.chunks, to be able to use online archive in Atlas
                if (metaData.containsKey("sortdate")) {
                    MongoCollection fsChunksCollection = mongoDatabase.getCollection("fs.chunks")
                    def tmpdate = metaData.get("sortdate")
                    log.debug("Sortdate: " + tmpdate.getClass().toString())
                    if (tmpdate instanceof String) {
                        LocalDate sortdate = LocalDate.parse(tmpdate.toString(), DateTimeFormatter.ofPattern("yyyyMMdd"))
                        fsChunksCollection.updateMany(eq("files_id", fileId), set("sortdate", sortdate))

                    } else {
                        LocalDate sortdate = metaData.get("sortdate") as LocalDate
                        fsChunksCollection.updateMany(eq("files_id", fileId), set("sortdate", sortdate))
                    }
                }

            }


            log.info("A document was archived in ${database.name}, with the id: ${fileId.toString()} on documenttype: ${documentTypeInstance.name}")

            fileInputStream.close()

            // Update fields on a level higher than metadata
            fsFilesCollection.updateOne(eq("_id", fileId), set("contentType", contentType))


            // See if there is any Post Processing involved
            if (startOnProcess && documentTypeInstance.postprocessing) {

                try {

                    log.info("Preparing postprocess")

                    Map<String, Object> processVariables = new HashMap<>()
                    processVariables.put("tenant", tenant)
                    processVariables.put("database", database.name)
                    processVariables.put("documentid", fileId.toString())
                    metaData.each {field ->
                        processVariables.put(field.key, field.value)
                    }

                    log.info("Trying to start document on postprocess: ${documentTypeInstance.postprocessing} - tenant ${tenant}")
                    processRuntimeService.startProcessInstanceByKeyAndTenantId(documentTypeInstance.postprocessing, fileId.toString(), processVariables, tenant)

                } catch (RuntimeException ex) {

                    throw ex

                }


            } else {
                log.info("No postprocessing on this document")
            }

            // Moved to after the descision engine
            // Now see if there are any archiving events to fire
            log.info("Updating the folder")
            UpdateFolder(tenant, mongoDatabase.name, documentTypeInstance, fsFilesCollection, fileId)
            log.info("Finished update folder")

            return fileId

        } catch (RuntimeException ex) {

            DeleteDocument(mongoDatabase, fileId)

            log.warn(ex.getMessage())

            throw ex

        }


    }

    LocalDate getSortDate(Document metaData) {
        LocalDate sortdate;
        if (metaData.containsKey("sortdate")) {
            Object tmpdate = metaData.get("sortdate");
            if (tmpdate instanceof String) {
                log.debug("Sortdate is a string");
                try {
                    sortdate = LocalDate.parse(tmpdate.toString(), DateTimeFormatter.ofPattern("yyyyMMdd"));
                } catch (DateTimeParseException e) {
                    log.warn("Failed to parse sortdate string: " + tmpdate + ". Using today's date.");
                    sortdate = LocalDate.now();
                }
            } else if (tmpdate instanceof LocalDate) {
                sortdate = (LocalDate) tmpdate;
            } else if (tmpdate instanceof Date) {
                sortdate = ((Date) tmpdate).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
            } else {
                log.warn("Sortdate is of unhandled type: " + tmpdate.getClass() + ". Using today's date.");
                sortdate = LocalDate.now();
            }
        } else {
            log.info("No sortdate found in metadata - using today");
            sortdate = LocalDate.now();
        }
        return sortdate;
    }

    /**
     * This method is Deprecated.
     *
     * @param databaseName Name of the database from which to retrieve documents.
     * @param nRows The number of rows to retrieve from the database.
     * @throws RuntimeException if the specified database is not found.
     *
     * @deprecated
     * This method was used to migrate documents from specific tables in the provided database.
     * Database was identified using its name and tenant which is hard coded as 'default'. It was retrieving a specified amount of rows (nRows)
     * from the database and was performing document migration using the documentMigrationService's method 'ExecOnSpecifiedTables'.
     * However, this method is now deprecated and you should use the updated method in documentMigrationService. Refactor your code to avoid using this method.
     */
    @Override
    def PollIntegrationTablesForDocuments(String databaseName, String nRows) {

        String tenant = "default"

        Database thisDatabase = databaseService.getDatabase(tenant, databaseName)

        if (!thisDatabase) {
            throw new RuntimeException("The database was not found when looking up: tenant ${tenant}, database: ${databaseName}")
        }

        // We only use this at jem&fix !! Some documenttypes need to start on a process
        documentMigrationService.ExecOnSpecifiedTables(tenant, databaseName, nRows, "false", iSeriesConfig.documentIntegrationTable, iSeriesConfig.documentIntegrationBlobTable, null, null, true)

    }

    def UpdateFolder(String tenant, String databaseName, String fileId) {

        MongoDatabase mongoDatabase = mongoService.getMongoDatabase(databaseName)
        MongoCollection fsFilesCollection = mongoDatabase.getCollection("fs.files")

        Document doc = (Document) fsFilesCollection.find(eq("_id", new ObjectId(fileId))).first()
        Document metaData = doc.get("metadata")

        String documentType = metaData.getString("documentType")

        UpdateFolder(tenant, databaseName, documentType, fsFilesCollection, new ObjectId(fileId))

    }

    def UpdateFolder(String tenant, String database, String documentType, MongoCollection fsFilesCollection, ObjectId fileId) {

        List<DocumentType> docTypeList = archiveCacheService.getDocumentType(tenant, database, documentType)

        if (docTypeList[0]) {
            UpdateFolder(tenant, database, docTypeList[0], fsFilesCollection, fileId)
        } else {
            log.warn(docTypeList[0].dump().toString())
            log.warn("The documenttype <${documentType}> was not found for tenant <${tenant}>, database <${database}> - unable to update folder maps for the document")
        }


    }


    def UpdateFolder(String tenant, String database, DocumentType documentType, MongoCollection fsFilesCollection, ObjectId fileId) {

        try {

            Document doc = (Document) fsFilesCollection.find(eq("_id", fileId)).first()
            Document metaData = doc.get("metadata")

            Document docFolder

            // Delete old folders on the document if any exists
            fsFilesCollection.updateOne(doc, unset(getFOLDERSFIELD()))

            // Now see if there are any archiving events to fire
            documentType.archivingevents.each {ArchivingEvents archivingEvents ->

                log.debug("Ready to save to folder ... ")

                ArchivingEvents archivingEventsInstance = archiveCacheService.getCachedArchivingInstance(tenant, database, archivingEvents)

                def folderName = archivingEventsInstance.foldertype.name
                def keyValueTemp = metaData.get(archivingEventsInstance.keyfield?.name)
                def keyValue = keyValueTemp.toString()
                def descrValue = metaData.getString(archivingEventsInstance.descfield?.name)

                // See if the folder is a multivalue folder, in which case we want to store an array value
                def isArray = archivingEventsInstance.isarray ?: false

                def orgValue
                if (wfmArchiveConfig.isUseOrganization()) {
                    orgValue = metaData.getString(archivingEventsInstance.orgfield?.name)
                } else {
                    orgValue = null
                }


                // Do not try to archive in the folder if there is actually no keyValue for the folder
                if (keyValue) {

                    // Convert the keyValue into an array if isArray is true
                    def keyValueList = isArray ? keyValue.toString().split(";").toList() : keyValue.toString()

                    // Create folderMap with the appropriate key format
                    def folderMap = [
                            name: folderName,
                            org : orgValue.toString(),
                            key : keyValueList
                    ]

                    docFolder = new Document()
                    docFolder.append(getFOLDERSFIELD(), folderMap)

                    fsFilesCollection.updateOne(eq("_id", fileId), new Document('$push', docFolder))
                    fsFilesCollection.updateOne(eq("_id", fileId), combine(set("foldersLastCalculated", new Date()), set("metadata.documentTypeDesc", documentType.description)))

                    // Call UpdateFolderKeys based on isArray value
                    if (isArray) {
                        // Iterate through each key in the array, and call UpdateFolderKeys with each item
                        keyValueList.each {String key ->
                            UpdateFolderKeys(tenant, database, archivingEventsInstance, orgValue, key, descrValue)
                        }
                    } else {
                        // Single call if not an array
                        UpdateFolderKeys(tenant, database, archivingEventsInstance, orgValue, keyValue, descrValue)
                    }

                } else {
                    log.warn("Foldername: ${folderName} - No key value for field ${archivingEventsInstance.keyfield.name} in document: ${fileId.toString()}")
                }


            }


        } catch (RuntimeException ex) {

            throw ex

        }


    }

    private def UpdateFolderKeys(String tenant, String database, ArchivingEvents archivingEvents, String org, String key, String description) {

        log.debug("Update of folderkeys started")

        Organization organization
        if (org == null) {
            organization = null
        } else {
            organization = archiveCacheService.getOrganization(tenant, database, org)
        }

        try {
            // Build query based on whether organization is null
            String jpqlQuery
            if (organization == null) {
                jpqlQuery = 'select e from wfmarchive_FolderKeys e where e.tenantId = :tenant and e.foldertype = :foldertype and e.organization is null and e.key = :key'
            } else {
                jpqlQuery = 'select e from wfmarchive_FolderKeys e where e.tenantId = :tenant and e.foldertype = :foldertype and e.organization = :organization and e.key = :key'
            }

            // Build View to eager-load relationships needed for MongoDB transformation
            def folderKeysView = new com.haulmont.cuba.core.global.View(FolderKeys.class)
                    .addProperty("id")
                    .addProperty("tenantId")
                    .addProperty("key")
                    .addProperty("description")
                    .addProperty("foldertype", new com.haulmont.cuba.core.global.View(Foldertype.class)
                            .addProperty("id")
                            .addProperty("name")
                            .addProperty("database", new com.haulmont.cuba.core.global.View(dk.bpas.wfmarchive.entity.Database.class)
                                    .addProperty("name")
                                    .addProperty("tenantId")))
                    .addProperty("organization", new com.haulmont.cuba.core.global.View(Organization.class)
                            .addProperty("id")
                            .addProperty("name")
                            .addProperty("externalkey"))

            // Query for existing FolderKeys using DataManager (JPQL)
            def queryBuilder = dataManager.load(FolderKeys.class)
                    .query(jpqlQuery)
                    .parameter('tenant', tenant)
                    .parameter('foldertype', archivingEvents.foldertype)
                    .parameter('key', key)
                    .view(folderKeysView)

            // Add organization parameter if not null
            if (organization != null) {
                queryBuilder.parameter('organization', organization)
            }

            // Try to load existing FolderKeys
            FolderKeys existingFolderKey = queryBuilder.optional().orElse(null)

            if (existingFolderKey) {
                log.debug("Found existing key")

                // Check if the description has changed
                if (description && description != existingFolderKey.getDescription()) {
                    log.info("Updating description as it has changed from: '{}' to '{}'", existingFolderKey.getDescription(), description)

                    // Update the description
                    existingFolderKey.setDescription(description)

                    // Use FolderKeysService to save (enables dual-write to MongoDB)
                    folderKeysService.saveFolderKey(existingFolderKey)

                    log.info("After update")
                }

            } else {
                log.debug("Creating new key")

                // Create new FolderKeys entity
                FolderKeys folderKeysInstance = metadata.create(FolderKeys.class)
                folderKeysInstance.setTenantId(tenant)
                folderKeysInstance.setFoldertype(archivingEvents.foldertype)
                folderKeysInstance.setOrganization(organization)
                folderKeysInstance.setKey(key)
                folderKeysInstance.setDescription(description)

                // Use FolderKeysService to save (enables dual-write to MongoDB)
                folderKeysService.saveFolderKey(folderKeysInstance)
            }

        } catch (RuntimeException ex) {
            log.warn("Error updating folder keys: ${ex.getMessage()}", ex)
            throw ex
        } finally {
            log.debug("Update of folderkeys ended")
        }


    }

    @Override
    def UpdateFieldsOnDocument(String tenant, String database, String documentId, ArrayList<Field> fieldsToUpdate) {

        try {

            String dateFormatStr = "yyyyMMdd"

            DateTimeFormatter fDate = DateTimeFormatter.ofPattern(dateFormatStr)

            MongoDatabase mongoDatabase = (MongoDatabase) mongoService.getMongoDatabase(database)
            MongoCollection mongoCollection = mongoDatabase.getCollection("fs.files")

            ObjectId objectId = new ObjectId(documentId)

            Document mongoDocument = mongoCollection.find(eq("_id", objectId)).first()

            // Get the documenttype field directly from mongo
            String documentType = mongoDocument.get("metadata").get("documentType")

            List<DocumentType> docTypeList = dataManager.load(DocumentType.class)
                    .query("select e from wfmarchive_DocumentType e where e.tenantId = :tenant and e.database.name = :database and e.name = :doctype")
                    .parameter("tenant", tenant)
                    .parameter("database", database)
                    .parameter("doctype", documentType)
                    .view("documentType-view")
                    .list()

            // We now have the documenttype, so we can get the fields from the documenttype
            DocumentType documentTypeInstance = docTypeList[0]

            if (!documentTypeInstance) throw new RuntimeException("The documentType: ${documentType} was not found in the configuration for ${tenant} - ${database}")

            log.debug("Updating the fields in Mongo for the ${documentType} - documentid - ${documentId}")

            // Only update the fields which are defined on the documenttype
            documentTypeInstance.documentfields.each {DocumentFields documentFields ->
                // Document fieldname
                String fieldName = documentFields.name

                // Using java 8 streams to find the field in the fieldsToUpdate list
                // https://www.baeldung.com/find-list-element-java
                Field foundfield = fieldsToUpdate.stream().filter {Field lookForField -> lookForField.name.equalsIgnoreCase(fieldName)
                }.findFirst().orElse(null)

                // Does this fieldname exist among the fields to update
                if (foundfield) {

                    def value

                    if (foundfield.value) {

                        if (foundfield.decodeuri) {
                            value = URLDecoder.decode(foundfield.value.toString(), StandardCharsets.UTF_8)
                        } else {
                            value = foundfield.value
                        }

                        log.debug("The fieldName ${fieldName} with value ${value.toString()} exist on the documenttype - Lets update it")


                        switch (documentFields.fieldtype) {
                            case FieldType.TEXT:
                                def ret = mongoCollection.findOneAndUpdate(eq("_id", objectId), set("metadata." + fieldName, value.toString()))
                                break
                            case FieldType.DOUBLE:
                                mongoCollection.findOneAndUpdate(eq("_id", objectId), set("metadata." + fieldName, value))
                                break
                            case FieldType.DATE:
                                // Convert an integer value of 20200520 to a real localdate
                                if (value.toString().length() == 8) {
                                    DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMdd")
                                    LocalDate dateValue = LocalDate.parse(value.toString(), formatter)
                                    mongoCollection.findOneAndUpdate(eq("_id", objectId), set("metadata." + fieldName, dateValue))
                                } else {
                                    mongoCollection.findOneAndUpdate(eq("_id", objectId), set("metadata." + fieldName, value))
                                }
                                break

                            default:
                                def ret = mongoCollection.findOneAndUpdate(eq("_id", objectId), set("metadata." + fieldName, value.toString()))
                                break
                        }


                    }


                } else {
                    log.debug("The fieldName ${fieldName} does not exist on the documenttype - Just ignoring it")
                }
            }

            // Always then update the folders on this document
            archiveService.UpdateFolder(tenant, database, documentId)


        } catch (RuntimeException ex) {
            throw new RuntimeException(ex.getMessage())
        }

    }


    def RecalculateAllFolders(String tenant, String databaseName) {

        List<Database> databaseList = dataManager.load(Database.class)
                .query("select e from wfmarchive_Database e where e.tenantId=:tenant and e.name=:db")
                .parameter("tenant", tenant)
                .parameter("db", databaseName)
                .view("database-view")
                .list()

        def count = 0
        def countAll = 0


        databaseList.each {Database database ->

            log.info("Starting to recalculate all folders for the database ${database.name}")

            // Delete all FolderKeys using service method (respects WriteMode configuration)
            folderKeysService.deleteAllFolderKeys(tenant, database.name)

            MongoDatabase mongoDatabase = mongoService.getMongoDatabase(database.name)

            count = 0

            if (mongoDatabase) {

                MongoCollection fsFilesCollection = mongoDatabase.getCollection("fs.files")

                //     def today = LocalDateTime.now()
                //     def documentsWithOldFolderStructure = today.minus(2, ChronoUnit.DAYS)
                //     fsFilesCollection.updateMany(lt("updateFolderTimeStamp", documentsWithOldFolderStructure), set("updateFolderTimeStamp", today))

                def nCount = fsFilesCollection.count()
                def nStart = 0
                def nBatch = 1000

                while (nStart <= nCount) {

                    //       MongoCursor<Document> iterator = fsFilesCollection.find(gte("updateFolderTimeStamp", today)).sort(new BasicDBObject("uploadDate", -1)).skip(nStart).limit(nBatch).iterator()
                    MongoCursor<Document> iterator = fsFilesCollection.find().sort(new BasicDBObject("uploadDate", -1)).skip(nStart).limit(nBatch).iterator()

                    while (iterator.hasNext()) {

                        Document doc = iterator.next()
                        Document metaData = (Document) doc.get("metadata")

                        UpdateFolder(tenant, databaseName, metaData.getString("documentType"), fsFilesCollection, doc.getObjectId("_id"))

                        count = count + 1
                        countAll = countAll + 1

                    }

                    nStart = nStart + nBatch

                    log.info("Processed ${countAll} documents")

                }

            }

            log.info("Finished recalculating folders for ${count.toString()} documents in the database ${database.name}")

        }

        return "Finished recalculating ${countAll.toString()} documents"

    }


    def CalculateFolderOnSelectedDocuments(String tenant, String databaseName, String documentTypeName, String existsFieldName) {

        List<Database> databaseList = dataManager.load(Database.class)
                .query("select e from wfmarchive_Database e where e.tenantId=:tenant and e.name=:db")
                .parameter("tenant", tenant)
                .parameter("db", databaseName)
                .view("database-view")
                .list()

        def count = 0
        def countAll = 0


        databaseList.each {Database database ->

            log.info("Starting to recalculate on ${documentTypeName} for the database ${database.name}")

            MongoDatabase mongoDatabase = mongoService.getMongoDatabase(database.name)

            // Grab the session in order to be able to refresh a long running session
            ClientSession session = mongoService.getCurrentClientSession()
            def refreshTimeStamp = new Date()

            count = 0

            if (mongoDatabase) {

                MongoCollection fsFilesCollection = mongoDatabase.getCollection("fs.files")

                MongoCursor<Document> iterator = fsFilesCollection.find(combine([eq("metadata.documentType", documentTypeName), exists(existsFieldName, false)])).noCursorTimeout(true).iterator()

                while (iterator.hasNext()) {

                    Document doc = iterator.next()
                    Document metaData = (Document) doc.get("metadata")
                    log.info(metaData.getString("documentType"))

                    Object fileId = doc.getObjectId("_id")

                    UpdateFolder(tenant, databaseName, metaData.getString("documentType"), fsFilesCollection, fileId)

                    fsFilesCollection.updateOne(doc, new Document('$push', new Document(existsFieldName, true)))

                    count = count + 1
                    countAll = countAll + 1

                    // Check if more than 5 minutes have passed since the last refresh
                    // https://docs.mongodb.com/manual/reference/method/cursor.maxTimeMS/
                    use(TimeCategory) {
                        def duration = new Date() - refreshTimeStamp
                        if ((duration.seconds) / 1000 > 300) {
                            BsonDocument uuidDoc = session.getServerSession().getIdentifier()
                            mongoDatabase.runCommand(new Document().append("refreshSessions", [uuidDoc]))
                            refreshTimeStamp = new Date()
                        }
                    }

                }

            }

            log.info("Finished recalculating folders for ${count.toString()} documents in the database ${database.name}")

        }

        return "Finished recalculating ${countAll.toString()} documents"

    }

    def CalculateFolderOnExistingDocuments(String tenant, String databaseName, String existsFieldName, String notExistsStampFieldName) {

        List<Database> databaseList = dataManager.load(Database.class)
                .query("select e from wfmarchive_Database e where e.tenantId = :tenant and e.name=:db")
                .parameter("tenant", tenant)
                .parameter("db", databaseName)
                .view("database-view")
                .list()

        def count = 0
        def countAll = 0

        databaseList.each {Database database ->

            log.info("Starting to recalculate on field ${existsFieldName} for the database ${database.name}")

            MongoDatabase mongoDatabase = mongoService.getMongoDatabase(database.name)


            count = 0

            if (mongoDatabase) {

                MongoCollection fsFilesCollection = mongoDatabase.getCollection("fs.files")

                MongoCursor<Document> iterator = fsFilesCollection.find(combine([exists(existsFieldName, true), exists(notExistsStampFieldName, false)])).iterator()

                while (iterator.hasNext()) {

                    Document doc = iterator.next()

                    try {

                        Document metaData = (Document) doc.get("metadata")

                        if (metaData) {

                            log.info(metaData.getString("documentType"))

                            Object fileId = doc.getObjectId("_id")

                            UpdateFolder(tenant, databaseName, metaData.getString("documentType"), fsFilesCollection, fileId)

                            fsFilesCollection.updateOne(doc, new Document('$push', new Document(notExistsStampFieldName, true)))

                            count = count + 1
                            countAll = countAll + 1

                        }


                    } catch (RuntimeException ex) {

                        log.warn(ex.getMessage())

                    }

                }

            }

            log.info("Finished recalculating folders for ${count.toString()} documents in the database ${database.name}")

        }

        return "Finished recalculating ${countAll.toString()} documents"

    }

    def CalculateFolderOnMissingMaps() {

        List<Database> databaseList = dataManager.load(Database.class)
                .query("select e from wfmarchive_Database e")
                .view("database-view")
                .list()

        databaseList.each {Database database ->

            if (database.isRunFolderAgents) {
                CalculateFolderOnMissingMaps(database.tenantId, database.name)
            } else {
                log.info("Folder recalculation is not enabled on tenant <${database.tenantId}>, database <${database.name}>")
            }

        }

        return ""

    }

    def CalculateFolderOnMissingMaps(String tenant, String databaseName) {

        List<Database> databaseList = dataManager.load(Database.class)
                .query("select e from wfmarchive_Database e where e.tenantId = :tenant and e.name=:db")
                .parameter("tenant", tenant)
                .parameter("db", databaseName)
                .view("database-view")
                .list()

        def count = 0
        def countAll = 0

        databaseList.each {Database database ->

            log.info("Starting to calculate on folder maps for the tenant <${tenant}> database <${database.name}>")

            MongoDatabase mongoDatabase = mongoService.getMongoDatabase(database.name)

            count = 0

            if (mongoDatabase) {

                MongoCollection fsFilesCollection = mongoDatabase.getCollection("fs.files")

                MongoCursor<Document> iterator = fsFilesCollection.find(exists("maps", false)).iterator()

                while (iterator.hasNext()) {

                    Document doc = iterator.next()

                    try {

                        Document metaData = (Document) doc.get("metadata")

                        if (metaData) {

                            log.debug(metaData.getString("documentType"))

                            Object fileId = doc.getObjectId("_id")

                            UpdateFolder(tenant, databaseName, metaData.getString("documentType"), fsFilesCollection, fileId)

                            count = count + 1
                            countAll = countAll + 1

                        }


                    } catch (RuntimeException ex) {

                        log.warn(ex.getMessage())

                    }

                }

            }

            log.info("Finished recalculating folders for ${count.toString()} documents in the database ${database.name}")

        }

        return "Finished recalculating ${countAll.toString()} documents"

    }


/**
 * Start document on workflow - used from iSeries - based on barcode search
 * @param database
 * @param metadata_archive
 * @param metadata_barcode
 * @param preprocess - The preprocess definition created in wfm archive, which actually sets the workflow
 * @param workflow - The wfm workflow to use
 * @return
 */
    @Override
    def StartDocumentOnPostProcess(String tenant, String database, String metadata_archive, String metadata_barcode, String preprocess, String workflow) {

        try {

            log.info("Tenant: ${tenant}, Database: ${database}, Archive: ${metadata_archive}, Barcode: ${metadata_barcode}, Preprocess: ${preprocess}, Workflow: $workflow")

            MongoDatabase mongoDatabase = mongoService.getMongoDatabase(database)
            MongoCollection fsFilesCollection = mongoDatabase.getCollection("fs.files")

            Database thisDatabase = databaseService.getDatabase(tenant, database)
            // Find the last document among valid documentTypes with this id
            Document doc = (Document) fsFilesCollection.find(combine(eq("metadata.archive", metadata_archive), eq("metadata.barcode", metadata_barcode), Filters.in('metadata.documentType', thisDatabase.getIseriesDocumentWorkflowValidtypes().tokenize("|")))).sort(new BasicDBObject("dateCreated", 1)).first()

            if (doc) {

                Object fileId = doc.getObjectId("_id")
                log.info("A document was found with id: ${fileId.toString()}")
                StartDocumentOnPostProcess(tenant, database, fileId.toString(), preprocess, workflow)

            } else {

                throw new RuntimeException("No document was found, so a postprocess was not started")
            }

        } catch (RuntimeException ex) {

            throw ex

        }


    }


    @Override
    def StartDocumentOnPostProcess(String tenant, String database, String fileId, String preprocess, String workflow) {

        log.info("Tenant: ${tenant}, Database: ${database}, Fileid: ${fileId}, Preprocess: ${preprocess}, Workflow: $workflow")

        MongoDatabase mongoDatabase = mongoService.getMongoDatabase(database)
        MongoCollection fsFilesCollection = mongoDatabase.getCollection("fs.files")

        Document doc = (Document) fsFilesCollection.find(eq("_id", new ObjectId(fileId))).first()
        Document metaData = doc.get("metadata")

        String documentType = metaData.getString("documentType")

        StartDocumentOnPostProcess(tenant, database, documentType, fsFilesCollection, new ObjectId(fileId), preprocess, workflow)

    }

    @Override
    def StartDocumentOnPostProcess(String tenant, String database, String documentType, MongoCollection fsFilesCollection, ObjectId fileId, String preprocess, String workflow) {

        List<DocumentType> docTypeList = dataManager.load(DocumentType.class)
                .query("select e from wfmarchive_DocumentType e where e.tenantId = :tenant and e.database.name = :database and e.name = :doctype")
                .parameter("tenant", tenant)
                .parameter("database", database)
                .parameter("doctype", documentType)
                .view("documentType-view")
                .list()

        if (docTypeList[0]) {
            StartDocumentOnPostProcess(tenant, database, docTypeList[0], fsFilesCollection, fileId, preprocess, workflow)
        } else {
            log.warn("The documenttype ${documentType} was not found - unable to start document on preprocess")
        }

    }

    @Override
    def StartDocumentOnPostProcess(String tenant, String database, DocumentType documentType, MongoCollection fsFilesCollection, ObjectId fileId, String postprocess, String workflow) {

        try {

            Document doc = (Document) fsFilesCollection.find(eq("_id", fileId)).first()
            Document metaData = doc.get("metadata")

            // See if there is any Post Processing involved
            if (postprocess) {

                try {

                    Map<String, Object> processVariables = new HashMap<>()
                    processVariables.put("tenant", tenant)
                    processVariables.put("database", database)
                    processVariables.put("documentid", fileId.toString())
                    processVariables.put("workflow", workflow)
                    // Send all other fields on the document as processVariables
                    metaData.each {field ->
                        processVariables.put(field.key, field.value)
                    }

                    log.info("Trying to start document on postprocess: ${documentType.postprocessing} - tenant ${tenant}")
                    processRuntimeService.startProcessInstanceByKeyAndTenantId(postprocess, fileId.toString(), processVariables, tenant)

                } catch (RuntimeException ex) {

                    throw ex

                }

            }


        } catch (RuntimeException ex) {

            throw ex

        }


    }

    @Override
    def MarkDeleteDocument(String databaseName, String documentid) {

        MongoDatabase mongoDatabase = mongoService.getMongoDatabase(databaseName) as MongoDatabase
        MarkDeleteDocument(mongoDatabase, new ObjectId(documentid))

    }

    @Override
    def MarkDeleteDocument(MongoDatabase database, ObjectId objectId) {
        // Get the MongoDb document with the id objectId
        MongoCollection fsFilesCollection = database.getCollection("fs.files")
        if (fsFilesCollection) {
            Document doc = (Document) fsFilesCollection.find(eq("_id", objectId)).first()
            // Mark the document as deleted
            if (doc) {
                // Get the current user
                User currentUser = userSessionSource.getUserSession().currentOrSubstitutedUser
                def resultOfUpdate = fsFilesCollection.updateOne(
                        eq("_id", objectId),
                        Updates.combine(
                                Updates.set(MongoServiceBean.DELETEDFIELD, true),
                                Updates.set(MongoServiceBean.DELETEDDATE, LocalDateTime.now()),
                                Updates.set(MongoServiceBean.DELETEDBY, currentUser.login)
                        )
                );

                // log.info("Matched docs: " + resultOfUpdate.getMatchedCount().toString());

                return true
            } else {
                log.info("${database.toString()} - The document _id was not found: ${objectId.toString()}")
                return false
            }

        }


    }


    @Override
    def DeleteDocument(String databaseName, String documentid) {

        MongoDatabase mongoDatabase = mongoService.getMongoDatabase(databaseName) as MongoDatabase
        DeleteDocument(mongoDatabase, new ObjectId(documentid))

    }

    @Override
    def DeleteDocument(MongoDatabase database, ObjectId objectId) {

        // Get the MongoDb document with the id objectId
        MongoCollection fsFilesCollection = database.getCollection("fs.files")
        Document doc = (Document) fsFilesCollection.find(eq("_id", objectId)).first()
        // Get the metadata from the document
        Document metaData = doc.get("metadata") as Document
        // Test if the document is stored in S3 - else delete from MongoDb
        if (metaData.containsKey("S3_enabled") && metaData.getString("S3_enabled") == "1") {
            // The document is stored in S3
            String s3_bucket = metaData.getString("S3_bucket")
            String s3_key = metaData.getString("S3_key")
            log.info("The document is stored in S3 - bucket: ${s3_bucket} key: ${s3_key}")
            amazonS3Service.removeFile(s3_bucket, s3_key)
            log.info("The document was deleted from S3")
            // Delete the document from MongoDb
            def result = fsFilesCollection.deleteOne(eq("_id", objectId))
            log.info("The document was deleted from MongoDb")
        } else {
            log.info("The document is stored in MongoDb")
            GridFSBucket bucket = GridFSBuckets.create(database)
            bucket.delete(objectId)
            log.info("The document was deleted ${objectId.toString()}")
            // Delete the document from MongoDb
            def result = fsFilesCollection.deleteOne(eq("_id", objectId))
            log.info("The document was deleted from MongoDb")
        }

    }


    /***
     *
     * @param json - json String with metadata for the document
     * @return org.bson.Document
     */
    @Override
    Document getMetadataFromJson(String json) {
        getMetadataFromJson(json, null)
    }

    /***
     *
     * @param json - json String with metadata for the document
     * @param documentType - Validate the fields against this documentType
     * @return org.bson.Document
     */
    @Override
    Document getMetadataFromJson(String json, DocumentType documentType) {

        Document metaData = new Document()

        def jsonSlurper = new JsonSlurper()
        def obj = jsonSlurper.parseText(json)

        obj.each {object ->

            switch (object.value.getClass().getName()) {
                case "java.math.BigDecimal":
                    metaData.put(object.key, object.value.toDouble())
                    break
                case "java.lang.String":
                    metaData.put(object.key, object.value)
                    break
                case "java.lang.Integer":

                    if (object.value >= 19000000 && object.value <= 21990000) {

                        DateTimeFormatter fDate = DateTimeFormatter.ofPattern("yyyyMMdd")
                        try {
                            LocalDate theDate = LocalDate.parse(Integer.toString(object.value), fDate)
                            metaData.put(object.key, theDate)
                        } catch (RuntimeException ignored) {
                            throw new RuntimeException("The date field <${object.key}>, does not have a date value formatted as yyyyMMdd, the value is: <${object.value}>")
                        }

                    } else {
                        metaData.put(object.key, object.value)
                    }

                    break
            }

        }

        return metaData

    }

    @Override
    def getMetadataFromXmlFile(String tenant, FolderPolling folderPolling, File xml) {

        String decimalFormatStr = folderPolling.mapping.xml.decimalFormat.getId()
        String dateFormatStr = folderPolling.mapping.xml.dateFormat.getId()

        DateTimeFormatter fDate = DateTimeFormatter.ofPattern(dateFormatStr)

        DecimalFormat decimalFormat = new DecimalFormat();

        DecimalFormatSymbols symbols = new DecimalFormatSymbols();

        symbols.setDecimalSeparator(decimalFormatStr.toCharacter());
        decimalFormat.setDecimalFormatSymbols(symbols);


        // Prepare the XML file for mapping
        def xmlRelease = new XmlSlurper().parse(xml)

        GPathResult result = xmlRelease.Documents.Document.Fields

        FolderPolling folderPollingInstance = dataManager.reload(folderPolling, "folderPollingDocumentFields-view")

        Document metaData = new Document()

        // Retrieve defined mappings
        Mapping mapping = folderPollingInstance.mapping

        if (mapping) {

            mapping.documenttype.documentfields.each {DocumentFields documentField ->

                MappingFields mappingFields = getMappedField(tenant, mapping, documentField)

                if (mappingFields) {
                    // Mapping was found

                    def xmlTag
                    def xmlValue

                    try {

                        if (!mappingFields.fixed) {

                            xmlTag = mappingFields.xmltag.tag
                            xmlValue = result."${xmlTag}".text()

                        } else {

                            xmlValue = mappingFields.fixed

                        }

                        // Gå i fejl hvis et krævet felt ikke har noget indhold
                        if (documentField.required && xmlValue.toString() == "") {
                            throw new RuntimeException("The required field ${documentField.name} does not have any value")
                        }

                        log.debug(documentField.name + " - " + xmlValue.toString())

                        switch (documentField.fieldtype) {
                            case FieldType.TEXT:
                                metaData.put(documentField.name, xmlValue)
                                break
                            case FieldType.DOUBLE:
                                metaData.put(documentField.name, decimalFormat.parse(xmlValue).toDouble())
                                log.debug("Double value is passed")
                                break
                            case FieldType.DATE:
                                // Prepare to handle date formats yyyyMMdd and yyyy-MM-dd
                                metaData.put(documentField.name, LocalDate.parse(xmlValue, fDate))
                                log.debug("Date value is passed")
                                break
                            default:
                                metaData.put(documentField.name, xmlValue)
                                break
                        }


                    } catch (RuntimeException ex) {

                        throw new RuntimeException("Unable to parse the tag: ${xmlTag} with value: ${xmlValue} for field ${documentField.name}")

                    }


                } else {

                    if (documentField.required) {
                        throw new RuntimeException("The required field ${documentField.name} does not have any value")
                    }

                }
            }

        } else {
            throw new RuntimeException("There are no mappings defined for this folderpolling")
        }

        return metaData

    }

    private Date convertToDateViaInstant(LocalDate dateToConvert) {
        return Date.from(dateToConvert.atStartOfDay()
                .atZone(ZoneId.systemDefault())
                .toInstant());
    }

    private MappingFields getMappedField(String tenant, Mapping mapping, DocumentFields documentField) {

        def list = dataManager.load(MappingFields.class)
                .query('select e from wfmarchive_MappingFields e where e.tenantId = :tenant and e.mapping = :mapping and e.documentfield = :documentfield')
                .view("mappingFields-view")
                .parameter('tenant', tenant)
                .parameter('mapping', mapping)
                .parameter('documentfield', documentField)
                .list()

        if (list) {
            return list[0]
        } else {
            return null
        }

    }


    @Override
    def PollChangeWorkflowTable(String tenant, String database, String nRows) {

        Connection conn = null

        MongoDatabase mongoDatabase = mongoService.getMongoDatabase(database)
        Database thisDatabase = databaseService.getDatabase(tenant, database)

        def table = thisDatabase.iseriesWfmWorkflow
        def counter = 0

        try {

            conn = sqlDataService.getConnection()
            Sql sql = new Sql(conn)

            // Define the SELECT for the documents which we want to retrieve
            def selectChangeFlow = "SELECT ID, ARCHIVE, ORG1, ORG2, SEQNR, FLOWNAME, STATUS, MESSAGE FROM " + table + " WHERE STATUS = 10 FETCH FIRST " + nRows + " ROWS ONLY"

            // Now fire and treat each row
            log.info(selectChangeFlow)

            def record = sql.eachRow(selectChangeFlow) {row ->

                try {

                    String archive = row.ARCHIVE.trim()
                    String org1 = row.ORG1.toString()
                    String org2 = row.ORG2.toString()
                    String seqnr = row.SEQNR.toString()
                    String flowname = row.FLOWNAME.toString()

                    // Polling over every defined
                    Database databaseInstance = dataManager.load(Database.class)
                            .query('select e from wfmarchive_Database e where e.tenantId = :tenant and e.name = :database')
                            .parameter("tenant", tenant)
                            .parameter("database", database)
                            .view("database-view")
                            .one()

                    if (!databaseInstance) {
                        throw new RuntimeException("The tenant ${tenant} with database ${database} has not been configured ...")
                    }

                    // Opbygger barkoden, da J&F ikke har den tilgængelig
                    String barcode = "3${org1.padLeft(3, '0')}${org2.padLeft(3, '0')}${seqnr.padLeft(15, '0')}"

                    StartDocumentOnPostProcess(tenant, database, archive, barcode, thisDatabase.iseriesPreprocess, flowname)

                    // Now update the status
                    String updateSql = "UPDATE ${table} SET STATUS = 20, MESSAGE = '' WHERE ID = ${row.ID}"
                    log.info(updateSql)
                    sql.execute(updateSql)

                    counter = counter + 1

                } catch (RuntimeException ex) {

                    log.warn(ex.getMessage())

                    // Now update the status, so that we know that the there has been an error when working with this record
                    String errorMessage = ex.getMessage()?.take(256)
                    String updateSql = "UPDATE ${table} SET STATUS = 29, MESSAGE = '${errorMessage}' WHERE ID = ${row.ID}"
                    log.info(updateSql)
                    sql.execute(updateSql)

                }

                return "Changed flow on ${counter} documents"

            }

        }

        catch (RuntimeException ex) {

            throw ex
        }

        finally {
            conn?.close()
        }

    }

    private static String sanitizeForS3(String inputName) {
        String result = inputName.replaceAll("[^A-Za-z0-9_.\\-/]+", "_");

        try {
            result = URLEncoder.encode(result, StandardCharsets.UTF_8.toString());
        } catch (UnsupportedEncodingException e) {
            // Handle the exception
        }

        // Ensuring the length is under the 1024 bytes limit when URL-encoded.
        if (result.length() > 1024) {
            result = result.substring(0, 1024);
        }

        return result;
    }

    private static String getStorageDir(LocalDate createDate) {
        return String.format("%d/%s", createDate.getYear(),
                StringUtils.leftPad(String.valueOf(createDate.getMonthValue()), 2, '0'));
    }


}
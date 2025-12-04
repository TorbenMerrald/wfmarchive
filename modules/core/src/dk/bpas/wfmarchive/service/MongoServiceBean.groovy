package dk.bpas.wfmarchive.service

import com.haulmont.cuba.core.EntityManager
import com.haulmont.cuba.core.Persistence
import com.haulmont.cuba.core.Query
import com.haulmont.cuba.core.Transaction
import com.haulmont.cuba.core.global.Configuration
import com.haulmont.cuba.core.global.DataManager
import com.haulmont.cuba.core.global.FileStorageException
import com.haulmont.cuba.core.global.GlobalConfig
import com.haulmont.cuba.core.global.Messages
import com.haulmont.cuba.security.app.Authentication
import com.haulmont.cuba.security.app.TrustedClientService
import com.mongodb.BasicDBObject
import com.mongodb.MongoCommandException
import com.mongodb.MongoGridFSException
import com.mongodb.client.*
import com.mongodb.client.gridfs.GridFSBucket
import com.mongodb.client.gridfs.GridFSBuckets
import com.mongodb.client.model.IndexOptions
import com.mongodb.client.model.Indexes
import com.mongodb.client.model.Updates
import dk.bpas.wfmarchive.config.AmazonS3Config
import dk.bpas.wfmarchive.core.MongoDBClientBean
import dk.bpas.wfmarchive.entity.Database
import dk.bpas.wfmarchive.entity.FolderTypeFields
import dk.bpas.wfmarchive.entity.Foldertype
import dk.bpas.wfmarchive.entity.SortOrderEnum
import dk.bpas.wfmarchive.pojos.Field
import dk.bpas.wfmarchive.pojos.MongoTempDocument
import groovy.util.logging.Slf4j
import org.apache.commons.io.FilenameUtils
import org.apache.commons.io.IOUtils
import org.bson.Document
import org.bson.types.ObjectId
import org.springframework.cache.annotation.Cacheable
import org.springframework.stereotype.Service

import javax.inject.Inject
import java.util.regex.Pattern

// import com.mongodb.MongoClientURI

import static com.mongodb.client.model.Filters.*
import static com.mongodb.client.model.Updates.combine
import static com.mongodb.client.model.Updates.set

@Service(MongoService.NAME)
@Slf4j
public class MongoServiceBean implements MongoService {

    public static final String DELETEDFIELD = "metadata.deleted"
    public static final String DELETEDBY = "metadata.deletedBy"
    public static final String DELETEDDATE = "metadata.deletedDate"
    public static final String DOCUMENTTYPE = "metadata.documentType"
    public static final String SORTDATE = "metadata.sortdate"


    private static def currentMongoUri
    private static def currentMongoUri_ReadOnly
    private static def currentMongoUri_To

    @Inject
    DataManager dataManager
    @Inject
    GlobalConfig globalConfig

    final FOLDERSFIELDDOT = "maps."
    final FOLDERSFIELD = "maps"
    @Inject
    Authentication authentication
    @Inject
    Persistence persistence
    @Inject
    TrustedClientService trustedClientService
    @Inject
    Configuration configuration
    @Inject
    Messages messages
    @Inject
    AmazonS3Service amazonS3Service
    @Inject
    MongoDBClientBean mongoDBClientBean
    @Inject
    DocumentTypeService documentTypeService
    @Inject
    AmazonS3Config amazonS3Config

    @Override
    @Cacheable(value = "getFieldsFromKey")
    def getFieldsFromKey(String tenant, String database, String keyName) {

        log.debug("Retrieving fields for key: ${tenant},${database},${keyName}")

        try {

            def foldertype = getFolderTypeFromKey(tenant, database, keyName)

            if (foldertype) {
                def foldertypefields = dataManager.load(FolderTypeFields.class).view("folderTypeFields-view")
                // Sorteringen af kolonnerne i oversigten over dokumenter, findes ved at sortere udfra feltet columnorder
                        .query("select e from wfmarchive_FolderTypeFields e where e.tenantId = :tenant and e.foldertype.id = :id order by e.columnorder asc")
                        .parameter("tenant", tenant)
                        .parameter("id", foldertype.id)
                        .list()

                if (foldertypefields.size() > 0) {
                    return foldertypefields
                } else {
                    throw new RuntimeException(messages.formatMessage(messages.getMainMessagePack(), "noFieldsDefinedForFolderType", tenant, database, keyName))
                }
            }

        } catch (RuntimeException ex) {
            throw ex
        }


    }

    @Override
    @Cacheable(value = "getFolderTypeFromKey")
    Foldertype getFolderTypeFromKey(String tenant, String database, String keyName) {

        log.debug("Retrieving fields for key: ${keyName}")

        try {

            Foldertype foldertype = dataManager.load(Foldertype.class).view("foldertype-view")
                    .query("select e from wfmarchive_Foldertype e where e.tenantId = :tenant and e.database.name = :database and e.name = :name")
                    .parameter("tenant", tenant)
                    .parameter("database", database)
                    .parameter("name", keyName)
                    .one()

            if (foldertype) {
                return foldertype
            }


        } catch (RuntimeException ex) {
            throw new RuntimeException(messages.formatMessage(messages.getMainMessagePack(), "noAccessOrKeyDoesNotExist", tenant, database, keyName))
        }


    }


    MongoClient getMongoClient() {

        /*if (currentMongoClient == null || currentMongoUri != mongoConfig.getMongoUri() || currentMongoUri_To != mongoConfig.getMongoUri_To()) {
            log.info("Setting up a new mongodb connection to: ${mongoConfig.getMongoUri()}")
            // Remember the current Mongo URI, so that we can compare and see whether it has been changed
            currentMongoUri = mongoConfig.getMongoUri()
            currentMongoUri_To = mongoConfig.getMongoUri_To()
            currentMongoClient = MongoClients.create(mongoConfig.getMongoUri())
            clientSession = currentMongoClient.startSession()
            log.info("Finished setting up a new mongodb connection to: ${mongoConfig.getMongoUri()}")
        }*/
        return mongoDBClientBean.mongoClientReference.get()
    }

    MongoClient getMongoClientFrom() {

        /* if (mongoClient_From == null || currentMongoUri != mongoConfig.getMongoUri()) {
             log.info("Setting up a new mongodb connection to: ${mongoConfig.getMongoUri()}")
             // Remember the current Mongo URI, so that we can compare and see whether it has been changed
             currentMongoUri = mongoConfig.getMongoUri()
             mongoClient_From = MongoClients.create(mongoConfig.getMongoUri())
             clientSession_from = mongoClient_From.startSession()
             log.info("Finished setting up a new mongodb connection to: ${mongoConfig.getMongoUri()}")
         }*/
        return mongoDBClientBean.mongoClientFromReference.get()
    }

    MongoClient getMongoClientReadOnlyFrom() {

        /*   if (mongoClient_ReadOnly == null || currentMongoUri_ReadOnly != mongoConfig.getMongoReadOnlyUri()) {
               log.info("Setting up a new mongodb readonly connection to: ${mongoConfig.getMongoReadOnlyUri()}")
               // Remember the current Mongo URI, so that we can compare and see whether it has been changed
               currentMongoUri_ReadOnly = mongoConfig.getMongoReadOnlyUri()
               mongoClient_ReadOnly = MongoClients.create(mongoConfig.getMongoReadOnlyUri())
               clientSession_from = mongoClient_ReadOnly.startSession()
               log.info("Finished setting up a new mongodb readonly connection to: ${mongoConfig.getMongoReadOnlyUri()}")
           }*/
        return mongoDBClientBean.mongoClientReadOnlyReference.get()
    }

    def getTempFilePathFromArchive(String database, String id) {
        try {
            // Connect to the MongoDB database.
            MongoDatabase mongoDatabase = getMongoClientFrom().getDatabase(database)

            // Get the "fs.files" collection from the MongoDB database.
            MongoCollection mongoCollection = mongoDatabase.getCollection("fs.files")

            // Query the MongoDB collection to find the document with the specified ID.
            Document doc = (Document) mongoCollection.find(eq("_id", new ObjectId(id))).first()

            // Check if document exists
            if (doc == null) {
                throw new IllegalArgumentException("Document with ID ${id} not found in database ${database}")
            }

            // Extract metadata from the MongoDB document.
            Document metadata = (Document) doc.get("metadata")
            if (metadata == null) {
                throw new IllegalArgumentException("Document with ID ${id} has no metadata in database ${database}")
            }

            // Check if file is stored in S3 (S3_enabled field may not exist for older documents)
            def s3_enabled = metadata.getString("S3_enabled")
            def s3_bucket = amazonS3Config.getS3Bucketname()
            def s3_key = metadata.getString("S3_key")

            // Extract file extension from the MongoDB document.
            String filename = doc.getString("filename")
            if (filename == null) {
                filename = "file"  // Default filename if none exists
            }
            String extension = FilenameUtils.getExtension(filename)

            // Create a temporary file to store the retrieved file.
            File tempFile = File.createTempFile("file-", "." + extension, new File(globalConfig.tempDir))

            // Check if file is stored in S3
            if (s3_enabled == "1" && s3_bucket != null && s3_key != null) {
                // Get the input stream from S3 and write it to the file output stream.
                amazonS3Service.openStream(s3_bucket, s3_key).withCloseable {is ->
                    new FileOutputStream(tempFile).withCloseable {fos -> IOUtils.copy(is, fos)
                    }
                }
            } else {
                // If file is not in S3, it must be in the MongoDB GridFS.
                GridFSBucket gridFSBucket = GridFSBuckets.create(mongoDatabase)
                new FileOutputStream(tempFile).withCloseable {fos ->
                    try {
                        // Try to download the file from GridFS.
                        gridFSBucket.downloadToStream(new ObjectId(id), fos)
                    } catch (MongoGridFSException ex) {
                        // If the file is not found in the GridFS, log the event and try to retrieve the file from the online archive.
                        log.info("Now trying to retrieve the file from online archive: database: ${database} - id: ${id}")

                        mongoDatabase = getMongoClientReadOnlyFrom().getDatabase(database)
                        gridFSBucket = GridFSBuckets.create(mongoDatabase)

                        // Download the file from the online archive.
                        new FileOutputStream(tempFile).withCloseable {fos2 -> gridFSBucket.downloadToStream(new ObjectId(id), fos2)
                        }

                        log.info("File retrieved from online archive: database: ${database} - id: ${id}")
                    }
                }
            }

            // Return the absolute path of the temporary file.
            return tempFile.absolutePath
        } catch (FileStorageException e) {
            // If any exceptions occur, log the error and throw a RuntimeException.
            // mongoClient_From = null
            log.error("Error while retrieving file from archive", e.getMessage())
            // Throw exception
            throw e
        }
    }


    MongoDatabase getMongoDatabase(String database) {
        try {
            return (MongoDatabase) getMongoClientFrom().getDatabase(database)
        }

        catch (RuntimeException e) {
            // mongoClient_From = null
            throw new RuntimeException(e.getMessage())
        }
    }

    ClientSession getCurrentClientSession() {
        return mongoDBClientBean.clientSessionReference.get()
    }

    def createIndex(String database, String deleteExisting) {

        // Obtain a reference to the database
        MongoDatabase mongoDatabase = getMongoDatabase(database)

        // Delete existing indexes if specified
        if (deleteExisting.equalsIgnoreCase("true")) {
            deleteIndex(mongoDatabase, "fs.files", "maps", database)
            deleteIndex(mongoDatabase, "fs.files", "s3key", database)
            deleteIndex(mongoDatabase, "fs.chunks", "sortdate", database)
            deleteIndex(mongoDatabase, "fs.files", "deleted", database)
            deleteIndex(mongoDatabase, "fs.files", "documenttype", database)
            deleteIndex(mongoDatabase, "fs.files", "mapsexist", database)
        }

        // Create indexes
        createMapsIndex(mongoDatabase, database)
        createSortDateIndex(mongoDatabase, database)
        createS3Index(mongoDatabase, database)
        createDeletedIndex(mongoDatabase, database)
        createDocumentTypeIndex(mongoDatabase, database)
        createMapsExistIndex(mongoDatabase, database)
    }

    def deleteIndex(MongoDatabase mongoDatabase, String collectionName, String indexName, String database) {
        log.info("Deleting index $indexName for: $database")
        try {
            mongoDatabase.getCollection(collectionName).dropIndex(indexName)
        } catch (MongoCommandException ex) {
            log.warn("Index $indexName does not exist for: $database - ${ex.message}")
        }
    }

    def createMapsIndex(MongoDatabase mongoDatabase, String database) {
        log.info("Creating maps index for: $database")
        try {
            mongoDatabase.getCollection("fs.files").createIndex(Indexes.compoundIndex(Indexes.ascending("maps.name"),
                    Indexes.ascending("maps.org"),
                    Indexes.ascending("maps.key"),
                    Indexes.descending("metadata.sortdate"),
                    Indexes.descending("uploadDate")),
                    new IndexOptions().name("maps").background(true))
        } catch (MongoCommandException ex) {
            log.warn("Index already exists for: $database - ${ex.message}")
        }
    }

    def createSortDateIndex(MongoDatabase mongoDatabase, String database) {
        log.info("Creating sortdate fs.chunks index for: $database")
        try {
            mongoDatabase.getCollection("fs.chunks").createIndex(Indexes.ascending("sortdate"),
                    new IndexOptions().name("sortdate").background(true))
        } catch (MongoCommandException ex) {
            log.warn("Index already exists for: $database - ${ex.message}")
        }
    }

    def createS3Index(MongoDatabase mongoDatabase, String database) {
        log.info("Creating s3 index for: $database")
        try {
            mongoDatabase.getCollection("fs.files").createIndex(Indexes.ascending("metadata.S3_key"),
                    new IndexOptions().name("s3key").background(true))
        } catch (MongoCommandException ex) {
            log.warn("Index already exists for: $database - ${ex.message}")
        }
    }

    def createDocumentTypeIndex(MongoDatabase mongoDatabase, String database) {
        log.info("Creating documenttype index for: $database")
        try {
            mongoDatabase.getCollection("fs.files").createIndex(Indexes.compoundIndex(Indexes.ascending("metadata.documenttype"),
                    Indexes.ascending("metadata.sortdate")),
                    new IndexOptions().name("documenttype").background(true))
        } catch (MongoCommandException ex) {
            log.warn("Index already exists for: $database - ${ex.message}")
        }
    }

    def createDeletedIndex(MongoDatabase mongoDatabase, String database) {
        log.info("Creating deleted index for: $database")
        try {
            mongoDatabase.getCollection("fs.files").createIndex(Indexes.ascending(DELETEDFIELD),
                    new IndexOptions().name("deleted").partialFilterExpression(new Document(DELETEDFIELD, new Document('$exists', true))).background(true))
        } catch (MongoCommandException ex) {
            log.warn("Index already exists for: $database - ${ex.message}")
        }
    }

    def createMapsExistIndex(MongoDatabase mongoDatabase, String database) {
        log.info("Creating maps exist index for: $database")
        try {
            mongoDatabase.getCollection("fs.files").createIndex(Indexes.ascending(FOLDERSFIELD),
                    new IndexOptions().name("mapsexist").background(true))
        } catch (MongoCommandException ex) {
            log.warn("Index already exists for: $database - ${ex.message}")
        }
    }

    def createIndexForAllDatabases(String deleteExisting) {

        //  String trustedClientPassword = configuration.getConfig(WebAuthConfig.class).getTrustedClientPassword();
        //  UserSession systemSession = trustedClientService.getSystemSession(trustedClientPassword);
        //  SecurityContext securityContext = new SecurityContext(systemSession);
        //  SecurityContext previousSecurityContext = AppContext.getSecurityContext();
        //  AppContext.setSecurityContext(securityContext);

        authentication.begin()
        Transaction tx = persistence.createTransaction()

        try {

            // Forbindelse til CUBA
            EntityManager em = persistence.getEntityManager()

            Query query = em.createQuery('select e from wfmarchive_Database e', Database.class)

            query.getResultList().each {database -> createIndex(database.name, deleteExisting)
            }

            return "Index creation ok"

        } catch (Exception ex) {

            log.error(ex.message)
            return ex.message

        } finally {

            tx.end()
            authentication.end()
        }

    }

    def getMongoDataCount(String database, LinkedHashMap mapsFilter) {

        try {

            MongoDatabase mongoDatabase = getMongoClientFrom().getDatabase(database);

            MongoCollection mongoCollection = mongoDatabase.getCollection("fs.files")

            Document foldersRoot = new Document()
            Document folderKeysQuery = new Document()

            // Only find documents that have not been deleted. Test deleted field for null or false
            foldersRoot.append(DELETEDFIELD, new Document().append('$ne', true))

            if (mapsFilter) {

                // Opbygning af søgekriteriet for folderne
                mapsFilter.each {entry ->
                    if (entry.key.toString().contains(getFOLDERSFIELDDOT())) {
                        folderKeysQuery.append(entry.key.toString().replace(getFOLDERSFIELDDOT(), ''), entry.value)
                    } else {
                        // Alle andre parametre opfattes som søgekriterier
                        foldersRoot.append(entry.key.toString(), entry.value)
                    }
                }

                log.info(folderKeysQuery.toMapString())
                foldersRoot.append(getFOLDERSFIELD(), new Document().append('$elemMatch', folderKeysQuery))
            }


            log.info(foldersRoot.toMapString())

            return mongoCollection.countDocuments(foldersRoot)


        } catch (RuntimeException e) {
            // mongoClient_From = null
            throw new RuntimeException(e.getMessage())
        }
    }

    def getMongoDataPage(String tenant, String database, LinkedHashMap mapsFilter, LinkedHashMap searchFilter, int start, int pageSize, SortOrderEnum sortOrderEnum) {
        def mongoDocuments = []

        try {

            MongoDatabase mongoDatabase = getMongoClientFrom().getDatabase(database);

            MongoCollection mongoCollection = mongoDatabase.getCollection("fs.files")

            Document foldersRoot = new Document()
            Document folderKeysQuery = new Document()

            // Only find documents that have not been deleted. Test deleted field for null or false
            foldersRoot.append(DELETEDFIELD, new Document().append('$ne', true))

            searchFilter.each {key, value ->

                def keyString = key.toString()

                // 1) If key is "$and" or "$or", value should be a List of conditions.
                //    Just append them directly so they become top-level logical operators.
                if (keyString == '$and' || key == '$or') {
                    // value is presumably a List of sub-condition maps
                    foldersRoot.append(key.toString(), value)

                    // 2) If value is a Map, treat it as a set of operators, e.g. { "$gte": 2023-01-01 } or { "$exists": false }
                } else if (value instanceof Map) {
                    foldersRoot.append(keyString, new Document(value))

                    // 3) If value is a List, we assume an "$in" condition (since inFilter yields lists).
                } else if (value instanceof List) {
                    foldersRoot.append(keyString, new Document('$in', value))

                    // 4) Otherwise, treat it as a single-string "pattern" → case-insensitive regex
                } else if (value instanceof String) {
                    Pattern regex = Pattern.compile(value, Pattern.CASE_INSENSITIVE)
                    foldersRoot.append(keyString, regex)
                }
            }

            if (mapsFilter) {

                // Opbygning af søgekriteriet for folderne
                mapsFilter.each {entry ->
                    if (entry.key.toString().contains(getFOLDERSFIELDDOT())) {
                        folderKeysQuery.append(entry.key.toString().replace(getFOLDERSFIELDDOT(), ''), entry.value)
                    } else {
                        // Alle andre parametre opfattes som søgekriterier
                        foldersRoot.append(entry.key.toString(), entry.value)
                    }
                }

                //  log.info(folderKeysQuery.toMapString())

                foldersRoot.append(getFOLDERSFIELD(), new Document().append('$elemMatch', folderKeysQuery))

            }


            log.info(foldersRoot.toMapString())

            MongoCursor<Document> iterator
            if (sortOrderEnum == SortOrderEnum.DESCENDING) {
                BasicDBObject sort = new BasicDBObject()
                sort.put("metadata.sortdate", -1)
                sort.put("uploadDate", -1)
                iterator = mongoCollection.find(foldersRoot).sort(sort).skip(start).limit(pageSize).noCursorTimeout(true).iterator()
            } else {
                BasicDBObject sort = new BasicDBObject()
                sort.put("metadata.sortdate", 1)
                sort.put("uploadDate", 1)
                iterator = mongoCollection.find(foldersRoot).sort(sort).skip(start).limit(pageSize).noCursorTimeout(true).iterator()
            }


            // Hent alle dokumenterne der er fundet
            while (iterator.hasNext()) {

                Document doc = iterator.next()
                MongoTempDocument mongoDocument = getMongoDocument(doc)

                if (documentTypeService.isDocumentTypeSecured(tenant, database, mongoDocument.documentType)) {
                    if (documentTypeService.isUserAccessToDocumentType(tenant, database, mongoDocument.documentType)) {
                        mongoDocuments.add(mongoDocument)
                    }
                } else {
                    mongoDocuments.add(mongoDocument)
                }

            }

            return mongoDocuments


        } catch (RuntimeException e) {
            // mongoClient_From = null
            throw new RuntimeException(e.getMessage())
        }

    }

    def getMongoDataOne(String database, String documentid) {

        def mongoDocuments = []

        try {

            MongoDatabase mongoDatabase = getMongoClientFrom().getDatabase(database);

            MongoCollection mongoCollection = mongoDatabase.getCollection("fs.files")

            Document doc = (Document) mongoCollection.find(eq("_id", new ObjectId(documentid))).first()

            return doc

        } catch (RuntimeException e) {
            // mongoClient_From = null
            throw new RuntimeException(e.getMessage())
        }

    }

    def addCommentToDocument(String database, String documentid, String comment, String username) {

        MongoDatabase mongoDatabase = this.getMongoDatabase(database)
        MongoCollection mongoCollection = mongoDatabase.getCollection("fs.files")

        ObjectId objectId = new ObjectId(documentid)

        // Document newComment = new Document().append("createdDate", new Date()).append("comment": comment).append("author", username)
        Document newComment = new Document()
        newComment.append("comment", comment)
        newComment.append("author", username)
        newComment.append("createdDate", new Date())

        mongoCollection.findOneAndUpdate(eq("_id", objectId), Updates.addToSet("comments", newComment))

    }

    private MongoTempDocument getMongoDocument(Document doc) {
        MongoTempDocument mongoDocument = new MongoTempDocument()
        Document metadata = doc.get('metadata')

        mongoDocument.id = doc.getObjectId('_id').toString()
        mongoDocument.mimetype = doc.getString('contentType')
        mongoDocument.filename = doc.getString('filename')
        mongoDocument.documentType = metadata.getString('documentType')
        mongoDocument.isComments = doc.get('comments') != null || metadata.get('wfcomment') != null

        // Initialize [mongoFields] list
        mongoDocument.mongoFields = []

        def keys = metadata.keySet()
        Iterator it = keys.iterator()

        it.each {field ->
            def object = metadata.get(field)
            String fieldtype = object.getClass().getSimpleName()

            switch (fieldtype) {
                case 'String':
                    addField(mongoDocument, (String) object, field, fieldtype)
                    break
                case 'Double':
                    addField(mongoDocument, (Double) object, field, fieldtype)
                    break
                case 'integer':
                    addField(mongoDocument, (Integer) object, field, fieldtype)
                    break
                case 'Long':
                    addField(mongoDocument, (Long) object, field, fieldtype)
                    break
                case 'Integer':
                    addField(mongoDocument, (Integer) object, field, fieldtype)
                    break
                case 'Date':
                    addField(mongoDocument, (Date) object, field, fieldtype)
                    break
                case 'Currency':
                    addField(mongoDocument, (BigDecimal) object, field, fieldtype)
                    break
            }
        }

        return mongoDocument
    }

    private void addField(MongoTempDocument mongoDocument, Object object, String field, String fieldtype) {
        Field f = new Field()
        f.value = object
        f.name = field
        f.type = fieldtype

        mongoDocument.mongoFields.add(f)
    }

    def restructureFolders(String database, String topFolderName, String folderFieldName) {

        try {

            log.info("Running restructureFolders for ${database}, ${topFolderName}")

            def countDocuments = 0

            MongoDatabase mongoDatabase = getMongoClientFrom().getDatabase(database);
            MongoCollection mongoFolderCollection = mongoDatabase.getCollection("fs.folders")
            MongoCollection mongoDocumentCollection = mongoDatabase.getCollection("fs.files")

            // Slet de eksisterende folderNames felter, men kun hvis der er tale om et gammelt dokument
            // mongoDocumentCollection.updateMany(and(exists(folderFieldName), ne('convertedFromFolderStructure', true)), new Document('$unset', new Document(folderFieldName, '')))

            // Vi ønsker at finde den øverste folder
            def iterator = mongoFolderCollection.find(eq("name", topFolderName)).noCursorTimeout(true).iterator()

            while (iterator.hasNext()) {

                Document folderDoc = iterator.next()
                def topFolderId = folderDoc.getObjectId("_id")

                log.info("The top folder '${topFolderName}' was found with ID: ${topFolderId}")

                MongoCursor<Document> subIterator = mongoFolderCollection.find(eq("parent", topFolderId)).noCursorTimeout(true).iterator()

                while (subIterator.hasNext()) {

                    Document subFolderDoc = subIterator.next()
                    def subFolderId = subFolderDoc.getObjectId("_id")
                    def subFolderName = subFolderDoc.getString("name")

                    log.info("The subfolder '${subFolderName}' was found with ID: ${subFolderId}")

                    MongoCursor<Document> docIterator = mongoDocumentCollection.find(eq(getFOLDERSFIELD(), subFolderId)).noCursorTimeout(true).iterator()

                    while (docIterator.hasNext()) {

                        Document doc = docIterator.next()

                        if (!doc.getBoolean('convertedFromFolderStructure')) {

                            mongoDocumentCollection.updateOne(doc, set("convertedFromFolderStructure", true))

                            Document docFields = new Document()
                            docFields.append(folderFieldName, subFolderName)

                            mongoDocumentCollection.updateOne(doc, new Document('$push', docFields))

                            countDocuments = countDocuments + 1

                        }


                    }
                }

            }

            return "Updated folders on ${countDocuments.toString()} documents"


        } catch (RuntimeException e) {
            // mongoClient_From = null
            throw new RuntimeException(e.getMessage())
        }
    }

    def copyInternalField(String database, String internalFieldName, String folderFieldName) {

        try {

            log.info("Copy internal field from ${internalFieldName} to ${folderFieldName}")

            def countDocuments = 0

            String fieldName = internalFieldName.replace('metadata.', '')
            internalFieldName = fieldName

            MongoDatabase mongoDatabase = getMongoClientFrom().getDatabase(database);
            MongoCollection mongoDocumentCollection = mongoDatabase.getCollection("fs.files")

            def docIterator = mongoDocumentCollection.find(and(exists('metadata.' + fieldName), ne('copyFromInternalToExternal', true))).noCursorTimeout(true).iterator()

            while (docIterator.hasNext()) {

                Document doc = docIterator.next()

                Document docMetadata = doc.get('metadata', Document.class)

                if (docMetadata.getString(fieldName)) {

                    mongoDocumentCollection.updateOne(doc, set("copyFromInternalToExternal", true))

                    Document docFields = new Document()
                    docFields.append(folderFieldName, docMetadata.getString(fieldName))

                    mongoDocumentCollection.updateOne(doc, new Document('$push', docFields))

                    countDocuments = countDocuments + 1

                }


            }

            log.info("Updated on ${countDocuments.toString()} documents")

            return "Updated on ${countDocuments.toString()} documents"

        } catch (RuntimeException e) {
            // mongoClient_From = null
            throw new RuntimeException(e.getMessage())
        }
    }

    def copyDocumentsMultiple(String FromDatabaseList, String ToDatabase, String nDocuments) {

        def FromDatabase = FromDatabaseList.tokenize(',[]')

        FromDatabase.each {String fromDataBase -> copyDocuments(fromDataBase, ToDatabase, nDocuments)
        }

    }

    @Override
    def copyDocuments(String FromDatabase, String ToDatabase, String nDocuments) {

        log.info("Running copy documents from ${FromDatabase}, ${ToDatabase}")

        int nMaxDocuments = nDocuments.toInteger()
        int nCount = 0

        def iterator = getMongoClientFrom().getDatabase(FromDatabase).getCollection("fs.files").find(exists("MovedToNewHost", false)).limit(nMaxDocuments).noCursorTimeout(true).iterator()

        def dbTo = getMongoClient(mongoClient_To).getDatabase(ToDatabase)
        def dbFrom = getMongoClientFrom().getDatabase(FromDatabase)

        def collTo = dbTo.getCollection("fs.files")
        def collFrom = dbFrom.getCollection("fs.files")

        while (iterator.hasNext()) {
            Document doc = iterator.next()

            def id = doc.getObjectId("_id")

            collTo.insertOne(new Document(doc));
            collTo.updateOne(eq("_id", id), combine(set("domainName", FromDatabase), set("convertedFrom", FromDatabase)));

            collFrom.updateOne(doc, new Document('$push', new Document("MovedToNewHost", true)))

            nCount = nCount + 1
        }

        def iteratorFolder = getMongoClientFrom().getDatabase(FromDatabase).getCollection("fs.chunks").find(exists("MovedToNewHost", false)).limit(nMaxDocuments).noCursorTimeout(true).iterator()

        def collChunksTo = dbTo.getCollection("fs.chunks")
        def collChunksFrom = dbFrom.getCollection("fs.chunks")


        while (iteratorFolder.hasNext()) {
            Document doc = iteratorFolder.next()

            def id = doc.getObjectId("_id")

            collChunksTo.insertOne(new Document(doc));
            collChunksTo.updateOne(eq("_id", id), combine(set("domainName", FromDatabase), set("convertedFrom", FromDatabase)))

            collChunksFrom.updateOne(doc, new Document('$push', new Document("MovedToNewHost", true)))

            nCount = nCount + 1
        }


        log.info("Starting to count after copying")

        def nRecordsToConvert = getMongoClientFrom().getDatabase(FromDatabase).getCollection("fs.files").count()

        log.info("Records to convert: ${nRecordsToConvert}")

        //     nRecordsToConvert = nRecordsToConvert + mongoClient_From.getDatabase(FromDatabase).getCollection("fs.chunks").count()

        log.info("Records to convert: ${nRecordsToConvert}")

        def nRecordsConverted = getMongoClientFrom().getDatabase(ToDatabase).getCollection("fs.files").count(eq("convertedFrom", FromDatabase))

        log.info("Records converted: ${nRecordsConverted}")

        //     nRecordsConverted = nRecordsConverted + mongoClient_To.getDatabase(ToDatabase).getCollection("fs.chunks").count(eq("convertedFrom", FromDatabase))

        log.info("Records converted: ${nRecordsConverted}")

        def message
        if (nRecordsToConvert == nRecordsConverted) {
            message = "Copied ${nCount.toString()} documents from ${FromDatabase} to ${ToDatabase} - ${nRecordsConverted} out of ${nRecordsToConvert} - FINISHED copying"
        } else {
            message = "Copied ${nCount.toString()} documents from ${FromDatabase} to ${ToDatabase} - ${nRecordsConverted} out of ${nRecordsToConvert}"
        }


        return message


    }
}
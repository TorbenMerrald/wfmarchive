package dk.bpas.wfmarchive.service

import com.haulmont.cuba.core.EntityManager
import com.haulmont.cuba.core.Persistence
import com.haulmont.cuba.core.Query
import com.haulmont.cuba.core.Transaction
import com.haulmont.cuba.core.global.Configuration
import com.haulmont.cuba.core.global.DataManager
import com.haulmont.cuba.core.global.GlobalConfig
import com.haulmont.cuba.core.sys.AppContext
import com.haulmont.cuba.core.sys.SecurityContext
import com.haulmont.cuba.security.app.Authentication
import com.haulmont.cuba.security.app.TrustedClientService
import com.haulmont.cuba.security.global.UserSession
import com.mongodb.BasicDBObject
import com.mongodb.DBObject
import com.mongodb.MongoClient
import com.mongodb.MongoClientURI
import com.mongodb.client.MongoCollection
import com.mongodb.client.MongoCursor
import com.mongodb.client.MongoDatabase
import com.mongodb.client.gridfs.GridFSBucket
import com.mongodb.client.gridfs.GridFSBuckets
import com.mongodb.client.internal.MongoDatabaseImpl
import com.mongodb.client.model.IndexOptions
import com.mongodb.client.model.Indexes
import com.mongodb.client.model.Updates
import com.mongodb.operation.OrderBy


import com.mongodb.client.model.Filters
import dk.bpas.wfmarchive.config.MongoConfig
import dk.bpas.wfmarchive.entity.Database
import dk.bpas.wfmarchive.entity.FolderTypeFields
import dk.bpas.wfmarchive.entity.Foldertype
import dk.bpas.wfmarchive.entity.SortOrderEnum
import dk.bpas.wfmarchive.pojos.Field
import dk.bpas.wfmarchive.pojos.MongoTempDocument
import dk.bpas.wfmarchive.pojos.MongoTempFields
import groovy.json.JsonBuilder
import groovy.util.logging.Slf4j
import org.apache.commons.io.FileUtils
import org.apache.commons.io.FilenameUtils
import org.bson.Document
import org.bson.conversions.Bson
import org.bson.types.ObjectId
import org.springframework.stereotype.Service

import javax.inject.Inject
import java.time.LocalDate
import java.util.regex.Pattern

import static com.mongodb.client.model.Filters.*
import static com.mongodb.client.model.Filters.or
import static com.mongodb.client.model.Updates.combine
import static com.mongodb.client.model.Updates.currentTimestamp
import static com.mongodb.client.model.Updates.set

@Service(MongoService.NAME)
@Slf4j
public class MongoServiceBean implements MongoService {

    @Inject
    private MongoConfig mongoConfig;

    protected MongoClient mongoClient_From
    protected MongoClientURI mongoClientURI_From


    protected MongoClient mongoClient_To
    protected MongoClientURI mongoClientURI_To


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

    @Override
    def getFieldsFromKey(String keyName) {


        log.debug("Retrieving fields for key: ${ keyName }")

        try {

            def foldertype = dataManager.load(Foldertype.class).view("foldertype-view")
                    .query("select e from wfmarchive_Foldertype e where e.name = :name")
                    .parameter("name", keyName)
                    .one()

            if (foldertype) {
                def foldertypefields = dataManager.load(FolderTypeFields.class).view("folderTypeFields-view")
                // Sorteringen af kolonnerne i oversigten over dokumenter, findes ved at sortere udfra feltet columnorder
                        .query("select e from wfmarchive_FolderTypeFields e where e.foldertype.id = :id order by e.columnorder asc")
                        .parameter("id", foldertype.id)
                        .list()

                if (foldertypefields.size() > 0) {
                    return foldertypefields
                } else {

                    throw new RuntimeException("You have not defined any fields for key: ${ keyName }")

                }


            }

        } catch (RuntimeException ex) {

            throw ex

        }


    }

    @Override
    Foldertype getFolderTypeFromKey(String keyName) {

        log.debug("Retrieving fields for key: ${ keyName }")

        try {

            Foldertype foldertype = dataManager.load(Foldertype.class).view("foldertype-view")
                    .query("select e from wfmarchive_Foldertype e where e.name = :name")
                    .parameter("name", keyName)
                    .one()

            if (foldertype) {
                return foldertype
            }


        } catch (RuntimeException ex) {

            throw new RuntimeException("The key: ${ keyName } is not defined. Goto Configuration/Foldertypes")
        }


    }


    def getTempFilePathFromMongo(String database, String id) {

        try {

            if (mongoClient_From == null || (!mongoClientURI_From.getURI().equalsIgnoreCase(mongoConfig.getMongoUri()))) {
                log.info("Setting up a new mongodb connection to: ${ mongoConfig.getMongoUri() }")
                mongoClientURI_From = new MongoClientURI(mongoConfig.getMongoUri())
                mongoClient_From = new MongoClient(mongoClientURI_From)
            }

            MongoDatabase mongoDatabase = mongoClient_From.getDatabase(database)

            MongoCollection mongoCollection = mongoDatabase.getCollection("fs.files")

            Document doc = (Document) mongoCollection.find(eq("_id", new ObjectId(id))).first()

            String extension = FilenameUtils.getExtension(doc.getString("filename"))

            GridFSBucket gridFSBucket = GridFSBuckets.create(mongoDatabase)


            File tempFile = File.createTempFile("file-", "." + extension, new File(globalConfig.tempDir))

            log.debug(tempFile.toString())

            FileOutputStream fos = new FileOutputStream(tempFile)
            gridFSBucket.downloadToStream(new ObjectId(id), fos)

            return tempFile.absolutePath


        } catch (RuntimeException e) {

            mongoClient_From = null
            throw new RuntimeException(e.getMessage())

        }
    }

    MongoDatabase getMongoDatabase(String database) {
        try {

            if (mongoClient_From == null || (!mongoClientURI_From.getURI().equalsIgnoreCase(mongoConfig.getMongoUri()))) {
                log.info("Setting up a new mongodb connection to: ${ mongoConfig.getMongoUri() }")
                mongoClientURI_From = new MongoClientURI(mongoConfig.getMongoUri())
                mongoClient_From = new MongoClient(mongoClientURI_From)
            }

            return (MongoDatabase) mongoClient_From.getDatabase(database);
        }

        catch (RuntimeException e) {
            mongoClient_From = null
            throw new RuntimeException(e.getMessage())
        }
    }

    def createIndex(String database) {

        MongoDatabase mongoDatabase = getMongoDatabase(database)

        IndexOptions indexOptions = new IndexOptions()

        // Name of the index
        indexOptions.name("maps")
        // Create the index in the background to prevent blocking operations
        indexOptions.background(true)

        log.info("Creating index for: ${ database }")
        // Create the index if it does not exist
        mongoDatabase.getCollection("fs.files").createIndex(Indexes.compoundIndex(Indexes.ascending("maps"), Indexes.descending("metadata.sortdate")), indexOptions)

    }

    def createIndexForAllDatabases() {

        String trustedClientPassword = configuration.getConfig(WebAuthConfig.class).getTrustedClientPassword();
        UserSession systemSession = trustedClientService.getSystemSession(trustedClientPassword);
        SecurityContext securityContext = new SecurityContext(systemSession);
        SecurityContext previousSecurityContext = AppContext.getSecurityContext();
        AppContext.setSecurityContext(securityContext);

        authentication.begin()
        Transaction tx = persistence.createTransaction()

        try {

            // Forbindelse til CUBA
            EntityManager em = persistence.getEntityManager()

            Query query = em.createQuery('select e from wfmarchive_Database e', Database.class)

            query.getResultList().each {database ->
                createIndex(database.name)
            }


        } catch (Exception ex) {

            log.error(ex.message)

        } finally {

            tx.end()
            authentication.end()
        }

    }

    def getMongoDataCount(String database, LinkedHashMap jsonFilter) {

        try {

            if (mongoClient_From == null || (!mongoClientURI_From.getURI().equalsIgnoreCase(mongoConfig.getMongoUri()))) {
                log.info("Setting up a new mongodb connection to: ${ mongoConfig.getMongoUri() }")
                mongoClientURI_From = new MongoClientURI(mongoConfig.getMongoUri())
                mongoClient_From = new MongoClient(mongoClientURI_From)
            }

            MongoDatabase mongoDatabase = mongoClient_From.getDatabase(database);

            MongoCollection mongoCollection = mongoDatabase.getCollection("fs.files").noCursorTimeout(true)

            Document foldersRoot = new Document()
            Document folderKeysQuery = new Document()

            // Opbygning af søgekriteriet for folderne
            jsonFilter.each {entry ->
                if (entry.key.toString().contains(getFOLDERSFIELDDOT())) {
                    folderKeysQuery.append(entry.key.toString().replace(getFOLDERSFIELDDOT(), ''), entry.value)
                } else {
                    // Alle andre parametre opfattes som søgekriterier
                    foldersRoot.append(entry.key.toString(), entry.value)
                }
            }

            foldersRoot.append(getFOLDERSFIELD(), folderKeysQuery)

            log.debug(foldersRoot.toMapString())

            return mongoCollection.countDocuments(foldersRoot)


        } catch (RuntimeException e) {
            mongoClient_From = null
            throw new RuntimeException(e.getMessage())
        }
    }

    def getMongoDataPage(String database, LinkedHashMap jsonFilter, LinkedHashMap searchFilter, int start, int pageSize, SortOrderEnum sortOrderEnum) {
        def mongoDocuments = []

        try {

            if (mongoClient_From == null || (!mongoClientURI_From.getURI().equalsIgnoreCase(mongoConfig.getMongoUri()))) {
                log.info("Setting up a new mongodb connection to: ${ mongoConfig.getMongoUri() }")
                mongoClientURI_From = new MongoClientURI(mongoConfig.getMongoUri())
                mongoClient_From = new MongoClient(mongoClientURI_From)
            }


            MongoDatabase mongoDatabase = mongoClient_From.getDatabase(database);

            MongoCollection mongoCollection = mongoDatabase.getCollection("fs.files")

            Document foldersRoot = new Document()
            Document folderKeysQuery = new Document()

            // Hvis søgefilteret har en værdi, så tilføj til filteret
            searchFilter.each {entry ->
                // Alle andre parametre opfattes som søgekriterier
                Pattern regex = Pattern.compile(entry.value, Pattern.CASE_INSENSITIVE);
                foldersRoot.append(entry.key.toString(), regex)
            }

            // Opbygning af søgekriteriet for folderne
            jsonFilter.each {entry ->
                if (entry.key.toString().contains(getFOLDERSFIELDDOT())) {
                    folderKeysQuery.append(entry.key.toString().replace(getFOLDERSFIELDDOT(), ''), entry.value)
                } else {
                    // Alle andre parametre opfattes som søgekriterier
                    foldersRoot.append(entry.key.toString(), entry.value)
                }
            }

            foldersRoot.append(getFOLDERSFIELD(), folderKeysQuery)

            log.debug(foldersRoot.toMapString())

            MongoCursor<Document> iterator
            if (sortOrderEnum == SortOrderEnum.DESCENDING) {
                iterator = mongoCollection.find(foldersRoot).sort(new BasicDBObject("_id", OrderBy.DESC.getIntRepresentation())).skip(start).limit(pageSize).noCursorTimeout(true).iterator()
            } else {
                iterator = mongoCollection.find(foldersRoot).sort(new BasicDBObject("_id", OrderBy.ASC.getIntRepresentation())).skip(start).limit(pageSize).noCursorTimeout(true).iterator()
            }


            // Hent alle dokumenterne der er fundet
            while (iterator.hasNext()) {

                // Klasse som temporært opbevarer feltværdierne
                MongoTempDocument mongoDocument = new MongoTempDocument()
                Document doc = iterator.next()
                mongoDocuments.add(getMongoDocument(doc))

            }

            return mongoDocuments


        } catch (RuntimeException e) {
            mongoClient_From = null
            throw new RuntimeException(e.getMessage())
        }

    }

    def getMongoDataOne(String database, String documentid) {

        def mongoDocuments = []

        try {

            if (mongoClient_From == null || (!mongoClientURI_From.getURI().equalsIgnoreCase(mongoConfig.getMongoUri()))) {
                log.info("Setting up a new mongodb connection to: ${ mongoConfig.getMongoUri() }")
                mongoClientURI_From = new MongoClientURI(mongoConfig.getMongoUri())
                mongoClient_From = new MongoClient(mongoClientURI_From)
            }

            MongoDatabase mongoDatabase = mongoClient_From.getDatabase(database);

            MongoCollection mongoCollection = mongoDatabase.getCollection("fs.files")

            Document doc = (Document) mongoCollection.find(eq("_id", new ObjectId(documentid))).first()

            return doc

        } catch (RuntimeException e) {
            mongoClient_From = null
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

        // We only care for fields in the metadata part
        Document metadata = (Document) doc.get("metadata")

        mongoDocument.id = doc.getObjectId("_id").toString()

        mongoDocument.mimetype = doc.getString("contentType")
        mongoDocument.filename = doc.getString("filename")

        if (doc.get("comments")) {
            mongoDocument.isComments = true
        } else {
            mongoDocument.isComments = false
        }

        mongoDocument.mongoFields = []


        // log.debug(metadata.toJson())

        def keys = metadata.keySet()
        Iterator it = keys.iterator()

        // Undersøg hvert felt
        it.each {field ->

            // log.debug(field)

            def object = metadata.get(field)
            String fieldtype = object.getClass().getSimpleName()

            // log.debug(fieldtype)

            // Hvilken felttype
            switch (fieldtype) {
                case "String":
                    String value = (String) object
                    // log.debug(value)
                    Field f = new Field()
                    f.value = value
                    f.name = field
                    f.type = fieldtype
                    mongoDocument.mongoFields.add(f)
                    break
                case "Double":
                    Double value = (Double) object
                    // log.debug(value.toString())
                    Field f = new Field()
                    f.value = value
                    f.name = field
                    f.type = fieldtype
                    mongoDocument.mongoFields.add(f)
                    break
                case "integer":
                    Integer value = (Integer) object
                    // log.debug(value.toString())
                    Field f = new Field()
                    f.value = value
                    f.name = field
                    f.type = fieldtype
                    mongoDocument.mongoFields.add(f)
                    break
                case "Date":
                    Date value = (Date) object
                    // log.debug(value.toString())
                    Field f = new Field()
                    f.value = value
                    f.name = field
                    f.type = fieldtype
                    mongoDocument.mongoFields.add(f)
                    break
                case "Currency":
                    BigDecimal value = (BigDecimal) object
                    // log.debug(value.toString())
                    Field f = new Field()
                    f.value = value
                    f.name = field
                    f.type = fieldtype
                    mongoDocument.mongoFields.add(f)
                    break
            }

        }


        return mongoDocument

    }

    def restructureFolders(String database, String topFolderName, String folderFieldName) {

        try {

            log.info("Running restructureFolders for ${ database }, ${ topFolderName }")

            if (mongoClient_From == null || (!mongoClientURI_From.getURI().equalsIgnoreCase(mongoConfig.getMongoUri()))) {
                log.info("Setting up a new mongodb connection to: ${ mongoConfig.getMongoUri() }")
                mongoClientURI_From = new MongoClientURI(mongoConfig.getMongoUri())
                mongoClient_From = new MongoClient(mongoClientURI_From)
            }


            def countDocuments = 0

            MongoDatabase mongoDatabase = mongoClient_From.getDatabase(database);
            MongoCollection mongoFolderCollection = mongoDatabase.getCollection("fs.folders")
            MongoCollection mongoDocumentCollection = mongoDatabase.getCollection("fs.files")

            // Slet de eksisterende folderNames felter, men kun hvis der er tale om et gammelt dokument
            // mongoDocumentCollection.updateMany(and(exists(folderFieldName), ne('convertedFromFolderStructure', true)), new Document('$unset', new Document(folderFieldName, '')))

            // Vi ønsker at finde den øverste folder
            def iterator = mongoFolderCollection.find(eq("name", topFolderName)).noCursorTimeout(true).iterator()

            while (iterator.hasNext()) {

                Document folderDoc = iterator.next()
                def topFolderId = folderDoc.getObjectId("_id")

                log.info("The top folder '${ topFolderName }' was found with ID: ${ topFolderId }")

                MongoCursor<Document> subIterator = mongoFolderCollection.find(eq("parent", topFolderId)).noCursorTimeout(true).iterator()

                while (subIterator.hasNext()) {

                    Document subFolderDoc = subIterator.next()
                    def subFolderId = subFolderDoc.getObjectId("_id")
                    def subFolderName = subFolderDoc.getString("name")

                    log.info("The subfolder '${ subFolderName }' was found with ID: ${ subFolderId }")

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

            return "Updated folders on ${ countDocuments.toString() } documents"


        } catch (RuntimeException e) {
            mongoClient_From = null
            throw new RuntimeException(e.getMessage())
        }
    }

    def copyInternalField(String database, String internalFieldName, String folderFieldName) {

        try {

            log.info("Copy internal field from ${ internalFieldName } to ${ folderFieldName }")

            if (mongoClient_From == null || (!mongoClientURI_From.getURI().equalsIgnoreCase(mongoConfig.getMongoUri()))) {
                log.info("Setting up a new mongodb connection to: ${ mongoConfig.getMongoUri() }")
                mongoClientURI_From = new MongoClientURI(mongoConfig.getMongoUri())
                mongoClient_From = new MongoClient(mongoClientURI_From)
            }

            def countDocuments = 0

            String fieldName = internalFieldName.replace('metadata.', '')
            internalFieldName = fieldName

            MongoDatabase mongoDatabase = mongoClient_From.getDatabase(database);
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

            log.info("Updated on ${ countDocuments.toString() } documents")

            return "Updated on ${ countDocuments.toString() } documents"

        } catch (RuntimeException e) {
            mongoClient_From = null
            throw new RuntimeException(e.getMessage())
        }
    }

    def copyDocumentsMultiple(String FromDatabaseList, String ToDatabase, String nDocuments) {

        def FromDatabase = FromDatabaseList.tokenize(',[]')

        FromDatabase.each {String fromDataBase ->
            copyDocuments(fromDataBase, ToDatabase, nDocuments)
        }

    }

    @Override
    def copyDocuments(String FromDatabase, String ToDatabase, String nDocuments) {


        log.info("Running copy documents from ${ FromDatabase }, ${ ToDatabase }")

        if (mongoClient_From == null || (!mongoClientURI_From.getURI().equalsIgnoreCase(mongoConfig.getMongoUri()))) {
            log.info("Setting up a new mongodb connection to: ${ mongoConfig.getMongoUri() }")
            mongoClientURI_From = new MongoClientURI(mongoConfig.getMongoUri())
            mongoClient_From = new MongoClient(mongoClientURI_From)
        }

        if (mongoClient_To == null || (!mongoClientURI_To.getURI().equalsIgnoreCase(mongoConfig.getMongoUri_To()))) {
            log.info("Setting up a new mongodb connection to: ${ mongoConfig.getMongoUri_To() }")
            mongoClientURI_To = new MongoClientURI(mongoConfig.getMongoUri_To())
            mongoClient_To = new MongoClient(mongoClientURI_To)
        }

        int nMaxDocuments = nDocuments.toInteger()
        int nCount = 0

        def iterator = mongoClient_From.getDatabase(FromDatabase).getCollection("fs.files").find(exists("MovedToNewHost", false)).limit(nMaxDocuments).noCursorTimeout(true).iterator()

        def dbTo = mongoClient_To.getDatabase(ToDatabase)
        def dbFrom = mongoClient_From.getDatabase(FromDatabase)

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

        def iteratorFolder = mongoClient_From.getDatabase(FromDatabase).getCollection("fs.chunks").find(exists("MovedToNewHost", false)).limit(nMaxDocuments).noCursorTimeout(true).iterator()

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

        def nRecordsToConvert = mongoClient_From.getDatabase(FromDatabase).getCollection("fs.files").count()

        log.info("Records to convert: ${ nRecordsToConvert }")

        //     nRecordsToConvert = nRecordsToConvert + mongoClient_From.getDatabase(FromDatabase).getCollection("fs.chunks").count()

        log.info("Records to convert: ${ nRecordsToConvert }")

        def nRecordsConverted = mongoClient_To.getDatabase(ToDatabase).getCollection("fs.files").count(eq("convertedFrom", FromDatabase))

        log.info("Records converted: ${ nRecordsConverted }")

        //     nRecordsConverted = nRecordsConverted + mongoClient_To.getDatabase(ToDatabase).getCollection("fs.chunks").count(eq("convertedFrom", FromDatabase))

        log.info("Records converted: ${ nRecordsConverted }")

        def message
        if (nRecordsToConvert == nRecordsConverted) {
            message = "Copied ${ nCount.toString() } documents from ${ FromDatabase } to ${ ToDatabase } - ${ nRecordsConverted } out of ${ nRecordsToConvert } - FINISHED copying"
        } else {
            message = "Copied ${ nCount.toString() } documents from ${ FromDatabase } to ${ ToDatabase } - ${ nRecordsConverted } out of ${ nRecordsToConvert }"
        }


        return message


    }
}
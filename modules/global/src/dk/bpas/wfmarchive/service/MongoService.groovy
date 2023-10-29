package dk.bpas.wfmarchive.service

import dk.bpas.wfmarchive.entity.Foldertype
import dk.bpas.wfmarchive.entity.SortOrderEnum

public interface MongoService {
    String NAME = "wfmarchive_MongoService"

    def getFieldsFromKey(String tenant, String database, String name)

    Foldertype getFolderTypeFromKey(String tenant, String database, String keyName)

    def getMongoDataCount(String database, LinkedHashMap jsonFilter)

    def getMongoDataPage(String tenant, String database, LinkedHashMap jsonFilter, LinkedHashMap searchFilter, int page, int pageSize, SortOrderEnum sortOrderEnum)
    // def getMongoData(String database, LinkedHashMap filterMap)
    def getMongoDataOne(String database, String documentid)

    def addCommentToDocument(String database, String documentid, String comment, String username)

    def getMongoDatabase(String database)

    def getCurrentClientSession()

    def getTempFilePathFromArchive(String database, String id)

    def restructureFolders(String database, String topFolderName, String folderFieldName)

    def copyInternalField(String database, String internalFieldName, String folderFieldName)

    def copyDocumentsMultiple(String fromDatabaseList, String toDatabase, String nDocuments)

    def copyDocuments(String fromDatabase, String toDatabase, String nDocuments)

    def createIndex(String database, String deleteExisting)

    def createIndexForAllDatabases(String deleteExisting)
}
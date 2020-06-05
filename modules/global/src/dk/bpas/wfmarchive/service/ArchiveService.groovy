package dk.bpas.wfmarchive.service

import com.mongodb.client.MongoCollection
import com.mongodb.client.MongoDatabase
import dk.bpas.wfmarchive.entity.DocumentType
import dk.bpas.wfmarchive.entity.FolderPolling
import org.bson.Document
import org.bson.types.ObjectId

public interface ArchiveService {
    String NAME = "wfmarchive_ArchiveService"

    def AddDocument(MongoDatabase database, DocumentType documentType, InputStream fileInputStream, String fileName, String contentType)
    def AddDocument(MongoDatabase database, DocumentType documentType, InputStream fileInputStream, String fileName, String contentType, Document metaData)
    def UpdateFolder(DocumentType documentType, MongoCollection fsFilesCollection, ObjectId fileId)
    def DeleteDocument(def database, ObjectId objectId)
    def getMetadataFromXmlFile(FolderPolling folderPolling, File xml)
    Document getMetadataFromJson(String json, DocumentType documentType)
    Document getMetadataFromJson(String json)
    def RecalculateAllFolders()

}
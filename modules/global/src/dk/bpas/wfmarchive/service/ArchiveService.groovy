package dk.bpas.wfmarchive.service

import com.mongodb.client.MongoCollection
import com.mongodb.client.MongoDatabase
import dk.bpas.wfmarchive.entity.DocumentType
import dk.bpas.wfmarchive.entity.FolderPolling
import dk.bpas.wfmarchive.pojos.Field
import org.bson.Document
import org.bson.types.ObjectId

import java.time.LocalDate

public interface ArchiveService {
    String NAME = "wfmarchive_ArchiveService"

    def AddDocument(String tenant, String archive, DocumentType docType, File file, String fileName, String contentType, Document metadata)

    def AddDocument(String tenant, MongoDatabase database, DocumentType documentType, InputStream fileInputStream, String fileName, String contentType)

    def AddDocument(String tenant, MongoDatabase database, DocumentType documentType, InputStream fileInputStream, String fileName, String contentType, Document metaData, Boolean startOnProcess)

    def AddDocument(String tenant, MongoDatabase database, DocumentType documentType, InputStream fileInputStream, String fileName, String contentType, Document metadata)

    def AddDocument(String tenant, String archive, DocumentType documentType, InputStream fileInputStream, String fileName, def fileLength, String contentType, Document metaData, Boolean startOnProcess)

    def AddDocument(String tenant, MongoDatabase database, DocumentType documentType, InputStream fileInputStream, String fileName, def fileLength, String contentType, Document metaData, Boolean startOnProcess)

    def PollIntegrationTablesForDocuments(String tenant, String database, String nRows)

    def UpdateFolder(String tenant, String database, String fileId)

    def UpdateFolder(String tenant, String database, String documentType, MongoCollection fsFilesCollection, ObjectId fileId)

    def UpdateFolder(String tenant, String database, DocumentType documentType, MongoCollection fsFilesCollection, ObjectId fileId)

    def UpdateFieldsOnDocument(String tenant, String database, String documentId, ArrayList<Field> fields)

    def MarkDeleteDocument(String database, String documentid)

    def MarkDeleteDocument(MongoDatabase database, ObjectId objectId)

    def DeleteDocument(String database, String documentid)

    def DeleteDocument(MongoDatabase database, ObjectId objectId)

    def getMetadataFromXmlFile(String tenant, FolderPolling folderPolling, File xml)

    Document getMetadataFromJson(String json, DocumentType documentType)

    Document getMetadataFromJson(String json)

    def RecalculateAllFolders(String tenant, String database)

    def CalculateFolderOnSelectedDocuments(String tenant, String databaseName, String documentTypeName, String existsFieldName)

    def CalculateFolderOnExistingDocuments(String tenant, String databaseName, String existsFieldName, String notExistsStampFieldName)

    def CalculateFolderOnMissingMaps()

    def CalculateFolderOnMissingMaps(String tenant, String databaseName)

    def StartDocumentOnPostProcess(String tenant, String database, String archive, String barcode, String preprocess, String workflow)

    def StartDocumentOnPostProcess(String tenant, String database, String fileId, String preprocess, String workflow)

    def StartDocumentOnPostProcess(String tenant, String database, String documentType, MongoCollection fsFilesCollection, ObjectId fileId, String preprocess, String workflow)

    def StartDocumentOnPostProcess(String tenant, String database, DocumentType documentType, MongoCollection fsFilesCollection, ObjectId fileId, String preprocess, String workflow)

    def PollChangeWorkflowTable(String tenant, String database, String nRows)

    LocalDate calculatedCutOffDate(Long deleteAfterMonths)

}
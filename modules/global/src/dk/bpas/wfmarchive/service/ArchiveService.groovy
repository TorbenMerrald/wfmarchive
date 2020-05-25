package dk.bpas.wfmarchive.service

import com.mongodb.client.MongoDatabase
import dk.bpas.wfmarchive.entity.DocumentType
import org.bson.Document
import org.bson.types.ObjectId

public interface ArchiveService {
    String NAME = "wfmarchive_ArchiveService"

    def AddDocument(MongoDatabase database, DocumentType documentType, FileInputStream fileInputStream, String fileName, String contentType, Document metaData)
    def DeleteDocument(def database, ObjectId objectId)

}
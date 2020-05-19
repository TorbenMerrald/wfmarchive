package dk.bpas.wfmarchive.service

import com.haulmont.cuba.core.global.DataManager
import com.mongodb.client.MongoDatabase
import com.mongodb.client.gridfs.GridFSBucket
import com.mongodb.client.gridfs.GridFSBuckets
import com.mongodb.client.gridfs.model.GridFSUploadOptions
import dk.bpas.wfmarchive.core.utilities.FileUpload
import dk.bpas.wfmarchive.entity.FolderPolling
import groovy.io.FileType
import org.apache.commons.io.FileUtils
import org.apache.commons.io.FilenameUtils
import org.apache.tika.Tika
import org.bson.Document
import org.bson.types.ObjectId
import org.slf4j.Logger
import org.springframework.stereotype.Service


import javax.inject.Inject
import java.nio.file.Paths;

@Service(FolderPollingService.NAME)
public class FolderPollingServiceBean implements FolderPollingService {

    @Inject
    DataManager dataManager
    @Inject
    XmlService xmlService
    @Inject
    Logger log
    @Inject
    MongoService mongoService


    @Override
    def Exec() {

        // Polling over every defined
        def folderPollingList = dataManager.load(FolderPolling.class)
                .query('select e from wfmarchive_FolderPolling e where e.enabled = true')
                .view("folderPolling-view")
                .list()

        folderPollingList.each { FolderPolling folderPolling ->

            log.info("${folderPolling.name} - ${folderPolling.fromFolder}")

            MongoDatabase database = mongoService.getMongoDatabase(folderPolling.database.name)

            Tika tika = new Tika()

            // Using .done files to prevent file access problems
            new File(folderPolling.fromFolder).traverse(maxDepth: 0, type: FileType.FILES, nameFilter: ~/.*\.xml.done/) { File doneFile ->

                if (doneFile.exists()) {

                    try {

                        // Get the actual XML file which we want to process
                        File xmlFile = new File(doneFile.getCanonicalPath().replace('.xml.done', '.xml'))

                        Document metaData = xmlService.getMetadataFromXmlFile(folderPolling, xmlFile)


                        String attachmentFile = xmlService.getAttachmentFileFromXmlFile(xmlFile)

                        attachmentFile = xmlFile.getCanonicalPath().replace('.xml', '.pdf')

                        File pdfFile = new File(attachmentFile)

                        String contentType = tika.detect(pdfFile)

                        metaData.put("documentType", folderPolling.mapping.documenttype.name)

                        GridFSBucket bucket = GridFSBuckets.create(database)
                        InputStream fileStream = new FileInputStream(pdfFile)
                        GridFSUploadOptions options = new GridFSUploadOptions().metadata(metaData)

                        ObjectId fileId = bucket.uploadFromStream(pdfFile.getName(), fileStream, options)

                        fileStream.close()

                        FileUtils.copyFileToDirectory(xmlFile, Paths.get(xmlFile.getParent(), '.camel').toFile())
                        FileUtils.copyFileToDirectory(pdfFile, Paths.get(pdfFile.getParent(), '.camel').toFile())

                        FileUtils.deleteQuietly(doneFile)
                        FileUtils.deleteQuietly(xmlFile)
                        FileUtils.deleteQuietly(new File(pdfFile.getCanonicalPath().replace('.pdf', '.pdf.done')))
                        FileUtils.deleteQuietly(pdfFile)

                        log.info(fileId.toString())


                    } catch (RuntimeException e) {

                        FileUtils.copyFileToDirectory(doneFile, Paths.get(doneFile.getParent(), '.error').toFile())
                        FileUtils.deleteQuietly(doneFile)

                    }


                }

            }


        }

    }
}
package dk.bpas.wfmarchive.service

import com.haulmont.addon.sdbmt.entity.Tenant
import com.haulmont.cuba.core.app.EmailerAPI
import com.haulmont.cuba.core.app.Sequences
import com.haulmont.cuba.core.app.UniqueNumbersAPI
import com.haulmont.cuba.core.global.DataManager
import com.haulmont.cuba.core.global.EmailInfo
import com.haulmont.cuba.core.global.EmailInfoBuilder
import com.mongodb.client.MongoDatabase
import dk.bpas.wfmarchive.entity.Database
import dk.bpas.wfmarchive.entity.FolderPolling
import groovy.io.FileType
import org.apache.commons.io.FileUtils
import org.apache.commons.io.filefilter.AgeFileFilter
import org.apache.commons.lang.time.DateUtils
import org.apache.tika.Tika
import org.bson.Document
import org.bson.types.ObjectId
import org.slf4j.Logger
import org.springframework.stereotype.Service

import javax.inject.Inject
import java.nio.file.Paths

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
    @Inject
    Sequences sequences
    @Inject
    UniqueNumbersAPI uniqueNumbersAPI
    @Inject
    ArchiveService archiveService
    @Inject
    EmailerAPI emailerAPI
    @Inject
    DatabaseService databaseService

    @Override
    def ExecAllTenants() {
        // Polling over all tenants
        def tenantList = dataManager.load(Tenant.class)
                .query('select e from cubasdbmt$Tenant e')
                .list()

        tenantList.each {Tenant tenantEntity ->

            // Polling over all databases for this tenants
            def databaseList = dataManager.load(Database.class)
                    .query('select e from wfmarchive_Database e where e.tenantId = :tenant')
                    .parameter("tenant", tenantEntity.name)
                    .list()

            databaseList.each {Database database ->

                if (database.isRunFolderAgents) {
                    log.info("Folder polling for tenant: ${tenantEntity.name}, database: ${database.name}")
                    Exec(tenantEntity.name, database.name)
                    log.info("Finished folder polling for tenant: ${tenantEntity.name}, database: ${database.name}")
                }

            }

        }
    }

    @Override
    def Exec(String tenant, String database) {

        Database thisDatabase = databaseService.getDatabase(tenant, database)

        if (!thisDatabase) {
            throw new RuntimeException("Could not find the database for $tenant, $database")
        }

        // Polling over every defined and enabled folder
        def folderPollingList = dataManager.load(FolderPolling.class)
                .query('select e from wfmarchive_FolderPolling e where e.tenantId = :tenant and e.database = :database and e.enabled = true')
                .parameter("tenant", tenant)
                .parameter("database", thisDatabase)
                .view("folderPolling-view")
                .list()

        folderPollingList.each {FolderPolling folderPolling ->

            log.debug("${folderPolling.name} - ${folderPolling.fromFolder}")

            MongoDatabase mongoDatabase = mongoService.getMongoDatabase(folderPolling.database.name)

            Tika tika = new Tika()
            ObjectId fileId

            // Using .done files to prevent file access problems
            new File(folderPolling.fromFolder).traverse(maxDepth: 0, type: FileType.FILES, nameFilter: ~/.*\.xml.done/) {File doneFile ->

                try {

                    if (doneFile.exists()) {

                        try {

                            // Get the actual XML file which we want to process
                            log.debug(doneFile.toString())
                            File xmlFile = new File(doneFile.getCanonicalPath().replace(".xml.done", ".xml"))
                            log.debug(xmlFile.toString())
                            // Mapping the fields from the xml file to the documenttype fields
                            log.debug("Preparing to map from XML")
                            Document metaData = archiveService.getMetadataFromXmlFile(tenant, folderPolling, xmlFile) as Document
                            log.debug("After map of XML")

                            String attachmentFile = xmlService.getAttachmentFileFromXmlFile(xmlFile)
                            log.debug("Attachment file:" + attachmentFile)

                            File tmpFile = new File(attachmentFile)
                            File pdfFile

                            if (!tmpFile.exists()) {
                                pdfFile = new File(xmlFile.getParent() + "//" + attachmentFile)
                            } else {
                                pdfFile = new File(attachmentFile)
                            }

                            if (!pdfFile.exists()) {
                                throw new RuntimeException("The file ${attachmentFile} does not exist")
                            }

                            String contentType = tika.detect(pdfFile)

                            // Archive the document directly in MongoDb
                            FileInputStream stream = new FileInputStream(pdfFile)
                            log.debug("Before archiving of document")
                            archiveService.AddDocument(tenant, mongoDatabase, folderPolling.mapping.documenttype, stream, attachmentFile, contentType, metaData)
                            log.debug("After archiving of document")

                            log.debug("Cleaning up in files")

                            FileUtils.copyFileToDirectory(xmlFile, Paths.get(xmlFile.getParent(), '.camel').toFile())
                            FileUtils.copyFileToDirectory(pdfFile, Paths.get(pdfFile.getParent(), '.camel').toFile())

                            FileUtils.deleteQuietly(doneFile)
                            FileUtils.deleteQuietly(xmlFile)
                            log.debug(pdfFile.toString())
                            FileUtils.deleteQuietly(new File(pdfFile.getCanonicalPath().replace(".pdf", ".pdf.done")))
                            FileUtils.deleteQuietly(new File(pdfFile.getCanonicalPath().replace(".PDF", ".PDF.done")))
                            FileUtils.deleteQuietly(pdfFile)


                        } catch (RuntimeException e) {

                            if (fileId) {
                                archiveService.DeleteDocument(mongoDatabase, fileId)
                            }

                            EmailInfo emailInfo = EmailInfoBuilder.create()
                                    .setAddresses("support@bpas.dk")
                                    .setCaption("XML Folderpolling failed")
                                    .setBody("XML Folderpolling failed for folder ${doneFile.getParent()} - Please inspect the folder" + "\r\n" + e.getMessage())
                                    .build()

                            emailerAPI.sendEmailAsync(emailInfo)

                            FileUtils.copyFileToDirectory(doneFile, Paths.get(doneFile.getParent(), '.error').toFile())
                            FileUtils.deleteQuietly(doneFile)

                            throw new RuntimeException(e)

                        }

                    }


                } catch (RuntimeException re) {
                    log.warn(re.getMessage())
                }


            }


        }

        return "Finished polling"

    }

    @Override
    def DeleteOldProcessedFilesAllTenants(Integer olderThanDays) {
        // Polling over all tenants
        def tenantList = dataManager.load(Tenant.class)
                .query('select e from cubasdbmt$Tenant e')
                .list()

        tenantList.each {Tenant tenantEntity ->

            // Polling over all databases for this tenants
            def databaseList = dataManager.load(Database.class)
                    .query('select e from wfmarchive_Database e where e.tenantId = :tenant')
                    .parameter("tenant", tenantEntity.name)
                    .list()

            databaseList.each {Database database ->

                if (database.isRunFolderAgents) {
                    log.info("Cleaning up old files for tenant: ${tenantEntity.name}, database: ${database.name}")
                    DeleteOldProcessedFiles(tenantEntity.name, database.name, olderThanDays)
                    log.info("Finished cleaning up old files for tenant: ${tenantEntity.name}, database: ${database.name}")
                }

            }

        }
    }

    @Override
    def DeleteOldProcessedFiles(String tenant, String database, Integer olderThanDays) {

        Database thisDatabase = databaseService.getDatabase(tenant, database)

        if (!thisDatabase) {
            throw new RuntimeException("Could not find the database for $tenant, $database")
        }

        // Polling over every defined and enabled folder
        def folderPollingList = dataManager.load(FolderPolling.class)
                .query('select e from wfmarchive_FolderPolling e where e.enabled = true')
                .parameter("database", thisDatabase)
                .view("folderPolling-view")
                .list()

        folderPollingList.each {FolderPolling folderPolling ->

            log.debug("Deleting old files for ${folderPolling.name} - ${folderPolling.fromFolder}")

            Date oldestAllowedFileDate = DateUtils.addDays(new Date(), -1 * olderThanDays); //minus days from current date
            File targetDir = new File(path)
            Iterator<File> filesToDelete = FileUtils.iterateFiles(targetDir, new AgeFileFilter(oldestAllowedFileDate), null)

            while (filesToDelete.hasNext()) {
                FileUtils.deleteQuietly(filesToDelete.next());
            }


        }


        return "Finished deleting old files"

    }


}
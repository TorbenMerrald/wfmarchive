package dk.bpas.wfmarchive.service;

import com.haulmont.cuba.core.global.CommitContext
import com.haulmont.cuba.core.global.DataManager;
import com.haulmont.cuba.core.global.Metadata
import dk.bpas.wfmarchive.entity.ArchivingEvents;
import dk.bpas.wfmarchive.entity.Database
import dk.bpas.wfmarchive.entity.DateFormatEnum
import dk.bpas.wfmarchive.entity.DecimalFormatEnum
import dk.bpas.wfmarchive.entity.DocumentFields;
import dk.bpas.wfmarchive.entity.DocumentType
import dk.bpas.wfmarchive.entity.Rest
import dk.bpas.wfmarchive.entity.RestFields
import dk.bpas.wfmarchive.entity.RestMapping
import dk.bpas.wfmarchive.entity.RestMappingFields;
import org.springframework.stereotype.Service;

import javax.inject.Inject;
import java.util.UUID;

@Service(DocumentTypeService.NAME)
public class DocumentTypeServiceBean implements DocumentTypeService {


    @Inject
    private Metadata metadata;
    @Inject
    DataManager dataManager

    def CopyDocumentType(DocumentType documentType) {

        try {

            DocumentType documentTypeCopy = metadata.getTools().copy(documentType)

            documentTypeCopy.setId(UUID.randomUUID())
            documentTypeCopy.setName("Copy of " + documentType.name)
            documentTypeCopy.setEnabled(false)

            CommitContext cc = new CommitContext()
            cc.addInstanceToCommit(documentTypeCopy)

            // Copy all fields on the documentType
            def listDocumentfields = dataManager.load(DocumentFields.class)
                    .query('select e from wfmarchive_DocumentFields e where e.documenttype = :documenttype')
                    .parameter("documenttype", documentType)
                    .list()

            listDocumentfields.each {DocumentFields documentFields ->

                DocumentFields documentFieldsCopy = metadata.getTools().copy(documentFields)
                documentFieldsCopy.setId(UUID.randomUUID())
                documentFieldsCopy.setDocumenttype(documentTypeCopy)
                cc.addInstanceToCommit(documentFieldsCopy)

            }

            /*    // Copy all archivingevent on the documenttype
                def listArchivingEvents = dataManager.load(ArchivingEvents.class)
                        .query('select e from wfmarchive_ArchivingEvents e where e.documenttype = :documenttype')
                        .view("archivingEvents-view")
                        .parameter("documenttype", documentType)
                        .list()

                listArchivingEvents.each { ArchivingEvents archivingEvents ->

                    ArchivingEvents archivingEventsCopy = metadata.getTools().copy(archivingEvents)
                    archivingEventsCopy.setId(UUID.randomUUID())
                    archivingEventsCopy.setDocumenttype(documentTypeCopy)

                    String keyFieldName = archivingEvents.getKeyfield().name
                    List<DocumentFields> listkeyfield = GetNewDocumentField(documentTypeCopy, keyFieldName)

                    archivingEventsCopy.setKeyfield(listkeyfield.first())

                    String descFieldName = archivingEvents.getDescfield().name
                    List<DocumentFields> listdescfield = GetNewDocumentField(documentTypeCopy, descFieldName)

                    archivingEventsCopy.setDescfield(listdescfield.first())

                    String orgFieldName = archivingEvents.getOrgfield().name
                    List<DocumentFields> listorgfield = GetNewDocumentField(documentTypeCopy, orgFieldName)

                    archivingEventsCopy.setOrgfield(listorgfield.first()
                    )
                    cc.addInstanceToCommit(archivingEventsCopy)

                }*/



            dataManager.commit(cc)
            dataManager.reload(documentTypeCopy, "documentType-view")

            return true


        } catch (Exception e) {

            throw e

        }


    }


    def CreateRestMapping(DocumentType documentType) {

        try {

            def restList = dataManager.load(Rest.class)
                    .query('select e from wfmarchive_Rest e where e.database = :database and e.name = :name')
                    .parameter("database", documentType.database)
                    .parameter("name", documentType.name)
                    .list()

            if (restList) {

                throw new RuntimeException("Default rest mapping already exists")

            } else {

                Rest newRest = metadata.create(Rest.class)
                newRest.tenantId = documentType.tenantId
                newRest.database = documentType.database
                newRest.name = documentType.name
                newRest.description = "Default rest definition for: " + documentType.name
                newRest.decimalFormat = DecimalFormatEnum.PUNKTUM
                newRest.dateFormat = DateFormatEnum.YYYYMMDD

                CommitContext cc = new CommitContext()
                cc.addInstanceToCommit(newRest)

                RestMapping newRestMapping = metadata.create(RestMapping.class)
                newRestMapping.tenantId = documentType.tenantId
                newRestMapping.database = documentType.database
                newRestMapping.name = documentType.name
                newRestMapping.description = "Default rest mapping for: " + documentType.name
                newRestMapping.rest = newRest
                newRestMapping.documenttype = documentType

                cc.addInstanceToCommit(newRestMapping)


                // Copy all fields on the documentType
                def listDocumentfields = dataManager.load(DocumentFields.class)
                        .query('select e from wfmarchive_DocumentFields e where e.documenttype = :documenttype')
                        .parameter("documenttype", documentType)
                        .list()

                listDocumentfields.each {DocumentFields documentFields ->

                    RestFields restFields = metadata.create(RestFields.class)
                    restFields.tenantId = documentFields.tenantId
                    restFields.rest = newRest
                    restFields.field = documentFields.name

                    cc.addInstanceToCommit(restFields)

                    RestMappingFields restMappingFields = metadata.create(RestMappingFields.class)
                    restMappingFields.tenantId = documentFields.tenantId
                    restMappingFields.restMapping = newRestMapping
                    restMappingFields.restFields = restFields
                    restMappingFields.documentfield = documentFields

                    cc.addInstanceToCommit(restMappingFields)

                }

                dataManager.commit(cc)

                return true

            }


        } catch (Exception e) {

            throw e

        }


    }

    def List<DocumentFields> GetNewDocumentField(DocumentType documentTypeCopy, String keyFieldName) {
        def listkeyfield = dataManager.load(DocumentFields.class)
                .query('select e from wfmarchive_DocumentFields e where e.documenttype = :documenttype and e.name = :name')
                .view("documentFields-view")
                .parameter("documenttype", documentTypeCopy)
                .parameter("name", keyFieldName)
                .list()
        return listkeyfield
    }


}
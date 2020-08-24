package dk.bpas.wfmarchive.service;

import com.haulmont.cuba.core.global.CommitContext
import com.haulmont.cuba.core.global.DataManager;
import com.haulmont.cuba.core.global.Metadata
import dk.bpas.wfmarchive.entity.ArchivingEvents;
import dk.bpas.wfmarchive.entity.Database
import dk.bpas.wfmarchive.entity.DocumentFields;
import dk.bpas.wfmarchive.entity.DocumentType;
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

            listDocumentfields.each { DocumentFields documentFields ->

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
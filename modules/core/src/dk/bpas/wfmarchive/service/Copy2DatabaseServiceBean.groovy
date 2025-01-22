package dk.bpas.wfmarchive.service

import com.haulmont.addon.sdbmt.entity.Tenant
import com.haulmont.cuba.core.EntityManager
import com.haulmont.cuba.core.Persistence
import com.haulmont.cuba.core.Query
import com.haulmont.cuba.core.Transaction
import com.haulmont.cuba.core.entity.Entity
import com.haulmont.cuba.core.global.DataManager
import com.haulmont.cuba.core.global.Metadata
import dk.bpas.wfmarchive.entity.*
import groovy.util.logging.Slf4j
import org.apache.commons.lang.StringUtils
import org.springframework.stereotype.Service

import javax.inject.Inject
import java.time.LocalDate
import java.time.LocalDateTime

@Slf4j
@Service(Copy2DatabaseService.NAME)
class Copy2DatabaseServiceBean implements Copy2DatabaseService {

    @Inject
    Metadata metadata
    @Inject
    DataManager dataManager
    @Inject
    DatabaseService databaseService
    @Inject
    Persistence persistence

    EntityManager em

    /**
     * CopyDatabase (with the possibility of updating if target already exists).
     *
     * @param fromTenantId The source tenant
     * @param fromDatabaseName The source database name
     * @param toTenantId The target tenant
     * @param toDatabaseName The target database name
     * @return true if successful
     */
    @Override
    def CopyDatabase(String fromTenantId, String fromDatabaseName, String toTenantId, String toDatabaseName) {
        Transaction tx = persistence.createTransaction()
        try {
            em = persistence.getEntityManager()

            // 1) Find source Database
            Database fromDatabase = databaseService.getDatabase(fromTenantId, fromDatabaseName)
            if (!fromDatabase) {
                throw new RuntimeException("Source database '${fromDatabaseName}' does not exist for tenant '${fromTenantId}'")
            }

            // 2) Verify target Tenant
            Tenant toTenant = findTenant(toTenantId)
            if (!toTenant) {
                throw new RuntimeException("Target tenant '${toTenantId}' does not exist")
            }

            // 3) Create or Update the target Database
            Database toDatabase = findDatabase(toTenantId, toDatabaseName)
            if (toDatabase) {
                log.info("Database '${toDatabaseName}' already exists for tenant '${toTenantId}'. Updating in place.")
                // Update in-place
                updateSimpleFieldsIfChanged(fromDatabase, toDatabase, ["name", "description"])

                // Also consider whether you want to adjust 'name' or any references:
                // e.g., if you want to override the iSeries library fields to reflect the new tenant:
                toDatabase.iseriesTenantLibrary = replaceString(fromDatabase.iseriesTenantLibrary,
                        fromTenantId.toUpperCase(),
                        toTenantId.toUpperCase())
                toDatabase.iseriesLibrary = replaceString(fromDatabase.iseriesLibrary,
                        fromDatabase.name,
                        toDatabaseName)
                em.merge(toDatabase)
            } else {
                log.info("Database '${toDatabaseName}' not found for tenant '${toTenantId}'. Copying from source.")
                toDatabase = metadata.getTools().copy(fromDatabase)
                toDatabase.id = UUID.randomUUID()
                toDatabase.tenantId = toTenantId
                toDatabase.name = toDatabaseName
                toDatabase.iseriesTenantLibrary = replaceString(fromDatabase.iseriesTenantLibrary,
                        fromTenantId.toUpperCase(),
                        toTenantId.toUpperCase())
                toDatabase.iseriesLibrary = replaceString(fromDatabase.iseriesLibrary,
                        fromDatabase.name,
                        toDatabaseName)
                em.persist(toDatabase)
            }

            // 4) Copy or Update all the related configurations
            copyOrUpdateAllConfigurations(fromTenantId, fromDatabase, toTenantId, toDatabase)

            // 5) Commit the transaction
            tx.commit()

            // 6) (Optional) Create DB-level roles after commit
            databaseService.createDatabaseRoles(toTenantId, toDatabaseName)

            return true
        } catch (Exception e) {
            log.error("An error occurred; rolling back transaction.", e)
            throw e
        } finally {
            tx.end()
        }
    }

    // ------------------------------------------------------------------------
    //                 Copy/Update of Related Entities
    // ------------------------------------------------------------------------

    private void copyOrUpdateAllConfigurations(String fromTenantId, Database fromDatabase,
                                               String toTenantId, Database toDatabase) {
        // Example: FolderTypes
        copyOrUpdateFolderTypes(fromTenantId, fromDatabase, toTenantId, toDatabase)

        // Example: DocumentTypes
        copyOrUpdateDocumentTypes(fromTenantId, fromDatabase, toTenantId, toDatabase)

        // Example: Organizations
        copyOrUpdateOrganizations(fromTenantId, fromDatabase, toTenantId, toDatabase)

        // Example: XML definitions
        copyOrUpdateXml(fromTenantId, fromDatabase, toTenantId, toDatabase)

        // Example: Mappings
        copyOrUpdateMappings(fromTenantId, fromDatabase, toTenantId, toDatabase)

        // Example: Workflows
        copyOrUpdateWorkflows(fromTenantId, fromDatabase, toTenantId, toDatabase)

        // Example: FolderPolling
        copyOrUpdateFolderPolling(fromTenantId, fromDatabase, toTenantId, toDatabase)

        // Example: Rest definitions
        copyOrUpdateRestDefinitions(fromTenantId, fromDatabase, toTenantId, toDatabase)

        // Example: RestMapping
        copyOrUpdateRestMapping(fromTenantId, fromDatabase, toTenantId, toDatabase)
    }

    // ------------------------------------------------------------------------
    //  FolderType
    // ------------------------------------------------------------------------
    private void copyOrUpdateFolderTypes(String fromTenantId, Database fromDatabase,
                                         String toTenantId, Database toDatabase) {
        Query folderTypesQuery = em.createQuery('select e from wfmarchive_Foldertype e where e.tenantId = :tenant and e.database = :database',
                Foldertype.class)
        folderTypesQuery.setParameter("tenant", fromTenantId)
        folderTypesQuery.setParameter("database", fromDatabase)

        def listOfFoldertypes = folderTypesQuery.resultList
        listOfFoldertypes.each {fromFolderType ->
            // Check if target foldertype exists
            Foldertype toFolderType = findFolderType(toTenantId, toDatabase, fromFolderType.name)
            if (toFolderType) {
                // Update core fields
                updateSimpleFieldsIfChanged(fromFolderType, toFolderType, ["name"])
                em.merge(toFolderType)
                // Also update sub-entities like FolderTypeFields
                copyOrUpdateFolderTypeFields(fromFolderType, toFolderType, toTenantId)
            } else {
                log.info("Copying new Foldertype: ${fromFolderType.name}")
                Foldertype copyFoldertype = metadata.getTools().copy(fromFolderType)
                copyFoldertype.id = UUID.randomUUID()
                copyFoldertype.tenantId = toTenantId
                copyFoldertype.database = toDatabase
                em.persist(copyFoldertype)
                // Also copy sub-entities
                copyOrUpdateFolderTypeFields(fromFolderType, copyFoldertype, toTenantId)
            }
        }
    }

    private void copyOrUpdateFolderTypeFields(Foldertype fromFolderType,
                                              Foldertype toFolderType,
                                              String toTenantId) {
        Query foldertypeFieldsQuery = em.createQuery('select e from wfmarchive_FolderTypeFields e where e.tenantId = :tenant and e.foldertype = :foldertype',
                FolderTypeFields.class)
        foldertypeFieldsQuery.setParameter("tenant", fromFolderType.tenantId)
        foldertypeFieldsQuery.setParameter("foldertype", fromFolderType)

        def listOfFolderTypeFields = foldertypeFieldsQuery.resultList
        log.info(" -> Found ${listOfFolderTypeFields.size()} FolderTypeFields for '${fromFolderType.name}'")
        listOfFolderTypeFields.each {fromField ->
            // Try to find existing field
            FolderTypeFields toField = findFolderTypeField(toFolderType, fromField.fieldname)
            if (toField) {
                updateSimpleFieldsIfChanged(fromField, toField, ["name"])
                em.merge(toField)
            } else {
                FolderTypeFields copyField = metadata.getTools().copy(fromField)
                copyField.id = UUID.randomUUID()
                copyField.tenantId = toTenantId
                copyField.foldertype = toFolderType
                em.persist(copyField)
            }
        }
    }

    // ------------------------------------------------------------------------
    //  DocumentType
    // ------------------------------------------------------------------------
    private void copyOrUpdateDocumentTypes(String fromTenantId, Database fromDatabase,
                                           String toTenantId, Database toDatabase) {
        Query query = em.createQuery('select e from wfmarchive_DocumentType e where e.tenantId = :tenant and e.database = :database',
                DocumentType.class)
        query.setParameter("tenant", fromTenantId)
        query.setParameter("database", fromDatabase)

        def listOfDocs = query.resultList
        listOfDocs.each {fromDocType ->
            DocumentType toDocType = findDocumentType(toTenantId, toDatabase, fromDocType.name)
            if (toDocType) {
                updateSimpleFieldsIfChanged(fromDocType, toDocType, ["name"])
                em.merge(toDocType)
                em.flush()
                // Sub-entities: DocumentFields, ArchivingEvents, etc.
                copyOrUpdateDocumentFields(fromDocType, toDocType, toTenantId)
                copyOrUpdateArchivingEvents(fromDocType, toDocType, toTenantId)
            } else {
                log.info("Copying new DocumentType: ${fromDocType.name}")
                DocumentType copyDocType = metadata.getTools().copy(fromDocType)
                copyDocType.id = UUID.randomUUID()
                copyDocType.tenantId = toTenantId
                copyDocType.database = toDatabase
                em.persist(copyDocType)
                // Sub-entities
                copyOrUpdateDocumentFields(fromDocType, copyDocType, toTenantId)
                copyOrUpdateArchivingEvents(fromDocType, copyDocType, toTenantId)
            }
        }
        em.flush()
    }

    private void copyOrUpdateDocumentFields(DocumentType fromDocType,
                                            DocumentType toDocType,
                                            String toTenantId) {
        Query fieldsQuery = em.createQuery('select e from wfmarchive_DocumentFields e where e.tenantId = :tenant and e.documenttype = :doctype',
                DocumentFields.class)
        fieldsQuery.setParameter("tenant", fromDocType.tenantId)
        fieldsQuery.setParameter("doctype", fromDocType)
        def fromFields = fieldsQuery.resultList
        fromFields.each {fromField ->
            DocumentFields toField = findDocumentField(toDocType, fromField.name)
            if (toField) {
                updateSimpleFieldsIfChanged(fromField, toField, ["name"])
                em.merge(toField)
            } else {
                DocumentFields copyField = metadata.getTools().copy(fromField)
                copyField.id = UUID.randomUUID()
                copyField.tenantId = toTenantId
                copyField.documenttype = toDocType
                em.persist(copyField)
            }
        }
        em.flush()
    }

    private void copyOrUpdateArchivingEvents(DocumentType fromDocType,
                                             DocumentType toDocType,
                                             String toTenantId) {
        Query archivingEventsQuery = em.createQuery('select e from wfmarchive_ArchivingEvents e where e.tenantId = :tenant and e.documenttype = :doctype',
                ArchivingEvents.class)
        archivingEventsQuery.setParameter("tenant", fromDocType.tenantId)
        archivingEventsQuery.setParameter("doctype", fromDocType)
        def fromEvents = archivingEventsQuery.resultList

        fromEvents.each {fromEvent ->
            ArchivingEvents toEvent = findArchivingEvent(toDocType, fromEvent.foldertype?.name)  // if you store name or some unique key
            if (toEvent) {
                updateSimpleFieldsIfChanged(fromEvent, toEvent, ["name"])
                // fix references, e.g. keyfield, orgfield, etc.:
                toEvent.keyfield = findDocumentField(toDocType, fromEvent.keyfield?.name)
                toEvent.orgfield = findDocumentField(toDocType, fromEvent.orgfield?.name)
                toEvent.descfield = findDocumentField(toDocType, fromEvent.descfield?.name)
                toEvent.foldertype = findFolderType(toDocType.tenantId, toDocType.database, fromEvent.foldertype?.name)
                em.merge(toEvent)
            } else {
                ArchivingEvents copyEvent = metadata.getTools().copy(fromEvent)
                copyEvent.id = UUID.randomUUID()
                copyEvent.tenantId = toTenantId
                copyEvent.documenttype = toDocType
                // fix references
                copyEvent.keyfield = findDocumentField(toDocType, fromEvent.keyfield?.name)
                copyEvent.orgfield = findDocumentField(toDocType, fromEvent.orgfield?.name)
                copyEvent.descfield = findDocumentField(toDocType, fromEvent.descfield?.name)
                copyEvent.foldertype = findFolderType(toDocType.tenantId, toDocType.database, fromEvent.foldertype?.name)
                em.persist(copyEvent)
            }
        }
        em.flush()
    }

    // ------------------------------------------------------------------------
    //  Organization
    // ------------------------------------------------------------------------
    private void copyOrUpdateOrganizations(String fromTenantId, Database fromDatabase,
                                           String toTenantId, Database toDatabase) {
        Query q = em.createQuery('select e from wfmarchive_Organization e where e.tenantId = :tenant and e.database = :database',
                Organization.class)
        q.setParameter("tenant", fromTenantId)
        q.setParameter("database", fromDatabase)
        def listOfOrg = q.resultList

        listOfOrg.each {fromOrg ->
            Organization toOrg = findOrganization(toTenantId, toDatabase, fromOrg.name)
            if (toOrg) {
                updateSimpleFieldsIfChanged(fromOrg, toOrg, ["name"])
                em.merge(toOrg)
            } else {
                Organization copyOrg = metadata.getTools().copy(fromOrg)
                copyOrg.id = UUID.randomUUID()
                copyOrg.tenantId = toTenantId
                copyOrg.database = toDatabase
                em.persist(copyOrg)
            }
        }
        em.flush()
    }

    // ------------------------------------------------------------------------
    //  XML + XmlTags
    // ------------------------------------------------------------------------
    private void copyOrUpdateXml(String fromTenantId, Database fromDatabase,
                                 String toTenantId, Database toDatabase) {
        Query xmlQuery = em.createQuery('select e from wfmarchive_Xml e where e.tenantId = :tenant and e.database = :database',
                Xml.class)
        xmlQuery.setParameter("tenant", fromTenantId)
        xmlQuery.setParameter("database", fromDatabase)
        def listOfXml = xmlQuery.resultList

        listOfXml.each {fromXml ->
            Xml toXml = findXml(toTenantId, toDatabase, fromXml.name)
            if (toXml) {
                updateSimpleFieldsIfChanged(fromXml, toXml, ["name"])
                em.merge(toXml)
                // update tags
                copyOrUpdateXmlTags(fromXml, toXml, toTenantId)
            } else {
                Xml copyXml = metadata.getTools().copy(fromXml)
                copyXml.id = UUID.randomUUID()
                copyXml.tenantId = toTenantId
                copyXml.database = toDatabase
                em.persist(copyXml)
                // copy tags
                copyOrUpdateXmlTags(fromXml, copyXml, toTenantId)
            }
        }
        em.flush()
    }

    private void copyOrUpdateXmlTags(Xml fromXml, Xml toXml, String toTenantId) {
        Query xmlTagsQuery = em.createQuery('select e from wfmarchive_XmlTags e where e.tenantId = :tenant and e.xml = :xml',
                XmlTags.class)
        xmlTagsQuery.setParameter("tenant", fromXml.tenantId)
        xmlTagsQuery.setParameter("xml", fromXml)
        def tags = xmlTagsQuery.resultList

        tags.each {fromTag ->
            XmlTags toTag = findXmlTag(toXml, fromTag.tag)
            if (toTag) {
                updateSimpleFieldsIfChanged(fromTag, toTag, ["name"])
                em.merge(toTag)
            } else {
                XmlTags copyTag = metadata.getTools().copy(fromTag)
                copyTag.id = UUID.randomUUID()
                copyTag.tenantId = toTenantId
                copyTag.xml = toXml
                em.persist(copyTag)
            }
        }
        em.flush()
    }

    // ------------------------------------------------------------------------
    //  Mapping + MappingFields
    // ------------------------------------------------------------------------
    private void copyOrUpdateMappings(String fromTenantId, Database fromDatabase,
                                      String toTenantId, Database toDatabase) {
        Query mappingQuery = em.createQuery('select e from wfmarchive_Mapping e where e.tenantId = :tenant and e.database = :database',
                Mapping.class)
        mappingQuery.setParameter("tenant", fromTenantId)
        mappingQuery.setParameter("database", fromDatabase)
        def listOfMapping = mappingQuery.resultList

        listOfMapping.each {fromMapping ->
            Mapping toMapping = findMapping(toTenantId, toDatabase, fromMapping.name)
            if (toMapping) {
                // update
                updateSimpleFieldsIfChanged(fromMapping, toMapping, ["name"])
                // fix references
                toMapping.documenttype = findDocumentType(toTenantId, toDatabase, fromMapping.documenttype?.name)
                toMapping.xml = findXml(toTenantId, toDatabase, fromMapping.xml?.name)
                em.merge(toMapping)
                // update fields
                copyOrUpdateMappingFields(fromMapping, toMapping, toTenantId)
            } else {
                // copy
                Mapping copyMapping = metadata.getTools().copy(fromMapping)
                copyMapping.id = UUID.randomUUID()
                copyMapping.tenantId = toTenantId
                copyMapping.database = toDatabase
                copyMapping.documenttype = findDocumentType(toTenantId, toDatabase, fromMapping.documenttype?.name)
                copyMapping.xml = findXml(toTenantId, toDatabase, fromMapping.xml?.name)
                em.persist(copyMapping)
                // copy fields
                copyOrUpdateMappingFields(fromMapping, copyMapping, toTenantId)
            }
        }
        em.flush()
    }

    private void copyOrUpdateMappingFields(Mapping fromMapping, Mapping toMapping, String toTenantId) {
        Query mappingFieldsQuery = em.createQuery('select e from wfmarchive_MappingFields e where e.tenantId = :tenant and e.mapping = :mapping',
                MappingFields.class)
        mappingFieldsQuery.setParameter("tenant", fromMapping.tenantId)
        mappingFieldsQuery.setParameter("mapping", fromMapping)
        def fromFields = mappingFieldsQuery.resultList

        fromFields.each {fromField ->
            MappingFields toField = findMappingField(toMapping, fromField.documentfield?.name)  // or some unique field
            if (toField) {
                updateSimpleFieldsIfChanged(fromField, toField, ["name"])
                // fix references
                toField.documentfield = findDocumentField(toMapping.documenttype, fromField.documentfield?.name)
                toField.xmltag = findXmlTag(toMapping.xml, fromField.xmltag?.tag)
                em.merge(toField)
            } else {
                MappingFields copyField = metadata.getTools().copy(fromField)
                copyField.id = UUID.randomUUID()
                copyField.tenantId = toTenantId
                copyField.mapping = toMapping
                copyField.documentfield = findDocumentField(toMapping.documenttype, fromField.documentfield?.name)
                copyField.xmltag = findXmlTag(toMapping.xml, fromField.xmltag?.tag)
                em.persist(copyField)
            }
        }
        em.flush()
    }

    // ------------------------------------------------------------------------
    //  Workflows
    // ------------------------------------------------------------------------
    private void copyOrUpdateWorkflows(String fromTenantId, Database fromDatabase,
                                       String toTenantId, Database toDatabase) {
        Query q = em.createQuery('select e from wfmarchive_Workflows e where e.tenantId = :tenant and e.database = :database',
                Workflows.class)
        q.setParameter("tenant", fromTenantId)
        q.setParameter("database", fromDatabase)
        def listOfWorkflows = q.resultList

        listOfWorkflows.each {fromWorkflow ->
            Workflows toWorkflow = findWorkflow(toTenantId, toDatabase, fromWorkflow.name)
            if (toWorkflow) {
                updateSimpleFieldsIfChanged(fromWorkflow, toWorkflow, ["name"])
                em.merge(toWorkflow)
            } else {
                Workflows copyWorkflow = metadata.getTools().copy(fromWorkflow)
                copyWorkflow.id = UUID.randomUUID()
                copyWorkflow.tenantId = toTenantId
                copyWorkflow.database = toDatabase
                em.persist(copyWorkflow)
            }
        }
        em.flush()
    }

    // ------------------------------------------------------------------------
    //  FolderPolling
    // ------------------------------------------------------------------------
    private void copyOrUpdateFolderPolling(String fromTenantId, Database fromDatabase,
                                           String toTenantId, Database toDatabase) {
        Query q = em.createQuery('select e from wfmarchive_FolderPolling e where e.tenantId = :tenant and e.database = :database',
                FolderPolling.class)
        q.setParameter("tenant", fromTenantId)
        q.setParameter("database", fromDatabase)
        def listOfFolderPollings = q.resultList

        listOfFolderPollings.each {fromPolling ->
            FolderPolling toPolling = findFolderPolling(toTenantId, toDatabase, fromPolling.name)
            if (toPolling) {
                updateSimpleFieldsIfChanged(fromPolling, toPolling, ["name"])
                // toPolling.mapping = findMapping(toTenantId, toDatabase, fromPolling.mapping?.name)
                // also rename paths if needed
                toPolling.name = replaceString(toPolling.name, fromDatabase.name, toDatabase.name)
                toPolling.fromFolder = replaceString(toPolling.fromFolder, fromDatabase.name, toDatabase.name)
                em.merge(toPolling)
            } else {
                FolderPolling copyPolling = metadata.getTools().copy(fromPolling)
                copyPolling.id = UUID.randomUUID()
                copyPolling.tenantId = toTenantId
                copyPolling.database = toDatabase
                copyPolling.mapping = findMapping(toTenantId, toDatabase, fromPolling.mapping?.name)
                // rename
                copyPolling.name = replaceString(copyPolling.name, fromDatabase.name, toDatabase.name)
                copyPolling.fromFolder = replaceString(copyPolling.fromFolder, fromDatabase.name, toDatabase.name)
                em.persist(copyPolling)
            }
        }
        em.flush()
    }

    // ------------------------------------------------------------------------
    //  Rest + RestFields
    // ------------------------------------------------------------------------
    private void copyOrUpdateRestDefinitions(String fromTenantId, Database fromDatabase,
                                             String toTenantId, Database toDatabase) {
        Query q = em.createQuery('select e from wfmarchive_Rest e where e.tenantId = :tenant and e.database = :database',
                Rest.class)
        q.setParameter("tenant", fromTenantId)
        q.setParameter("database", fromDatabase)
        def listOfRest = q.resultList

        listOfRest.each {fromRest ->
            Rest toRest = findRest(toTenantId, toDatabase, fromRest.name)
            if (toRest) {
                updateSimpleFieldsIfChanged(fromRest, toRest, ["name"])
                em.merge(toRest)
                copyOrUpdateRestFields(fromRest, toRest, toTenantId)
            } else {
                Rest copyRest = metadata.getTools().copy(fromRest)
                copyRest.id = UUID.randomUUID()
                copyRest.tenantId = toTenantId
                copyRest.database = toDatabase
                em.persist(copyRest)
                copyOrUpdateRestFields(fromRest, copyRest, toTenantId)
            }
        }
        em.flush()
    }

    private void copyOrUpdateRestFields(Rest fromRest, Rest toRest, String toTenantId) {
        Query q = em.createQuery('select e from wfmarchive_RestFields e where e.tenantId = :tenant and e.rest = :rest',
                RestFields.class)
        q.setParameter("tenant", fromRest.tenantId)
        q.setParameter("rest", fromRest)
        def fromFields = q.resultList

        fromFields.each {fromField ->
            RestFields toField = findRestField(toRest, fromField.field)
            if (toField) {
                updateSimpleFieldsIfChanged(fromField, toField, ["name"])
                em.merge(toField)
            } else {
                RestFields copyField = metadata.getTools().copy(fromField)
                copyField.id = UUID.randomUUID()
                copyField.tenantId = toTenantId
                copyField.rest = toRest
                em.persist(copyField)
            }
        }
        em.flush()
    }

    private void copyOrUpdateRestMapping(String fromTenantId, Database fromDatabase,
                                         String toTenantId, Database toDatabase) {
        Query q = em.createQuery('select e from wfmarchive_RestMapping e where e.tenantId = :tenant and e.database = :database',
                RestMapping.class)
        q.setParameter("tenant", fromTenantId)
        q.setParameter("database", fromDatabase)
        def fromMappings = q.resultList

        fromMappings.each {fromMap ->
            RestMapping toMap = findRestMapping(toTenantId, toDatabase, fromMap.name)
            if (toMap) {
                updateSimpleFieldsIfChanged(fromMap, toMap, ["name"])
                toMap.documenttype = findDocumentType(toTenantId, toDatabase, fromMap.documenttype?.name)
                toMap.rest = findRest(toTenantId, toDatabase, fromMap.rest?.name)
                em.merge(toMap)
                copyOrUpdateRestMappingFields(fromMap, toMap, toTenantId)
            } else {
                RestMapping copyMap = metadata.getTools().copy(fromMap)
                copyMap.id = UUID.randomUUID()
                copyMap.tenantId = toTenantId
                copyMap.database = toDatabase
                copyMap.documenttype = findDocumentType(toTenantId, toDatabase, fromMap.documenttype?.name)
                copyMap.rest = findRest(toTenantId, toDatabase, fromMap.rest?.name)
                em.persist(copyMap)
                copyOrUpdateRestMappingFields(fromMap, copyMap, toTenantId)
            }
        }
        em.flush()
    }

    private void copyOrUpdateRestMappingFields(RestMapping fromMap, RestMapping toMap, String toTenantId) {
        Query q = em.createQuery('select e from wfmarchive_RestMappingFields e where e.tenantId = :tenant and e.restMapping = :restmapping',
                RestMappingFields.class)
        q.setParameter("tenant", fromMap.tenantId)
        q.setParameter("restmapping", fromMap)
        def fromFields = q.resultList

        fromFields.each {fromField ->
            RestMappingFields toField = findRestMappingField(toMap, fromField.documentfield?.name)
            if (toField) {
                updateSimpleFieldsIfChanged(fromField, toField, ["name"])
                // fix references
                toField.documentfield = findDocumentField(toMap.documenttype, fromField.documentfield?.name)
                toField.restFields = findRestField(toMap.rest, fromField.restFields?.field)
                em.merge(toField)
            } else {
                RestMappingFields copyField = metadata.getTools().copy(fromField)
                copyField.id = UUID.randomUUID()
                copyField.tenantId = toTenantId
                copyField.restMapping = toMap
                copyField.documentfield = findDocumentField(toMap.documenttype, fromField.documentfield?.name)
                copyField.restFields = findRestField(toMap.rest, fromField.restFields?.field)
                em.persist(copyField)
            }
        }
        em.flush()
    }

    /**
     * Update only the "simple" fields (primitives, wrappers, String, Date, etc.)
     * from source -> target. Skip relationships or complex fields.*/
    private void updateSimpleFieldsIfChanged(Entity source, Entity target, def exceptFields) {
        boolean isUpdated = false

        // Enumerate all properties of 'source' via metaClass
        source.metaPropertyValues.each {prop ->

            String propName = prop.name

            // Skip metaClass, class references, etc.
            if (["createTs", "createdBy", "updateTs", "updatedBy", "id", "version", "tenantId"].contains(propName) || exceptFields.contains(propName)) {
                return
            }

            // Check if 'target' has that property
            if (!target.hasProperty(propName)) {
                return
            }

            // Inspect the property type
            def propType = prop.type

            // Decide if it's a "simple" type
            if (isSimpleType(propType)) {
                def fromValue = source."$propName"
                def toValue = target."$propName"

                if (fromValue != toValue) {
                    log.info(" -> Updating simple field '${propName}' from '${toValue}' to '${fromValue}'")
                    target."$propName" = fromValue
                    isUpdated = true
                }
            } else {
                // It's not a simple type, so we skip it here
                // We let a separate method handle relationships or complex fields
            }
        }

        if (isUpdated) {
            // Merging ensures the changes are recognized in the persistence context
            em.merge(target)
        }
    }

/**
 * Helper to decide if a type is "simple" (primitive, wrapper, String, Date, etc.)*/
    private static final Set<Class> SIMPLE_TYPES = [Integer,
                                                    int,
                                                    String,
                                                    Boolean,
                                                    boolean,
                                                    Date,
                                                    java.sql.Date,
                                                    LocalDate,
                                                    LocalDateTime,
                                                    BigDecimal,
                                                    float, Float,
                                                    double, Double,
                                                    long, Long,
                                                    short, Short,
                                                    byte, Byte,
                                                    char, Character] as Set

    private static boolean isSimpleType(Class type) {
        return SIMPLE_TYPES.contains(type)
    }


    // ------------------------------------------------------------------------
    //                 FIND / LOOKUP HELPERS
    // ------------------------------------------------------------------------
    private Tenant findTenant(String tenantId) {
        Query q = em.createQuery('select e from cubasdbmt$Tenant e where e.tenantId = :tenant',
                Tenant.class)
        q.setParameter("tenant", tenantId)
        return q.getFirstResult()
    }

    private Database findDatabase(String tenantId, String dbName) {
        Query q = em.createQuery('select e from wfmarchive_Database e where e.tenantId = :tenant and e.name = :name',
                Database.class)
        q.setParameter("tenant", tenantId)
        q.setParameter("name", dbName)
        return q.getFirstResult()
    }

    private Foldertype findFolderType(String tenantId, Database db, String folderName) {
        if (!folderName) return null
        Query q = em.createQuery('select e from wfmarchive_Foldertype e where e.tenantId = :tenant and e.database = :database and e.name = :name',
                Foldertype.class)
        q.setParameter("tenant", tenantId)
        q.setParameter("database", db)
        q.setParameter("name", folderName)
        return q.getFirstResult()
    }

    private FolderTypeFields findFolderTypeField(Foldertype folderType, String fieldName) {
        if (!fieldName) return null
        Query q = em.createQuery('select e from wfmarchive_FolderTypeFields e where e.foldertype = :foldertype and e.fieldname = :name',
                FolderTypeFields.class)
        q.setParameter("foldertype", folderType)
        q.setParameter("name", fieldName)
        return q.getFirstResult()
    }

    private DocumentType findDocumentType(String tenantId, Database db, String docName) {
        if (!docName) return null
        Query q = em.createQuery('select e from wfmarchive_DocumentType e where e.tenantId = :tenant and e.database = :database and e.name = :name',
                DocumentType.class)
        q.setParameter("tenant", tenantId)
        q.setParameter("database", db)
        q.setParameter("name", docName)
        return q.getFirstResult()
    }

    private DocumentFields findDocumentField(DocumentType docType, String fieldName) {
        if (!fieldName) return null
        Query q = em.createQuery('select e from wfmarchive_DocumentFields e where e.documenttype = :doctype and e.name = :name',
                DocumentFields.class)
        q.setParameter("doctype", docType)
        q.setParameter("name", fieldName)
        def list = q.resultList
        return list ? list[0] : null
    }

    private ArchivingEvents findArchivingEvent(DocumentType docType, String eventName) {
        if (!eventName) return null
        Query q = em.createQuery('select e from wfmarchive_ArchivingEvents e where e.documenttype = :doctype and e.foldertype.name = :name',
                ArchivingEvents.class)
        q.setParameter("doctype", docType)
        q.setParameter("name", eventName)
        return q.getFirstResult()
    }

    private Organization findOrganization(String tenantId, Database db, String orgName) {
        if (!orgName) return null
        Query q = em.createQuery('select e from wfmarchive_Organization e where e.tenantId = :tenant and e.database = :database and e.name = :name',
                Organization.class)
        q.setParameter("tenant", tenantId)
        q.setParameter("database", db)
        q.setParameter("name", orgName)
        return q.getFirstResult()
    }

    private Xml findXml(String tenantId, Database db, String xmlName) {
        if (!xmlName) return null
        Query q = em.createQuery('select e from wfmarchive_Xml e where e.tenantId = :tenant and e.database = :database and e.name = :name',
                Xml.class)
        q.setParameter("tenant", tenantId)
        q.setParameter("database", db)
        q.setParameter("name", xmlName)
        return q.getFirstResult()
    }

    private XmlTags findXmlTag(Xml toXml, String tagName) {
        if (!tagName) return null
        Query q = em.createQuery('select e from wfmarchive_XmlTags e where e.xml = :xml and e.tag = :tag',
                XmlTags.class)
        q.setParameter("xml", toXml)
        q.setParameter("tag", tagName)
        return q.getFirstResult()
    }

    private Mapping findMapping(String tenantId, Database db, String mapName) {
        if (!mapName) return null
        Query q = em.createQuery('select e from wfmarchive_Mapping e where e.tenantId = :tenant and e.database = :database and e.name = :name',
                Mapping.class)
        q.setParameter("tenant", tenantId)
        q.setParameter("database", db)
        q.setParameter("name", mapName)
        return q.getFirstResult()
    }

    private MappingFields findMappingField(Mapping toMapping, String fieldName) {
        if (!fieldName) return null
        Query q = em.createQuery('select e from wfmarchive_MappingFields e where e.mapping = :mapping and e.documentfield.name = :name',
                MappingFields.class)
        q.setParameter("mapping", toMapping)
        q.setParameter("name", fieldName)
        return q.getFirstResult()
    }

    private Workflows findWorkflow(String tenantId, Database db, String workflowName) {
        if (!workflowName) return null
        Query q = em.createQuery('select e from wfmarchive_Workflows e where e.tenantId = :tenant and e.database = :database and e.name = :name',
                Workflows.class)
        q.setParameter("tenant", tenantId)
        q.setParameter("database", db)
        q.setParameter("name", workflowName)
        return q.getFirstResult()
    }

    private FolderPolling findFolderPolling(String tenantId, Database db, String pollingName) {
        if (!pollingName) return null
        Query q = em.createQuery('select e from wfmarchive_FolderPolling e where e.tenantId = :tenant and e.database = :database and e.name = :name',
                FolderPolling.class)
        q.setParameter("tenant", tenantId)
        q.setParameter("database", db)
        q.setParameter("name", pollingName)
        return q.getFirstResult()
    }

    private Rest findRest(String tenantId, Database db, String restName) {
        if (!restName) return null
        Query q = em.createQuery('select e from wfmarchive_Rest e where e.tenantId = :tenant and e.database = :database and e.name = :name',
                Rest.class)
        q.setParameter("tenant", tenantId)
        q.setParameter("database", db)
        q.setParameter("name", restName)
        return q.getFirstResult()
    }

    private RestFields findRestField(Rest toRest, String fieldName) {
        if (!fieldName) return null
        Query q = em.createQuery('select e from wfmarchive_RestFields e where e.rest = :rest and e.field = :field',
                RestFields.class)
        q.setParameter("rest", toRest)
        q.setParameter("field", fieldName)
        return q.getFirstResult()
    }

    private RestMapping findRestMapping(String tenantId, Database db, String mapName) {
        if (!mapName) return null
        Query q = em.createQuery('select e from wfmarchive_RestMapping e where e.tenantId = :tenant and e.database = :database and e.name = :name',
                RestMapping.class)
        q.setParameter("tenant", tenantId)
        q.setParameter("database", db)
        q.setParameter("name", mapName)
        return q.getFirstResult()
    }

    private RestMappingFields findRestMappingField(RestMapping toMap, String fieldKey) {
        if (!fieldKey) return null
        Query q = em.createQuery('select e from wfmarchive_RestMappingFields e where e.restMapping = :restMap and e.documentfield.name = :fieldKey',
                RestMappingFields.class)
        q.setParameter("restMap", toMap)
        q.setParameter("fieldKey", fieldKey)
        return q.getFirstResult()
    }

    // ------------------------------------------------------------------------
    //                 Generic Updater via Reflection
    // ------------------------------------------------------------------------
    /**
     * For each property in 'source', if 'target' has that property
     * and the values differ, update it.*/
    private void updateEntityFieldsIfChanged(def source, def target) {
        boolean isUpdated = false

        // Check if the source entity is managed
        if (persistence.getEntityManager().contains(source)) {
            source?.metaClass?.properties?.each {prop ->
                def propName = prop.name

                // Ignore "id" field (or any other fields you'd like to exclude from updates)
                if ("id".equals(propName) || ["class", "metaClass"].contains(propName)) {
                    return // Skip this property
                }

                try {
                    // Access source property's value (throws an exception if lazily loaded and uninitialized)
                    def fromValue = source."$propName"

                    if (target.hasProperty(propName)) {
                        def toValue = target."$propName"
                        if (fromValue != toValue) {
                            log.debug(" -> Updating field '${propName}' from '${toValue}' to '${fromValue}'")
                            target."$propName" = fromValue
                            isUpdated = true
                        }
                    }
                } catch (Exception e) {
                    log.warn("Property '${propName}' could not be initialized or accessed. Skipping. Exception: ${e.message}")
                }
            }
        } else {
            log.warn("Source entity is detached. Skipping comparison and update for detached entity.")
        }

        if (isUpdated) {
            em.merge(target)
        }
    }   // ------------------------------------------------------------------------
    //                 Helper: Replace String Logic
    // ------------------------------------------------------------------------
    private String replaceString(String theString, String replString, String replWith) {
        if (!theString) {
            return null
        }
        String encodedString = URLEncoder.encode(theString, "UTF-8")
        encodedString = StringUtils.replace(encodedString,
                replString?.trim(),
                replWith?.trim())
        return URLDecoder.decode(encodedString, "UTF-8")
    }

}
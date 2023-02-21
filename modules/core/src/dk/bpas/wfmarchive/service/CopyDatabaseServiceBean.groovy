package dk.bpas.wfmarchive.service

import com.haulmont.addon.sdbmt.entity.Tenant
import com.haulmont.cuba.core.EntityManager
import com.haulmont.cuba.core.Persistence
import com.haulmont.cuba.core.Query
import com.haulmont.cuba.core.Transaction
import com.haulmont.cuba.core.global.DataManager
import com.haulmont.cuba.core.global.Metadata
import dk.bpas.wfmarchive.entity.*
import groovy.util.logging.Slf4j
import org.apache.commons.lang.StringUtils
import org.springframework.stereotype.Service

import javax.inject.Inject

@Slf4j
@Service(CopyDatabaseService.NAME)
public class CopyDatabaseServiceBean implements CopyDatabaseService {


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
     * CopyDatabase
     *
     * Copy all configuration related to a database - between tenants and databases
     *
     * @param fromTenantId - Has to exist
     * @param fromDatabaseName - Has to exist
     * @param toTenantId - Has to exist
     * @param toDatabaseName - Will be created during copy
     * @return
     */
    @Override
    def CopyDatabase(String fromTenantId, String fromDatabaseName, String toTenantId, String toDatabaseName) {


        try {


            Transaction tx = persistence.createTransaction()

            try {

                // Forbindelse til CUBA
                em = persistence.getEntityManager()

                Database fromDatabase = databaseService.getDatabase(fromTenantId, fromDatabaseName)
                if (!fromDatabase) throw new RuntimeException("The tenant: ${fromTenantId}, with database ${fromDatabaseName} combination does not exist")

                Query tenantQuery = em.createQuery('select e from cubasdbmt$Tenant e where e.tenantId = :tenant', Tenant.class)
                tenantQuery.setParameter("tenant", toTenantId)
                Tenant toTenant = tenantQuery.getFirstResult()

                if (!toTenant) throw new RuntimeException("The tenant: ${toTenant}, does not exist")

                // Copy database
                Database toDatabase = metadata.getTools().copy(fromDatabase)

                toDatabase.setId(UUID.randomUUID())
                toDatabase.setTenantId(toTenantId)
                toDatabase.name = toDatabaseName
                toDatabase.iseriesTenantLibrary = replaceString(fromDatabase.iseriesTenantLibrary, fromTenantId.toUpperCase(), toTenantId.toUpperCase())
                toDatabase.iseriesLibrary = replaceString(fromDatabase.iseriesLibrary, fromDatabase.name, toDatabaseName)

                log.info("Copying the database entity")

                em.persist(toDatabase)


                // Copy foldertypes
                Query folderTypesQuery = em.createQuery('select e from wfmarchive_Foldertype e where e.tenantId = :tenant and e.database = :database', Foldertype.class)
                folderTypesQuery.setView(Foldertype.class, 'foldertype-view')
                folderTypesQuery.setParameter("tenant", fromTenantId)
                folderTypesQuery.setParameter("database", fromDatabase)

                def listOfFoldertypes = folderTypesQuery.getResultList()

                log.info("Copying foldertypes - ${listOfFoldertypes.size().toString()} records")
                listOfFoldertypes.each {Foldertype foldertype ->

                    CopyFolderType(foldertype, toTenantId, toDatabase)

                }

                // Copy documenttypes
                Query documentTypesQuery = em.createQuery('select e from wfmarchive_DocumentType e where e.tenantId = :tenant and e.database = :database', DocumentType.class)
                documentTypesQuery.setView(DocumentType.class, "documentType-view")
                documentTypesQuery.setParameter("tenant", fromTenantId)
                documentTypesQuery.setParameter("database", fromDatabase)

                def listOfDocumentTypes = documentTypesQuery.getResultList()

                log.info("Copying documenttypes - ${listOfDocumentTypes.size().toString()} records ")
                listOfDocumentTypes.each {DocumentType documentType ->


                    CopyDocumentType(fromTenantId, documentType, toTenantId, toDatabase)

                }


                // Copy Organizations
                def organizationQuery = em.createQuery('select e from wfmarchive_Organization e where e.tenantId = :tenant and e.database = :database', Organization.class)
                organizationQuery.setView(Organization.class, "organization-view")
                organizationQuery.setParameter("tenant", fromTenantId)
                organizationQuery.setParameter("database", fromDatabase)

                def listOfOrganization = organizationQuery.getResultList()

                log.info("Copying organizations - ${listOfOrganization.size().toString()} records")
                listOfOrganization.each {Organization organization ->

                    CopyOrganization(organization, toTenantId, toDatabase)

                }

                // Copy XML definitions
                def xmlQuery = em.createQuery('select e from wfmarchive_Xml e where e.tenantId = :tenant and e.database = :database', Xml.class)
                xmlQuery.setView(Xml.class, "xml-view")
                xmlQuery.setParameter("tenant", fromTenantId)
                xmlQuery.setParameter("database", fromDatabase)

                def listOfXml = xmlQuery.getResultList()

                log.info("Copying xml definitions - ${listOfXml.size().toString()} records")
                listOfXml.each {Xml xml ->

                    CopyXml(xml, toTenantId, toDatabase)

                }


                // Copy mapping definitions
                def mappingQuery = em.createQuery('select e from wfmarchive_Mapping e where e.tenantId = :tenant and e.database = :database', Mapping.class)
                mappingQuery.setView(Mapping.class, "mapping-view")
                mappingQuery.setParameter("tenant", fromTenantId)
                mappingQuery.setParameter("database", fromDatabase)

                def listOfMapping = mappingQuery.getResultList()

                log.info("Copying mapping definitions - ${listOfMapping.size().toString()} records")
                listOfMapping.each {Mapping mapping ->
                    CopyMapping(mapping, toTenantId, toDatabase)
                }


                // Copy workflows
                def workflowQuery = em.createQuery('select e from wfmarchive_Workflows e where e.tenantId = :tenant and e.database = :database', Workflows.class)
                workflowQuery.setView(Workflows.class, "workflows-view")
                workflowQuery.setParameter("tenant", fromTenantId)
                workflowQuery.setParameter("database", fromDatabase)

                def listOfWorkflows = workflowQuery.getResultList()

                log.info("Copying workflows - ${listOfWorkflows.size().toString()} records")
                listOfWorkflows.each {Workflows workflows ->

                    CopyWorkflows(workflows, toTenantId, toDatabase)

                }

                // Copy folderpolling
                def folderPollingQuery = em.createQuery('select e from wfmarchive_FolderPolling e where e.tenantId = :tenant and e.database = :database', FolderPolling.class)
                folderPollingQuery.setView(FolderPolling.class, "folderPolling-view")
                folderPollingQuery.setParameter("tenant", fromTenantId)
                folderPollingQuery.setParameter("database", fromDatabase)

                def listOfFolderPollings = folderPollingQuery.getResultList()

                log.info("Copying folderpollings - ${listOfFolderPollings.size().toString()} records")
                listOfFolderPollings.each {FolderPolling folderPolling ->

                    CopyFolderPolling(folderPolling, toTenantId, toDatabase)

                }


                // Copy REST definitions
                def restQuery = em.createQuery('select e from wfmarchive_Rest e where e.tenantId = :tenant and e.database = :database', Rest.class)
                restQuery.setView(Rest.class, "rest-view")
                restQuery.setParameter("tenant", fromTenantId)
                restQuery.setParameter("database", fromDatabase)

                def listOfRest = restQuery.getResultList()

                log.info("Copying rest definitions - ${listOfRest.size().toString()} records")
                listOfRest.each {Rest rest ->
                    CopyRest(rest, toTenantId, toDatabase)
                }

                // Copy REST Mapping definitions
                def restMappingQuery = em.createQuery('select e from wfmarchive_RestMapping e where e.tenantId = :tenant and e.database = :database', RestMapping.class)
                restMappingQuery.setView(RestMapping.class, "restMapping-view")
                restMappingQuery.setParameter("tenant", fromTenantId)
                restMappingQuery.setParameter("database", fromDatabase)

                def listOfRestMapping = restMappingQuery.getResultList()

                log.info("Copying rest mapping definitions - ${listOfRestMapping.size().toString()} records")
                listOfRestMapping.each {RestMapping restMapping ->
                    CopyRestMapping(restMapping, toTenantId, toDatabase)
                }


                log.info("Commit transactions")
                tx.commit()

                // Create the roles which are needed for the database - Placed last, as we need to have the ned database committed before we can create the roles
                databaseService.createDatabaseRoles(toTenantId, toDatabase.name)

                return true

            } catch (Exception e) {

                log.error("Database transactions are being rolled back because of the below error")
                throw e

            } finally {
                tx.end()
            }

        } catch (Exception ex) {
            throw ex
        }

    }

    /**
     * CopyOrganization
     *
     * Is being called from @CopyDatabase
     *
     * @param tx
     * @param organization
     * @param toTenant
     * @param toDatabase
     * @return
     */
    private def CopyOrganization(Organization organization, String toTenant, Database toDatabase) {
        try {

            Organization copyOrganization = metadata.getTools().copy(organization)

            copyOrganization.setId(UUID.randomUUID())
            copyOrganization.setTenantId(toTenant)
            copyOrganization.setDatabase(toDatabase)

            em.persist(copyOrganization)

            return true

        } catch (Exception e) {

            throw e

        }
    }


    /**
     * CopyWorkflows
     *
     * Is being called from @CopyDatabase
     *
     * @param tx
     * @param workflows
     * @param toTenant
     * @param toDatabase
     * @return
     */
    private def CopyWorkflows(Workflows workflows, String toTenant, Database toDatabase) {
        try {

            Workflows copyWorkflows = metadata.getTools().copy(workflows)

            copyWorkflows.setId(UUID.randomUUID())
            copyWorkflows.setTenantId(toTenant)
            copyWorkflows.setDatabase(toDatabase)

            em.persist(copyWorkflows)

            return true

        } catch (Exception e) {

            throw e

        }
    }

    /**
     * CopyXml
     *
     * Is being called from @CopyDatabase
     *
     * @param tx
     * @param organization
     * @param toTenant
     * @param toDatabase
     * @return
     */
    private def CopyXml(Xml xml, String toTenant, Database toDatabase) {
        try {

            Xml copyXml = metadata.getTools().copy(xml)

            copyXml.setId(UUID.randomUUID())
            copyXml.setTenantId(toTenant)
            copyXml.setDatabase(toDatabase)

            em.persist(copyXml)

            Query xmlTagsQuery = em.createQuery('select e from wfmarchive_XmlTags e where e.tenantId = :tenant and e.xml = :xml', XmlTags.class)
            xmlTagsQuery.setView(XmlTags.class, "xmlTags-view")
            xmlTagsQuery.setParameter("tenant", xml.getTenantId())
            xmlTagsQuery.setParameter("xml", xml)

            def listOfXmlTags = xmlTagsQuery.getResultList()

            log.info("Copying xml tags - ${listOfXmlTags.size().toString()} records")
            listOfXmlTags.each {XmlTags xmlTags ->

                CopyXmlTags(xmlTags, toTenant, copyXml)

            }

            return true

        } catch (Exception e) {

            throw e

        }
    }


    private def CopyXmlTags(XmlTags fromXmlTag, String toTenant, Xml copyXml) {

        try {

            XmlTags copyXmlTags = metadata.getTools().copy(fromXmlTag)

            copyXmlTags.setId(UUID.randomUUID())
            copyXmlTags.setTenantId(toTenant)
            copyXmlTags.setXml(copyXml)

            em.persist(copyXmlTags)

            return true

        } catch (Exception e) {

            throw e

        }


    }

    private def CopyMapping(Mapping mapping, String toTenant, Database toDatabase) {
        try {

            Mapping copyMapping = metadata.getTools().copy(mapping)

            copyMapping.setId(UUID.randomUUID())
            copyMapping.setTenantId(toTenant)
            copyMapping.setDatabase(toDatabase)
            copyMapping.setDocumenttype(findNewDocumentTypeFromMapping(mapping, toTenant, toDatabase))
            copyMapping.setXml(findNewXml(mapping, toTenant, toDatabase))

            em.persist(copyMapping)

            Query mappingFieldsQuery = em.createQuery('select e from wfmarchive_MappingFields e where e.tenantId = :tenant and e.mapping = :mapping', MappingFields.class)
            mappingFieldsQuery.setView(MappingFields.class, "mappingFields-view")
            mappingFieldsQuery.setParameter("tenant", mapping.tenantId)
            mappingFieldsQuery.setParameter("mapping", mapping)

            def listOfMappingFields = mappingFieldsQuery.getResultList()

            log.info("Copying mapping fields - records ${listOfMappingFields.size().toString()}")
            listOfMappingFields.each {MappingFields mappingFields ->

                CopyMappingFields(mappingFields, toTenant, copyMapping)

            }

            return true

        } catch (Exception e) {

            throw e

        }
    }


    private def CopyMappingFields(MappingFields fromMappingFields, String toTenant, Mapping copyMapping) {

        try {

            MappingFields copyMappingFields = metadata.getTools().copy(fromMappingFields)

            copyMappingFields.setId(UUID.randomUUID())
            copyMappingFields.setTenantId(toTenant)
            copyMappingFields.setMapping(copyMapping)
            copyMappingFields.setDocumentfield(findNewDocumentField(fromMappingFields.documentfield.documenttype, fromMappingFields.documentfield.name))
            copyMappingFields.setXmltag(findNewXmlTag(fromMappingFields.xmltag.tag, toTenant, copyMapping))

            em.persist(copyMappingFields)

            return true

        } catch (Exception e) {

            throw e

        }


    }

    private def CopyDocumentType(String fromTenant, DocumentType fromDocumentType, String toTenant, Database toDatabase) {

        try {

            DocumentType copyDocumentType = metadata.getTools().copy(fromDocumentType)

            copyDocumentType.setId(UUID.randomUUID())
            copyDocumentType.setTenantId(toTenant)
            copyDocumentType.setDatabase(toDatabase)

            em.persist(copyDocumentType)

            Query documentFieldsQuery = em.createQuery('select e from wfmarchive_DocumentFields e where e.tenantId = :tenant and e.documenttype = :doctype', DocumentFields.class)
            documentFieldsQuery.setView(DocumentFields.class, "documentFields-view")
            documentFieldsQuery.setParameter("tenant", fromTenant)
            documentFieldsQuery.setParameter("doctype", fromDocumentType)

            def listOfDocumentFields = documentFieldsQuery.getResultList()

            log.info("Copying document fields - ${listOfDocumentFields.size().toString()} records")
            listOfDocumentFields.each {DocumentFields documentFields ->

                CopyDocumentField(documentFields, toTenant, copyDocumentType)

            }

            Query archivingEventsQuery = em.createQuery('select e from wfmarchive_ArchivingEvents e where e.tenantId = :tenant and e.documenttype = :doctype', ArchivingEvents.class)
            archivingEventsQuery.setView(ArchivingEvents.class, "archivingEvents-view")
            archivingEventsQuery.setParameter("tenant", fromTenant)
            archivingEventsQuery.setParameter("doctype", fromDocumentType)

            def listOfArchivingEvents = archivingEventsQuery.getResultList()

            log.info("Copying archivingevents ${listOfArchivingEvents.size().toString()} records")
            listOfArchivingEvents.each {ArchivingEvents archivingEvents ->

                CopyArchivingEvent(archivingEvents, toTenant, copyDocumentType)

            }


            return true

        } catch (Exception e) {

            throw e

        }


    }


    private def CopyDocumentField(DocumentFields fromDocumentField, String toTenant, DocumentType copyDocumentType) {

        try {

            DocumentFields copyDocumentFields = metadata.getTools().copy(fromDocumentField)

            copyDocumentFields.setId(UUID.randomUUID())
            copyDocumentFields.setTenantId(toTenant)
            copyDocumentFields.setDocumenttype(copyDocumentType)

            log.debug(copyDocumentFields.dump())

            em.persist(copyDocumentFields)

            return true

        } catch (Exception e) {

            throw e

        }


    }


    private def CopyFolderType(Foldertype fromFolderType, String toTenant, Database toDatabase) {

        try {

            Foldertype copyFoldertype = metadata.getTools().copy(fromFolderType)

            copyFoldertype.setId(UUID.randomUUID())
            copyFoldertype.setTenantId(toTenant)
            copyFoldertype.setDatabase(toDatabase)

            em.persist(copyFoldertype)

            /* Skal jo ikke kopieres, da det ikke er en del af opsætningen !!!
               Query folderKeysQuery = em.createQuery('select e from wfmarchive_FolderKeys e where e.tenantId = :tenant and e.foldertype = :foldertype', FolderKeys.class)
                folderKeysQuery.setView(FolderKeys.class, "folderKeys-view")
                folderKeysQuery.setParameter("tenant", fromFolderType.getTenantId())
                folderKeysQuery.setParameter("foldertype", fromFolderType)

                def listOfFolderKeys = folderKeysQuery.getResultList()

                log.info("Copying folderkeys - ${listOfFolderKeys.size().toString()} records")
                listOfFolderKeys.each {FolderKeys folderKeys ->

                    CopyFolderKeys(em, toTenant, copyFoldertype, folderKeys)

                }
                */

            Query foldertypeFieldsQuery = em.createQuery('select e from wfmarchive_FolderTypeFields e where e.tenantId = :tenant and e.foldertype = :foldertype', FolderTypeFields.class)
            foldertypeFieldsQuery.setView(FolderTypeFields.class, "folderTypeFields-view")
            foldertypeFieldsQuery.setParameter("tenant", fromFolderType.getTenantId())
            foldertypeFieldsQuery.setParameter("foldertype", fromFolderType)

            def listOfFolderTypeFields = foldertypeFieldsQuery.getResultList()

            log.info("Copying foldertypefields - ${listOfFolderTypeFields.size().toString()} records")
            listOfFolderTypeFields.each {FolderTypeFields folderTypeFields ->

                CopyFolderTypeFields(toTenant, copyFoldertype, folderTypeFields)

            }

            return true

        } catch (Exception e) {

            throw e

        }


    }

    private def CopyFolderKeys(String toTenant, Foldertype copyFolderType, FolderKeys fromFolderKeys) {

        try {

            FolderKeys copyFolderKeys = metadata.getTools().copy(fromFolderKeys)

            copyFolderKeys.setId(UUID.randomUUID())
            copyFolderKeys.setTenantId(toTenant)
            copyFolderKeys.setFoldertype(copyFolderType)
            // TODO Hvad med organization - Den skal vel også kopieres ind her - Men den er allerede oprettet og skal kopieres ind udfra navnet
            // copyFolderKeys.setOrganization()
            em.persist(copyFolderKeys)

            return true

        } catch (Exception e) {

            throw e

        }

    }

    private def CopyFolderTypeFields(String toTenant, Foldertype copyFolderType, FolderTypeFields fromFolderTypeFields) {

        try {

            FolderTypeFields copyFolderTypeFields = metadata.getTools().copy(fromFolderTypeFields)

            copyFolderTypeFields.setId(UUID.randomUUID())
            copyFolderTypeFields.setTenantId(toTenant)
            copyFolderTypeFields.setFoldertype(copyFolderType)
            em.persist(copyFolderTypeFields)

            return true

        } catch (Exception e) {

            throw e

        }

    }


    private def CopyArchivingEvent(ArchivingEvents fromArchivingEvent, String toTenant, DocumentType copyDocumentType) {

        try {

            ArchivingEvents copyArchivingEvents = metadata.getTools().copy(fromArchivingEvent)

            copyArchivingEvents.setId(UUID.randomUUID())
            copyArchivingEvents.setTenantId(toTenant)
            copyArchivingEvents.setKeyfield(findNewDocumentField(copyDocumentType, fromArchivingEvent.getKeyfield()?.name))
            copyArchivingEvents.setOrgfield(findNewDocumentField(copyDocumentType, fromArchivingEvent.getOrgfield()?.name))
            copyArchivingEvents.setDescfield(findNewDocumentField(copyDocumentType, fromArchivingEvent.getDescfield()?.name))
            copyArchivingEvents.setFoldertype(findNewFoldertype(copyDocumentType, fromArchivingEvent.getFoldertype()?.name))
            copyArchivingEvents.setDocumenttype(copyDocumentType)

            em.persist(copyArchivingEvents)

            return true

        } catch (Exception e) {

            throw e

        }


    }

    /**
     * CopyXml
     *
     * Is being called from @CopyDatabase
     *
     * @param tx
     * @param organization
     * @param toTenant
     * @param toDatabase
     * @return
     */
    private def CopyRest(Rest rest, String toTenant, Database toDatabase) {
        try {

            Rest copyRest = metadata.getTools().copy(rest)

            copyRest.setId(UUID.randomUUID())
            copyRest.setTenantId(toTenant)
            copyRest.setDatabase(toDatabase)

            em.persist(copyRest)

            Query restFieldsQuery = em.createQuery('select e from wfmarchive_RestFields e where e.tenantId = :tenant and e.rest = :rest', RestFields.class)
            restFieldsQuery.setView(RestFields.class, "restFields-view")
            restFieldsQuery.setParameter("tenant", rest.getTenantId())
            restFieldsQuery.setParameter("rest", rest)

            def listOfRestFields = restFieldsQuery.getResultList()

            log.info("Copying rest fields - ${listOfRestFields.size().toString()} records")
            listOfRestFields.each {RestFields restFields ->
                CopyRestFields(restFields, toTenant, copyRest)
            }


            return true

        } catch (Exception e) {

            throw e

        }
    }


    private def CopyRestFields(RestFields fromRestFields, String toTenant, Rest copyRest) {

        try {

            RestFields copyRestFields = metadata.getTools().copy(fromRestFields)

            copyRestFields.setId(UUID.randomUUID())
            copyRestFields.setTenantId(toTenant)
            copyRestFields.setRest(copyRest)

            em.persist(copyRestFields)

            return true

        } catch (Exception e) {

            throw e

        }


    }

    private def CopyRestMapping(RestMapping restMapping, String toTenant, Database toDatabase) {
        try {

            RestMapping copyRestMapping = metadata.getTools().copy(restMapping)

            copyRestMapping.setId(UUID.randomUUID())
            copyRestMapping.setTenantId(toTenant)
            copyRestMapping.setDatabase(toDatabase)
            copyRestMapping.setDocumenttype(findNewDocumentTypeFromRestMapping(restMapping, toTenant, toDatabase))
            copyRestMapping.setRest(findNewRestFromName(restMapping.rest, toTenant, toDatabase))

            em.persist(copyRestMapping)

            Query restMappingFieldsQuery = em.createQuery('select e from wfmarchive_RestMappingFields e where e.tenantId = :tenant and e.restMapping = :restmapping', RestMappingFields.class)
            restMappingFieldsQuery.setView(RestMappingFields.class, "restMappingFields-view")
            restMappingFieldsQuery.setParameter("tenant", restMapping.tenantId)
            restMappingFieldsQuery.setParameter("restmapping", restMapping)

            def listOfMappingFields = restMappingFieldsQuery.getResultList()

            log.info("Copying rest mapping fields - records ${listOfMappingFields.size().toString()}")
            listOfMappingFields.each {RestMappingFields restMappingFields ->

                CopyRestMappingFields(restMappingFields, toTenant, copyRestMapping)

            }


            return true

        } catch (Exception e) {

            throw e

        }
    }

    private def CopyRestMappingFields(RestMappingFields fromRestMappingFields, String toTenant, RestMapping copyRestMapping) {

        try {

            RestMappingFields copyRestMappingFields = metadata.getTools().copy(fromRestMappingFields)

            copyRestMappingFields.setId(UUID.randomUUID())
            copyRestMappingFields.setTenantId(toTenant)
            copyRestMappingFields.setRestMapping(copyRestMapping)
            copyRestMappingFields.setDocumentfield(findNewDocumentField(copyRestMapping.documenttype, fromRestMappingFields.documentfield.name))
            copyRestMappingFields.setRestFields(findNewRestField(fromRestMappingFields.restFields.field, toTenant, copyRestMapping.rest))

            em.persist(copyRestMappingFields)

            return true

        } catch (Exception e) {

            throw e

        }


    }

    /**
     * findNewDocumentField
     *
     * The document fields have been copied from another tenant and database. They exist under this new tenant and database, but we need to know the correct id of these newly created fields
     * so that we can assign them correctly
     *
     */
    private DocumentFields findNewDocumentField(DocumentType copyDocumentType, String fromDocumentFieldsName) {
        // Find id'en på det netop oprettede felt, som har samme navn som feltet der blev kopieret fra

        try {

            Query documentFieldsQuery = em.createQuery('select e from wfmarchive_DocumentFields e where e.tenantId = :tenant and e.documenttype = :doctype and e.name=:name', DocumentFields.class)
            documentFieldsQuery.setView(DocumentFields.class, "documentFields-view")
            documentFieldsQuery.setParameter("tenant", copyDocumentType.tenantId)
            documentFieldsQuery.setParameter("doctype", copyDocumentType)
            documentFieldsQuery.setParameter("name", fromDocumentFieldsName)

            def documentFields = documentFieldsQuery.getResultList()

            if (documentFields.size() > 0) {
                return documentFields[0]
            } else {
                log.warn("Did not find the documentfield: ${fromDocumentFieldsName}")
                return null
            }

        } catch (RuntimeException e) {

            // If nothing is found, then we return null
            throw e

        }

    }

    /**
     * findNewFoldertype
     *
     * The document fields have been copied from another tenant and database. They exist under this new tenant and database, but we need to know the correct id of these newly created fields
     * so that we can assign them correctly
     *
     */
    private Foldertype findNewFoldertype(DocumentType copyDocumentType, String fromFoldertypeName) {
        // Find id'en på det netop oprettede felt, som har samme navn som feltet der blev kopieret fra

        try {

            Query foldertypeQuery = em.createQuery('select e from wfmarchive_Foldertype e where e.tenantId = :tenant and e.database = :database and e.name=:name', Foldertype.class)
            foldertypeQuery.setView(Foldertype.class, "foldertype-view")
            foldertypeQuery.setParameter("tenant", copyDocumentType.tenantId)
            foldertypeQuery.setParameter("database", copyDocumentType.database)
            foldertypeQuery.setParameter("name", fromFoldertypeName)

            def folderTypes = foldertypeQuery.getResultList()

            if (folderTypes.size() > 0) {
                // log.info("Found the foldertype")
                return folderTypes[0]
            } else {
                log.warn("Did not find the foldertype name: ${fromFoldertypeName}")
                return null
            }

        } catch (RuntimeException e) {

            // If nothing is found, then we return null
            throw e

        }

    }

    private def CopyFolderPolling(FolderPolling fromFolderPolling, String toTenant, Database toDatabase) {

        try {

            FolderPolling copyFolderPolling = metadata.getTools().copy(fromFolderPolling)

            copyFolderPolling.setId(UUID.randomUUID())
            copyFolderPolling.setTenantId(toTenant)
            copyFolderPolling.setDatabase(toDatabase)
            copyFolderPolling.mapping = findNewMapping(toTenant, toDatabase, fromFolderPolling.mapping.name)

            // replace with the new database name
            copyFolderPolling.name = replaceString(fromFolderPolling.database.name, fromFolderPolling.database.name, toDatabase.name)
            copyFolderPolling.fromFolder = replaceString(fromFolderPolling.fromFolder, fromFolderPolling.database.name, toDatabase.name)

            em.persist(copyFolderPolling)

            return true

        } catch (Exception e) {

            throw e

        }


    }


    private DocumentType findNewDocumentTypeFromMapping(Mapping oldMapping, String toTenant, Database toDatabase) {

        // Find id'en på det netop oprettede felt, som har samme navn som feltet der blev kopieret fra

        try {

            Query documentTypeQuery = em.createQuery('select e from wfmarchive_DocumentType e where e.tenantId = :tenant and e.database = :database and e.name=:name', DocumentType.class)
            documentTypeQuery.setView(DocumentType.class, "documentType-view")
            documentTypeQuery.setParameter("tenant", toTenant)
            documentTypeQuery.setParameter("database", toDatabase)
            documentTypeQuery.setParameter("name", oldMapping.documenttype.name)

            def documentTypeList = documentTypeQuery.getResultList()

            if (documentTypeList.size() > 0) {
                // log.info("Found the foldertype")
                return documentTypeList[0]
            } else {
                log.warn("Did not find the documenttype named: ${oldMapping.documenttype.name}")
                return null
            }

        } catch (RuntimeException e) {

            // If nothing is found, then we return null
            throw e

        }

    }

    private DocumentType findNewDocumentTypeFromRestMapping(RestMapping oldRestMapping, String toTenant, Database toDatabase) {

        // Find id'en på det netop oprettede felt, som har samme navn som feltet der blev kopieret fra

        try {

            Query documentTypeQuery = em.createQuery('select e from wfmarchive_DocumentType e where e.tenantId = :tenant and e.database = :database and e.name=:name', DocumentType.class)
            documentTypeQuery.setView(DocumentType.class, "documentType-view")
            documentTypeQuery.setParameter("tenant", toTenant)
            documentTypeQuery.setParameter("database", toDatabase)
            documentTypeQuery.setParameter("name", oldRestMapping.documenttype.name)

            def documentTypeList = documentTypeQuery.getResultList()

            if (documentTypeList.size() > 0) {
                // log.info("Found the foldertype")
                return documentTypeList[0]
            } else {
                log.warn("Did not find the documenttype named: ${oldRestMapping.documenttype.name}")
                return null
            }

        } catch (RuntimeException e) {

            // If nothing is found, then we return null
            throw e

        }

    }

    private Rest findNewRestFromName(Rest oldRest, String toTenant, Database toDatabase) {

        // Find id'en på det netop oprettede felt, som har samme navn som feltet der blev kopieret fra

        try {

            Query restQuery = em.createQuery('select e from wfmarchive_Rest e where e.tenantId = :tenant and e.database = :database and e.name=:name', Rest.class)
            restQuery.setView(Rest.class, "rest-view")
            restQuery.setParameter("tenant", toTenant)
            restQuery.setParameter("database", toDatabase)
            restQuery.setParameter("name", oldRest.name)

            def restList = restQuery.getResultList()

            if (restList.size() > 0) {
                // log.info("Found the foldertype")
                return restList[0]
            } else {
                log.warn("Did not find the rest named: ${oldRest.name}")
                return null
            }

        } catch (RuntimeException e) {

            // If nothing is found, then we return null
            throw e

        }

    }


    private Xml findNewXml(Mapping oldMapping, String toTenant, Database toDatabase) {
        // Find id'en på det netop oprettede felt, som har samme navn som feltet der blev kopieret fra

        try {

            Query xmlQuery = em.createQuery('select e from wfmarchive_Xml e where e.tenantId = :tenant and e.database = :database and e.name=:name', Xml.class)
            xmlQuery.setView(Xml.class, "xml-view")
            xmlQuery.setParameter("tenant", toTenant)
            xmlQuery.setParameter("database", toDatabase)
            xmlQuery.setParameter("name", oldMapping.xml.name)

            def listOfXmls = xmlQuery.getResultList()

            if (listOfXmls.size() > 0) {
                // log.info("Found the foldertype")
                return listOfXmls[0]
            } else {
                log.warn("Did not find the xml named: ${oldMapping.documenttype.name}")
                return null
            }

        } catch (RuntimeException e) {

            // If nothing is found, then we return null
            throw e

        }

    }

    private XmlTags findNewXmlTag(String tag, String toTenant, Mapping copyMapping) {

        // Find id'en på det netop oprettede felt, som har samme navn som feltet der blev kopieret fra

        try {

            Query xmlTagQuery = em.createQuery('select e from wfmarchive_XmlTags e where e.tenantId = :tenant and e.xml = :xml and e.tag=:tag', XmlTags.class)
            xmlTagQuery.setView(XmlTags.class, "xmlTags-view")
            xmlTagQuery.setParameter("tenant", toTenant)
            xmlTagQuery.setParameter("xml", copyMapping.xml)
            xmlTagQuery.setParameter("tag", tag)

            def listOfXmlTags = xmlTagQuery.getResultList()

            if (listOfXmlTags.size() > 0) {
                // log.info("Found the foldertype")
                return listOfXmlTags[0]
            } else {
                log.warn("Did not find the xmltags named: ${fromXml.name}")
                return null
            }

        } catch (RuntimeException e) {

            // If nothing is found, then we return null
            throw e

        }

    }

    private RestFields findNewRestField(String field, String toTenant, Rest copyRest) {

        // Find id'en på det netop oprettede felt, som har samme navn som feltet der blev kopieret fra

        try {

            Query restMappingFieldQuery = em.createQuery('select e from wfmarchive_RestFields e where e.tenantId = :tenant and e.rest = :rest and e.field=:field', RestFields.class)
            restMappingFieldQuery.setView(RestFields.class, "restFields-view")
            restMappingFieldQuery.setParameter("tenant", toTenant)
            restMappingFieldQuery.setParameter("rest", copyRest)
            restMappingFieldQuery.setParameter("field", field)

            def listOfRestFields = restMappingFieldQuery.getResultList()

            if (listOfRestFields.size() > 0) {
                // log.info("Found the foldertype")
                return listOfRestFields[0]
            } else {
                log.warn("Did not find the rest field named: ${field}")
                return null
            }

        } catch (RuntimeException e) {

            // If nothing is found, then we return null
            throw e

        }

    }

    private Mapping findNewMapping(String toTenant, Database toDatabase, String name) {

        // Find id'en på det netop oprettede felt, som har samme navn som feltet der blev kopieret fra

        try {

            Query mappingsQuery = em.createQuery('select e from wfmarchive_Mapping e where e.tenantId = :tenant and e.database = :database and e.name = :name', Mapping.class)
            mappingsQuery.setView(Mapping.class, "mapping-view")
            mappingsQuery.setParameter("tenant", toTenant)
            mappingsQuery.setParameter("database", toDatabase)
            mappingsQuery.setParameter("name", name)

            def listOfMappings = mappingsQuery.getResultList()

            if (listOfMappings.size() > 0) {
                return listOfMappings[0]
            } else {
                log.warn("Did not find the mapping: ${name}")
                return null
            }

        } catch (RuntimeException e) {

            // If nothing is found, then we return null
            throw e

        }

    }

    private replaceString(String theString, String replString, String replWith) {

        if (theString) {
            String encodedString = URLEncoder.encode(theString, "UTF-8")
            encodedString = StringUtils.replace(encodedString, replString.trim(), replWith.trim())
            return URLDecoder.decode(encodedString, "UTF-8")
        } else return null

    }

}
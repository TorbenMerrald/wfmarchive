package dk.bpas.wfmarchive.service;

import com.haulmont.cuba.core.EntityManager;
import com.haulmont.cuba.core.Persistence;
import com.haulmont.cuba.core.Transaction;
import com.haulmont.cuba.core.global.DataManager;
import com.haulmont.cuba.core.global.Metadata;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dk.bpas.wfmarchive.entity.*;
import groovy.util.logging.Slf4j;
import org.slf4j.Logger;
import org.springframework.stereotype.Service;

import javax.inject.Inject;
import java.io.File;
import java.util.UUID;

/**
 * Service bean for importing entities from JSON files into the application's database.
 * Provides methods for processing various entity types such as Rest, RestMapping, Database, and FolderType.
 * Handles entity creation or updates based on the content of the JSON files.
 * Ensures that related entities are fetched or created as needed.
 * Logs the processing activities and handles potential errors during the import process.
 */
@Slf4j
@Service(JsonImportService.NAME)
public class JsonImportServiceBean implements JsonImportService {

    public static final String NAME = "wfmarchive_JsonImportService";

    @Inject
    private Logger log;

    @Inject
    private Metadata metadata;

    @Inject
    private DataManager dataManager;

    @Inject
    private Persistence persistence;

    private EntityManager em;

    @Override
    public void importRestFromJson(String jsonFilePath, String tenantId, String databaseName) {
        processJsonFile(jsonFilePath, "wfmarchive_Rest", tenantId, databaseName);
    }

    @Override
    public void importRestMappingFromJson(String jsonFilePath, String tenantId, String databaseName) {
        processJsonFile(jsonFilePath, "wfmarchive_RestMapping", tenantId, databaseName);
    }

    @Override
    public void importDatabaseFromJson(String jsonFilePath, String tenantId, String databaseName) {
        processJsonFile(jsonFilePath, "wfmarchive_Database", tenantId, databaseName);
    }

    @Override
    public void importFolderTypeFromJson(String jsonFilePath, String tenantId, String databaseName) {
        processJsonFile(jsonFilePath, "wfmarchive_Foldertype", tenantId, databaseName);
    }

    private void processJsonFile(String jsonFilePath, String entityType, String tenantId, String databaseName) {
        try (Transaction tx = persistence.createTransaction()) {
            try {
                em = persistence.getEntityManager();
                ObjectMapper objectMapper = new ObjectMapper();
                JsonNode rootNode = objectMapper.readTree(new File(jsonFilePath));

                for (JsonNode entityNode : rootNode) {
                    if (entityNode.get("_entityName").asText().equals(entityType)) {
                        importEntity(entityNode, tenantId, databaseName);
                    }
                }

                tx.commit();
            } catch (Exception e) {
                log.error("Error processing JSON file", e);
                throw new RuntimeException("Failed to process JSON", e);
            }
        }
    }

    private void importEntity(JsonNode entityNode, String tenantId, String databaseName) {
        String entityName = entityNode.get("_entityName").asText();
        log.info("Processing entity: " + entityName);

        switch (entityName) {
            case "wfmarchive_Rest":
                importRest(entityNode, tenantId, databaseName);
                break;
            case "wfmarchive_RestMapping":
                importRestMapping(entityNode, tenantId, databaseName);
                break;
            case "wfmarchive_Database":
                importDatabase(entityNode, tenantId, databaseName);
                break;
            case "wfmarchive_Foldertype":
                importFolderType(entityNode, tenantId, databaseName);
                break;
            default:
                log.warn("Unsupported entity type: " + entityName);
                break;
        }
    }

    public void importRest(JsonNode entityNode, String tenantId, String databaseName) {
        String id = entityNode.path("id").asText();
        String name = entityNode.path("name").asText();

        Database database = findDatabase(tenantId, databaseName);
        Rest existingRest = findRest(tenantId, database, name);

        if (existingRest != null) {
            log.info("Updating existing REST entity: " + name);
            updateSimpleFieldsIfChanged(entityNode, existingRest);
            em.merge(existingRest);
        } else {
            log.info("Creating new REST entity: " + name);
            Rest newRest = metadata.create(Rest.class);
            newRest.setId(UUID.randomUUID());
            newRest.setTenantId(tenantId);
            newRest.setName(name);
            newRest.setDescription(entityNode.path("description").asText());

            // Safe read of decimalFormat with fallback
            String decimalFormatStr = entityNode.path("decimalFormat").asText("KOMMA");
            DecimalFormatEnum decimalFormat;
            try {
                decimalFormat = DecimalFormatEnum.valueOf(decimalFormatStr);
            } catch (IllegalArgumentException e) {
                log.warn("Unknown decimal format '{}', falling back to 'KOMMA'", decimalFormatStr);
                decimalFormat = DecimalFormatEnum.KOMMA;
            }
            newRest.setDecimalFormat(decimalFormat);

            // Safe read of dateFormat with fallback
            String dateFormatStr = entityNode.path("dateFormat").asText("YYYYMMDD");
            DateFormatEnum dateFormat;
            try {
                dateFormat = DateFormatEnum.valueOf(dateFormatStr);
            } catch (IllegalArgumentException e) {
                log.warn("Unknown date format '{}', falling back to 'YYYYMMDD'", dateFormatStr);
                dateFormat = DateFormatEnum.valueOf("YYYYMMDD");
            }
            newRest.setDateFormat(dateFormat);

            // Safe read of arrayFormat with fallback
            String arrayFormatStr = entityNode.path("arrayFormat").asText("SEMICOLON");
            FieldArrayType arrayFormat;
            try {
                arrayFormat = FieldArrayType.valueOf(arrayFormatStr);
            } catch (IllegalArgumentException e) {
                log.warn("Unknown array format '{}', falling back to 'SEMICOLON'", arrayFormatStr);
                arrayFormat = FieldArrayType.SEMICOLON;
            }
            newRest.setArrayFormat(arrayFormat);

            newRest.setDatabase(database);
            em.persist(newRest);

            if (entityNode.has("restfields")) {
                for (JsonNode fieldNode : entityNode.get("restfields")) {
                    importRestField(fieldNode, newRest);
                }
            }
        }
    }


    private void importRestField(JsonNode fieldNode, Rest restEntity) {

        String field = fieldNode.get("field").asText();
        String testvalue = fieldNode.path("testvalue").asText("");

        RestFields newField = metadata.create(RestFields.class);
        newField.setId(UUID.randomUUID());
        newField.setRest(restEntity);
        newField.setField(field);
        newField.setTestvalue(testvalue);

        em.persist(newField);
    }

    public void importRestMapping(JsonNode entityNode, String tenantId, String databaseName) {
        String restMappingName = entityNode.path("name").asText();

        Database database = findDatabase(tenantId, databaseName);
        Rest rest = findRest(tenantId, database, entityNode.path("rest").path("name").asText());
        DocumentType documentType = findDocumentTypeByName(tenantId, database, entityNode.path("documenttype").path("name").asText());

        if (rest == null || documentType == null) {
            throw new RuntimeException("Required related entities (Rest, DocumentType) not found by name for RestMapping: " + restMappingName);
        }

        RestMapping existingMapping = findRestMappingByName(tenantId, database, restMappingName);

        if (existingMapping != null) {
            log.info("Updating existing RestMapping entity: " + restMappingName);
            // updateRestMappingFields(entityNode, existingMapping);
            // em.merge(existingMapping);
        } else {
            log.info("Creating new RestMapping entity: " + restMappingName);
            RestMapping newMapping = metadata.create(RestMapping.class);
            newMapping.setId(UUID.randomUUID());
            newMapping.setTenantId(tenantId);
            newMapping.setName(restMappingName);
            newMapping.setDatabase(database);
            newMapping.setRest(rest);
            newMapping.setDocumenttype(documentType);
            newMapping.setDescription(entityNode.path("description").asText());
            em.persist(newMapping);

            if (entityNode.has("restmappingfields")) {
                for (JsonNode fieldNode : entityNode.get("restmappingfields")) {
                    importRestMappingField(fieldNode, newMapping);
                }
            }
        }
    }

    private void importRestMappingField(JsonNode fieldNode, RestMapping restMapping) {
        String fixedValue = fieldNode.path("fixed").asText();
        String documentFieldName = fieldNode.path("documentfield").path("name").asText();
        String restFieldName = fieldNode.path("restFields").path("field").asText();

        DocumentFields documentField = findDocumentFieldByName(restMapping, documentFieldName);
        RestFields restField = findRestFieldByName(restMapping, restFieldName);

        if (documentField == null) {
            throw new RuntimeException("DocumentField not found: " + documentFieldName);
        }

        RestMappingFields mappingField = metadata.create(RestMappingFields.class);
        mappingField.setId(UUID.randomUUID());
        mappingField.setRestMapping(restMapping);
        mappingField.setDocumentfield(documentField);
        mappingField.setRestFields(restField);
        mappingField.setFixed(fixedValue);

        em.persist(mappingField);
    }

    public void importDatabase(JsonNode entityNode, String tenantId, String databaseName) {
        log.info("Importing Database not yet implemented");
    }

    public void importFolderType(JsonNode entityNode, String tenantId, String databaseName) {
        log.info("Importing FolderType is not yet implemented");
    }

    private Rest findRest(String tenantId, Database database, String restName) {
        return em.createQuery("SELECT e FROM wfmarchive_Rest e WHERE e.tenantId = :tenant AND e.database = :database AND e.name = :name", Rest.class)
                .setParameter("tenant", tenantId)
                .setParameter("database", database)
                .setParameter("name", restName)
                .getFirstResult();
    }

    private RestMapping findRestMappingByName(String tenantId, Database database, String mappingName) {
        return em.createQuery("SELECT e FROM wfmarchive_RestMapping e WHERE e.tenantId = :tenant AND e.database = :database AND e.name = :name", RestMapping.class)
                .setParameter("tenant", tenantId)
                .setParameter("database", database)
                .setParameter("name", mappingName)
                .getFirstResult();
    }

    private DocumentType findDocumentTypeByName(String tenantId, Database database, String docTypeName) {
        return em.createQuery("SELECT e FROM wfmarchive_DocumentType e WHERE e.tenantId = :tenant AND e.database = :database AND e.name = :name", DocumentType.class)
                .setParameter("tenant", tenantId)
                .setParameter("database", database)
                .setParameter("name", docTypeName)
                .getFirstResult();
    }

    private DocumentFields findDocumentFieldByName(RestMapping restMapping, String name) {
        return em.createQuery("SELECT e FROM wfmarchive_DocumentFields e WHERE e.documenttype = :documenttype AND e.name = :name", DocumentFields.class)
                .setParameter("documenttype", restMapping.getDocumenttype())
                .setParameter("name", name)
                .getFirstResult();
    }


    private RestFields findRestFieldByName(RestMapping restMapping, String name) {
        return em.createQuery("SELECT e FROM wfmarchive_RestFields e WHERE e.rest = :rest AND e.field = :name", RestFields.class)
                .setParameter("rest", restMapping.getRest())
                .setParameter("name", name)
                .getFirstResult();
    }

    private Database findDatabase(String tenantId, String dbName) {
        return em.createQuery("SELECT e FROM wfmarchive_Database e WHERE e.tenantId = :tenant AND e.name = :name", Database.class)
                .setParameter("tenant", tenantId)
                .setParameter("name", dbName)
                .getFirstResult();
    }

    private void updateSimpleFieldsIfChanged(JsonNode entityNode, Rest target) {
        target.setDescription(entityNode.get("description").asText());
    }
}

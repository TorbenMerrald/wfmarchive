package dk.bpas.wfmarchive.service;

public interface JsonImportService {
    String NAME = "wfmarchive_JsonImportService";

    public void importRestFromJson(String jsonFilePath, String tenantId, String databaseName);

    public void importRestMappingFromJson(String jsonFilePath, String tenantId, String databaseName);


    public void importDatabaseFromJson(String jsonFilePath, String tenantId, String databaseName);

    public void importFolderTypeFromJson(String jsonFilePath, String tenantId, String databaseName);
}
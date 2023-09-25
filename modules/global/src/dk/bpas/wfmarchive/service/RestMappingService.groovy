package dk.bpas.wfmarchive.service

public interface RestMappingService {
    String NAME = "wfmarchive_RestMappingService";

    public String adddocument(String tenant, String archive, String documentype, String mapping, File file, String fileName, String contentType, String metadata)

    public String deletedocument(String tenant, String archive, String documentid)
}
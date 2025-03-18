package dk.bpas.wfmarchive.service

import dk.bpas.wfmarchive.entity.SortOrderEnum

import java.time.LocalDate

public interface RestMappingService {
    String NAME = "wfmarchive_RestMappingService";

    public String adddocument(String tenant, String archive, String documentype, String mapping, File file, String fileName, String contentType, String metadata)

    public String deletedocument(String tenant, String archive, String documentid)

    public String getdocuments(String tenant,
                               String archive,
                               String maps_name,
                               String maps_org,
                               String maps_key,
                               List<String> andFilter,
                               List<String> orFilter,
                               List<String> inFilter,
                               LocalDate fromSortDate,
                               LocalDate toSortDate,
                               int start,
                               int pageSize,
                               SortOrderEnum sortOrder)
}
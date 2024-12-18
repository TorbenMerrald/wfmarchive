package dk.bpas.wfmarchive.pojos;

import java.io.Serializable;

/**
 * Used to request all the fields from a document stored in Mongo
 */
public class UpdateFolderOnDocument implements Serializable {


    public String getTenant() {
        return tenant;
    }

    public void setTenant(String tenant) {
        this.tenant = tenant;
    }

    public String getDatabase() {
        return database;
    }

    public void setDatabase(String database) {
        this.database = database;
    }

    public String getDocumentid() {
        return documentid;
    }

    public void setDocumentid(String documentid) {
        this.documentid = documentid;
    }

    private String tenant;
    private String database;
    private String documentid;


}

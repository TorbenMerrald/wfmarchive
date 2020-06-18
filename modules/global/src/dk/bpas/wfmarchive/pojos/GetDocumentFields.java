package dk.bpas.wfmarchive.pojos;

import java.io.Serializable;

/**
 * Used to request all the fields from a document stored in Mongo
 */
public class GetDocumentFields implements Serializable {

    private String database;
    private String documentid;
    private String documenttype;
    private String externalid;

    public String getDocumenttype() {
        return documenttype;
    }

    public void setDocumenttype(String documenttype) {
        this.documenttype = documenttype;
    }

    public String getExternalid() {
        return externalid;
    }

    public void setExternalid(String externalid) {
        this.externalid = externalid;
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


}

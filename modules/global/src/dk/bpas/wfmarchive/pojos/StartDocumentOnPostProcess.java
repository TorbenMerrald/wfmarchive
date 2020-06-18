package dk.bpas.wfmarchive.pojos;

import java.io.Serializable;

/**
 * Used to request all the fields from a document stored in Mongo
 */
public class StartDocumentOnPostProcess implements Serializable {

    private String database;
    private String documentid;
    private String postprocess;
    private String workflow;

    public StartDocumentOnPostProcess(String database, String documentid, String postprocess, String workflow) {
        this.database = database;
        this.documentid = documentid;
        this.postprocess = postprocess;
        this.workflow = workflow;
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

    public String getPostprocess() {
        return postprocess;
    }

    public void setPostprocess(String postprocess) {
        this.postprocess = postprocess;
    }

    public String getWorkflow() {
        return workflow;
    }

    public void setWorkflow(String workflow) {
        this.workflow = workflow;
    }
}

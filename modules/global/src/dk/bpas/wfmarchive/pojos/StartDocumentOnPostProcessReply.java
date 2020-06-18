package dk.bpas.wfmarchive.pojos;

import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlElementWrapper;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlProperty;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlRootElement;

import java.io.Serializable;
import java.util.ArrayList;

@JacksonXmlRootElement(localName = "getdocumentfieldsreply")
public class StartDocumentOnPostProcessReply implements Serializable {

    private String database;
    private String documentid;
    private String postprocess;
    private String workflow;
    private String requeststatus;
    private String errordescription;

    @JacksonXmlElementWrapper(localName = "fields", useWrapping = true)
    @JacksonXmlProperty(localName = "field")
    private ArrayList<Field> fields;

    public String getErrordescription() {
        return errordescription;
    }

    public void setErrordescription(String errordescription) {
        this.errordescription = errordescription;
    }


    public ArrayList<Field> getFields() {
        return fields;
    }

    public void setFields(ArrayList<Field> fields) {
        this.fields = fields;
    }


    public String getDatabase() {
        return database;
    }

    public void setDatabase(String database) {
        this.database = database;
    }

    public String getRequeststatus() {
        return requeststatus;
    }

    public void setRequeststatus(String requeststatus) {
        this.requeststatus = requeststatus;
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

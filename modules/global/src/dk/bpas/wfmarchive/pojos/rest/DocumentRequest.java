package dk.bpas.wfmarchive.pojos.rest;

import javax.validation.constraints.NotEmpty;
import java.io.Serializable;
import java.util.List;

public class DocumentRequest implements Serializable {

    @NotEmpty
    private String documenttype;

    private String mapping;

    @NotEmpty
    private List<DocumentField> metadata;

    public String getDocumenttype() {
        return documenttype;
    }

    public void setDocumenttype(String documenttype) {
        this.documenttype = documenttype;
    }

    public String getMapping() {
        return mapping;
    }

    public void setMapping(String mapping) {
        this.mapping = mapping;
    }

    public List<DocumentField> getMetadata() {
        return metadata;
    }

    public void setMetadata(List<DocumentField> metadata) {
        this.metadata = metadata;
    }
}

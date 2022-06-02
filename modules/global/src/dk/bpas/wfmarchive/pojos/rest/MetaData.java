package dk.bpas.wfmarchive.pojos.rest;

import javax.validation.constraints.NotEmpty;
import java.util.List;

public class MetaData {

    @NotEmpty
    private List<DocumentField> metadata;

    public List<DocumentField> getMetadata() {
        return metadata;
    }

    public void setMetadata(List<DocumentField> metadata) {
        this.metadata = metadata;
    }
}

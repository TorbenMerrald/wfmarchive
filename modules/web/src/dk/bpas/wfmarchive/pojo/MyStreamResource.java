package dk.bpas.wfmarchive.pojo;

import com.haulmont.cuba.web.gui.components.WebStreamResource;

public class MyStreamResource extends WebStreamResource {
    @Override
    protected void createResource() {
        resource = new com.vaadin.server.StreamResource(() ->
                streamSupplier.get(), fileName);

        com.vaadin.server.StreamResource vStreamResource = (com.vaadin.server.StreamResource) this.resource;

        vStreamResource.setCacheTime(cacheTime);
        vStreamResource.setBufferSize(bufferSize);
        vStreamResource.setMIMEType(mimeType);
    }
}

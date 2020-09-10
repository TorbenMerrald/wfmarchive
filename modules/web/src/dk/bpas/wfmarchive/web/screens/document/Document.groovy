package dk.bpas.wfmarchive.web.screens.document


import com.haulmont.cuba.gui.components.BrowserFrame
import com.haulmont.cuba.gui.components.StreamResource
import com.haulmont.cuba.gui.screen.Screen
import com.haulmont.cuba.gui.screen.Subscribe
import com.haulmont.cuba.gui.screen.UiController
import com.haulmont.cuba.gui.screen.UiDescriptor
import dk.bpas.wfmarchive.pojo.MyStreamResource
import dk.bpas.wfmarchive.service.MongoService

import javax.inject.Inject

@UiController("wfmarchive_Document")
@UiDescriptor("document.xml")
class Document extends Screen {

    String database
    String id

    @Inject
    MongoService mongoService
    @Inject
    BrowserFrame image

    @Subscribe
    void onAfterShow(AfterShowEvent event) {

            String tempFile = mongoService.getTempFilePathFromMongo(database, id)

            File oFile = new File(tempFile)

            // Modificeret da der var en fejl i CUBA standard
            StreamResource resource = new MyStreamResource();

            // Write to screen
            resource.setStreamSupplier() {->
                new FileInputStream(oFile)
            }

            resource.setFileName(oFile.getName())

            image.setSource(resource)

    }
}
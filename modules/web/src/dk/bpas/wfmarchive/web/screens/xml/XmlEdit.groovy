package dk.bpas.wfmarchive.web.screens.xml

import com.haulmont.cuba.core.global.DataManager
import com.haulmont.cuba.core.global.Metadata
import com.haulmont.cuba.gui.Notifications
import com.haulmont.cuba.gui.components.FileUploadField
import com.haulmont.cuba.gui.model.InstanceContainer
import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.DocumentType
import dk.bpas.wfmarchive.entity.Xml
import dk.bpas.wfmarchive.entity.XmlTags
import dk.bpas.wfmarchive.service.DatabaseService
import groovy.util.logging.Slf4j
import org.slf4j.Logger

import javax.inject.Inject

@UiController("wfmarchive_Xml.edit")
@UiDescriptor("xml-edit.xml")
@EditedEntityContainer("xmlDc")
@LoadDataBeforeShow
class XmlEdit extends StandardEditor<Xml> {
    @Inject
    FileUploadField testFile
    @Inject
    Notifications notifications
    @Inject
    Metadata metadata
    @Inject
    Logger log
    @Inject
    InstanceContainer<Xml> xmlDc
    @Inject
    DataManager dataManager

    @Inject
    DatabaseService databaseService

    public void onPopulateClick() {

        Xml xml = xmlDc.getItem()

        Node result = new XmlParser().parse(testFile.getFileContent())

        result.Documents.Document.Fields.'**'.each { field ->

            XmlTags xmlTags = metadata.create(XmlTags.class)
            xmlTags.tag = field.name()
            xmlTags.testvalue = field.text()
            xmlTags.xml = xml

            dataManager.commit(xmlTags)

            log.info("${field.name()} - ${field.text()}")
        }

    }


    @Subscribe
    void onInitEntity(InitEntityEvent<DocumentType> event) {
        event.getEntity().database = databaseService.getCurrentDatabase()
    }


}
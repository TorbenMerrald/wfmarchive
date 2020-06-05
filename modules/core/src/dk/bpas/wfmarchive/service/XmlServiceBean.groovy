package dk.bpas.wfmarchive.service

import com.haulmont.cuba.core.EntityManager
import com.haulmont.cuba.core.Persistence
import com.haulmont.cuba.core.global.Configuration
import com.haulmont.cuba.core.global.DataManager
import com.haulmont.cuba.core.global.LoadContext
import com.haulmont.cuba.core.sys.SecurityContext
import com.haulmont.cuba.security.app.TrustedClientService
import com.haulmont.cuba.security.global.UserSession
import dk.bpas.wfmarchive.core.XmlDocument
import dk.bpas.wfmarchive.core.XmlField
import dk.bpas.wfmarchive.entity.DocumentFields
import dk.bpas.wfmarchive.entity.DocumentType
import dk.bpas.wfmarchive.entity.FieldType
import dk.bpas.wfmarchive.entity.FolderPolling
import dk.bpas.wfmarchive.entity.Mapping
import dk.bpas.wfmarchive.entity.MappingFields
import dk.bpas.wfmarchive.entity.Xml
import dk.bpas.wfmarchive.entity.XmlTags
import groovy.util.logging.Slf4j
import groovy.util.slurpersupport.GPathResult
import org.bson.Document;
import org.springframework.stereotype.Service

import javax.inject.Inject
import java.nio.file.Path
import java.nio.file.Paths;

@Service(XmlService.NAME)
@Slf4j
public class XmlServiceBean implements XmlService {

/**
 *
 * @param xml Entity which describes the content of a Kofax xml file
 * @param tagName The individual tag name
 * @return true or false
 */
    @Inject
    DataManager dataManager


    @Override
    def isTagCreated(Xml xml, String tagName) {

        def xmlTagsList = dataManager.load(XmlTags.class)
                .query('select e from wfmarchive_XmlTags e where e.xml = :xml and e.tag = :tagname')
                .parameter('xml', xml)
                .parameter('tagname', tagName)
                .list()

        return xmlTagsList.size() > 0

    }


    @Override
    def getAttachmentFileFromXmlFile(File xml) {

        // Prepare the XML file for mapping
        def xmlRelease = new XmlSlurper().parse(xml)
        GPathResult result = xmlRelease.Documents.Document
        return result.File.text()

    }


}
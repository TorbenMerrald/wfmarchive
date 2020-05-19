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

        Path ParentPath = Paths.get(xml).getParent().getFileName()
        ParentPath.


        return result.File.text()

    }


    @Override
    def getMetadataFromXmlFile(FolderPolling folderPolling, File xml) {


        // Prepare the XML file for mapping
        def xmlRelease = new XmlSlurper().parse(xml)
        GPathResult result = xmlRelease.Documents.Document.Fields

        FolderPolling folderPollingInstance = dataManager.reload(folderPolling, "folderPollingDocumentFields-view")

        Document metaData = new Document()

        // Retrieve defined mappings
        Mapping mapping = folderPollingInstance.mapping

        if (mapping) {

            mapping.documenttype.documentfields.each { DocumentFields documentField ->

                MappingFields mappingFields = getMappedField(mapping, documentField)

                if (mappingFields) {
                    // Mapping was found

                    def xmlTag
                    def xmlValue

                    if (!mappingFields.fixed) {

                        xmlTag = mappingFields.xmltag.tag
                        xmlValue = result."${xmlTag}".text()

                    } else {

                        xmlValue = mappingFields.fixed

                    }


                    switch (documentField.fieldtype) {
                        case FieldType.TEXT:
                            metaData.put(documentField.name, xmlValue)
                            break
                        case FieldType.DOUBLE:
                            metaData.put(documentField.name, xmlValue.toDouble())
                            break
                        case FieldType.DATE:
                            metaData.put(documentField.name, Date.parse("yyyyMMdd", xmlValue))
                            break
                        default:
                            metaData.put(documentField.name, xmlValue)
                            break
                    }


                } else{

                    if (documentField.required) {
                        throw new RuntimeException("The required field ${documentField.name} does not have any value")
                    }

                }
            }

        } else {
            throw new RuntimeException("There are no mappings defined for this folderpolling")
        }

        return metaData

    }

    MappingFields getMappedField(Mapping mapping, DocumentFields documentField) {

        def list = dataManager.load(MappingFields.class)
                .query('select e from wfmarchive_MappingFields e where e.mapping = :mapping and e.documentfield = :documentfield')
                .view("mappingFields-view")
                .parameter('mapping', mapping)
                .parameter('documentfield', documentField)
                .list()

        if (list) {
            return list[0]
        } else {
            return null
        }

    }
}
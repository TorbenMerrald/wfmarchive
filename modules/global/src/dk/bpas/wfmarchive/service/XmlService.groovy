package dk.bpas.wfmarchive.service

import dk.bpas.wfmarchive.entity.FolderPolling
import dk.bpas.wfmarchive.entity.Xml;

public interface XmlService {
    String NAME = "wfmarchive_XmlService";

    def isTagCreated(Xml xml, String tagName)
    def getAttachmentFileFromXmlFile(File xml)
    def getMetadataFromXmlFile(FolderPolling folderPolling, File xml)
}
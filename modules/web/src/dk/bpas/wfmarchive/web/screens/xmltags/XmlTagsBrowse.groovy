package dk.bpas.wfmarchive.web.screens.xmltags

import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.XmlTags

@UiController("wfmarchive_XmlTags.browse")
@UiDescriptor("xml-tags-browse.xml")
@LookupComponent("xmlTagsesTable")
@LoadDataBeforeShow
class XmlTagsBrowse extends StandardLookup<XmlTags> {
}
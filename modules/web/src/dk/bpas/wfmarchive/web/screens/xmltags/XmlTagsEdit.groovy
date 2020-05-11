package dk.bpas.wfmarchive.web.screens.xmltags

import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.XmlTags

@UiController("wfmarchive_XmlTags.edit")
@UiDescriptor("xml-tags-edit.xml")
@EditedEntityContainer("xmlTagsDc")
@LoadDataBeforeShow
class XmlTagsEdit extends StandardEditor<XmlTags> {
}
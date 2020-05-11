package dk.bpas.wfmarchive.web.screens.xml

import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.Xml

@UiController("wfmarchive_Xml.browse")
@UiDescriptor("xml-browse.xml")
@LookupComponent("xmlsTable")
@LoadDataBeforeShow
class XmlBrowse extends StandardLookup<Xml> {
}
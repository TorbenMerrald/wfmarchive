package dk.bpas.wfmarchive.web.screens.xmltags

import com.haulmont.cuba.gui.model.CollectionLoader
import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.Xml
import dk.bpas.wfmarchive.entity.XmlTags
import org.slf4j.Logger

import javax.inject.Inject

@UiController("wfmarchive_XmlTags.browse")
@UiDescriptor("xml-tags-browse.xml")
@LookupComponent("xmlTagsesTable")
@LoadDataBeforeShow
class XmlTagsBrowse extends StandardLookup<XmlTags> {

    @Inject
    Logger log


    @Inject
    CollectionLoader<XmlTags> xmlTagsesDl

    Xml xml

    @Subscribe
    void onBeforeShow(BeforeShowEvent event) {

        xmlTagsesDl.setParameter("xml", xml)
        xmlTagsesDl.load()

    }
}
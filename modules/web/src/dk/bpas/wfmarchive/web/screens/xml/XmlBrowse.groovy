package dk.bpas.wfmarchive.web.screens.xml

import com.haulmont.cuba.gui.model.CollectionLoader
import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.Database
import dk.bpas.wfmarchive.entity.Xml
import dk.bpas.wfmarchive.service.DatabaseService

import javax.inject.Inject

@UiController("wfmarchive_Xml.browse")
@UiDescriptor("xml-browse.xml")
@LookupComponent("xmlsTable")

class XmlBrowse extends StandardLookup<Xml> {


    @Inject
    CollectionLoader<Xml> xmlsDl
    @Inject
    DatabaseService databaseService

    @Subscribe
    void onBeforeShow(BeforeShowEvent event) {

        Database database = databaseService.getCurrentDatabase()

        xmlsDl.setParameter("database", database)
        xmlsDl.load()

    }


}
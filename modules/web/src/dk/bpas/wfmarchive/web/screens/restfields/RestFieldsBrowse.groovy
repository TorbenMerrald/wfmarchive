package dk.bpas.wfmarchive.web.screens.restfields

import com.haulmont.cuba.gui.model.CollectionLoader
import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.Rest
import dk.bpas.wfmarchive.entity.RestFields
import dk.bpas.wfmarchive.entity.Xml
import dk.bpas.wfmarchive.entity.XmlTags
import org.slf4j.Logger

import javax.inject.Inject

@UiController("wfmarchive_RestFields.browse")
@UiDescriptor("rest-fields-browse.xml")
@LookupComponent("restFieldsTable")
@LoadDataBeforeShow
class RestFieldsBrowse extends StandardLookup<RestFields> {

    @Inject
    Logger log

    Rest rest

    @Inject
    CollectionLoader<RestFields> restFieldsCollectionDl

    @Subscribe
    void onBeforeShow(BeforeShowEvent event) {

        restFieldsCollectionDl.setParameter("rest", rest)
        restFieldsCollectionDl.load()

    }

}
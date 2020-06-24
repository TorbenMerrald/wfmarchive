package dk.bpas.wfmarchive.web.screens.organization

import com.haulmont.cuba.gui.model.CollectionLoader
import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.Organization
import dk.bpas.wfmarchive.service.DatabaseService

import javax.inject.Inject

@UiController("wfmarchive_Organization.browse")
@UiDescriptor("organization-browse.xml")
@LookupComponent("organizationTable")
class OrganizationBrowse extends StandardLookup<Organization> {

    @Inject
    CollectionLoader<Organization> organizationCollectionDl
    @Inject
    DatabaseService databaseService

    @Subscribe
    void onBeforeShow(BeforeShowEvent event) {

        organizationCollectionDl.setParameter("database", databaseService.getCurrentDatabase())
        organizationCollectionDl.load()

    }

}
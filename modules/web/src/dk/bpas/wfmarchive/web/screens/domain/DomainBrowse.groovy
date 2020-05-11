package dk.bpas.wfmarchive.web.screens.domain

import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.Domain

@UiController("wfmarchive_Domain.browse")
@UiDescriptor("domain-browse.xml")
@LookupComponent("domainsTable")
@LoadDataBeforeShow
class DomainBrowse extends StandardLookup<Domain> {
}
package dk.bpas.wfmarchive.web.screens.domain

import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.Domain

@UiController("wfmarchive_Domain.edit")
@UiDescriptor("domain-edit.xml")
@EditedEntityContainer("domainDc")
@LoadDataBeforeShow
class DomainEdit extends StandardEditor<Domain> {
}
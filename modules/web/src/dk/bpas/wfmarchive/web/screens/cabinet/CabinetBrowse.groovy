package dk.bpas.wfmarchive.web.screens.cabinet

import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.Cabinet

@UiController("wfmarchive_Cabinet.browse")
@UiDescriptor("cabinet-browse.xml")
@LookupComponent("cabinetsTable")
@LoadDataBeforeShow
class CabinetBrowse extends StandardLookup<Cabinet> {
}
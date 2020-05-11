package dk.bpas.wfmarchive.web.screens.mapping

import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.Mapping

@UiController("wfmarchive_Mapping.browse")
@UiDescriptor("mapping-browse.xml")
@LookupComponent("mappingsTable")
@LoadDataBeforeShow
class MappingBrowse extends StandardLookup<Mapping> {
}
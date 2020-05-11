package dk.bpas.wfmarchive.web.screens.mapping

import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.Mapping

@UiController("wfmarchive_Mapping.edit")
@UiDescriptor("mapping-edit.xml")
@EditedEntityContainer("mappingDc")
@LoadDataBeforeShow
class MappingEdit extends StandardEditor<Mapping> {
}
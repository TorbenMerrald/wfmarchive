package dk.bpas.wfmarchive.web.screens.mappingfields

import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.MappingFields

@UiController("wfmarchive_MappingFields.edit")
@UiDescriptor("mapping-fields-edit.xml")
@EditedEntityContainer("mappingFieldsDc")
@LoadDataBeforeShow
class MappingFieldsEdit extends StandardEditor<MappingFields> {
}
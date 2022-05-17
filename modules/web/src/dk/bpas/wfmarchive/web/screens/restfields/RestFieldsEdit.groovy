package dk.bpas.wfmarchive.web.screens.restfields

import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.RestFields

@UiController("wfmarchive_RestFields.edit")
@UiDescriptor("rest-fields-edit.xml")
@EditedEntityContainer("restFieldsDc")
@LoadDataBeforeShow
class RestFieldsEdit extends StandardEditor<RestFields> {
}
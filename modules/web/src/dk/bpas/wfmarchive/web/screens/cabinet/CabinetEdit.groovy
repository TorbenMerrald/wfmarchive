package dk.bpas.wfmarchive.web.screens.cabinet

import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.Cabinet

@UiController("wfmarchive_Cabinet.edit")
@UiDescriptor("cabinet-edit.xml")
@EditedEntityContainer("cabinetDc")
@LoadDataBeforeShow
class CabinetEdit extends StandardEditor<Cabinet> {
}
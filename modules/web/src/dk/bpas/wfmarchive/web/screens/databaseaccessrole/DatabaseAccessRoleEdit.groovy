package dk.bpas.wfmarchive.web.screens.databaseaccessrole

import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.DatabaseAccessRole

@UiController("wfmarchive_DatabaseAccessRole.edit")
@UiDescriptor("database-access-role-edit.xml")
@EditedEntityContainer("databaseAccessRoleDc")
@LoadDataBeforeShow
class DatabaseAccessRoleEdit extends StandardEditor<DatabaseAccessRole> {
}
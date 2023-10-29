package dk.bpas.wfmarchive.web.screens.documenttypeaccessrole

import com.haulmont.cuba.gui.screen.*
import dk.bpas.wfmarchive.entity.DocumentTypeAccessRole

@UiController("wfmarchive_DocumentTypeAccessRole.edit")
@UiDescriptor("document-type-access-role-edit.xml")
@EditedEntityContainer("documentTypeAccessRoleDc")
@LoadDataBeforeShow
class DocumentTypeAccessRoleEdit extends StandardEditor<DocumentTypeAccessRole> {
}
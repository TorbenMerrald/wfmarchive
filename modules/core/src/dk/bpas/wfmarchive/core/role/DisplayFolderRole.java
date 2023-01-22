package dk.bpas.wfmarchive.core.role;

import com.haulmont.addon.bproc.entity.UserGroup;
import com.haulmont.cuba.security.app.role.AnnotatedRoleDefinition;
import com.haulmont.cuba.security.app.role.annotation.EntityAccess;
import com.haulmont.cuba.security.app.role.annotation.EntityAttributeAccess;
import com.haulmont.cuba.security.app.role.annotation.Role;
import com.haulmont.cuba.security.app.role.annotation.ScreenAccess;
import com.haulmont.cuba.security.entity.*;
import com.haulmont.cuba.security.role.*;
import dk.bpas.wfmarchive.entity.*;

@Role(name = DisplayFolderRole.NAME, description = "Just display the folder content", isDefault = true)
public class DisplayFolderRole extends AnnotatedRoleDefinition {
    public final static String NAME = "DisplayFolder";

    @ScreenAccess(screenIds = {"application-wfmarchive", "wfmarchive_Foldertypedisplay.browse", "help", "aboutWindow", "settings", "wfmarchive_Documents", "wfmarchive_FolderKeysUser.browse", "sec$User.edit", "sec$User.lookup", "sec$User.copySettings", "sec$User.changePassword", "sec$User.resetPasswords", "sec$User.newPasswords", "sec$UserSubstitution.edit", "sec$SessionAttribute.edit", "sec$ScreenHistory.browse", "sec$Role.lookup", "sec$Role.edit", "sec$Group.lookup", "sec$Group.edit", "sec$Constraint.edit", "userGroupUser.lookup", "wfmarchive_FolderKeysNoOrg.browse", "wfmarchive_Document", "wfmarchive_FieldinfoScreen", "wfmarchive_Archive", "wfmarchive_Doc", "wfmarchive_Docs", "wfmarchive_WorkflowstatusScreen", "wfmarchive_SenddocumentScreen"})
    @Override
    public ScreenPermissionsContainer screenPermissions() {
        return super.screenPermissions();
    }

    @EntityAccess(entityClass = FilterEntity.class, operations = EntityOp.READ)
    @EntityAccess(entityClass = UserSetting.class, operations = {EntityOp.CREATE, EntityOp.UPDATE, EntityOp.READ, EntityOp.DELETE})
    @EntityAccess(entityClass = ExtUser.class, operations = EntityOp.READ)
    @EntityAccess(entityClass = Organization.class, operations = EntityOp.READ)
    @EntityAccess(entityClass = Foldertype.class, operations = EntityOp.READ)
    @EntityAccess(entityClass = FolderTypeFields.class, operations = EntityOp.READ)
    @EntityAccess(entityClass = FolderKeys.class, operations = EntityOp.READ)
    @EntityAccess(entityClass = DocumentType.class, operations = EntityOp.READ)
    @EntityAccess(entityClass = DocumentFields.class, operations = EntityOp.READ)
    @EntityAccess(entityClass = Database.class, operations = EntityOp.READ)
    @Override
    public EntityPermissionsContainer entityPermissions() {
        return super.entityPermissions();
    }

    @EntityAttributeAccess(entityClass = FilterEntity.class, view = "*")
    @EntityAttributeAccess(entityClass = UserSetting.class, modify = "*")
    @EntityAttributeAccess(entityClass = ExtUser.class, view = "*")
    @EntityAttributeAccess(entityClass = UserSessionEntity.class, view = "*")
    @EntityAttributeAccess(entityClass = UserRole.class, view = "*")
    @EntityAttributeAccess(entityClass = UserGroup.class, view = "*")
    @EntityAttributeAccess(entityClass = User.class, view = "*")
    @EntityAttributeAccess(entityClass = FolderPolling.class, view = "*")
    @EntityAttributeAccess(entityClass = MappingFields.class, view = "*")
    @EntityAttributeAccess(entityClass = Mapping.class, view = "*")
    @EntityAttributeAccess(entityClass = XmlTags.class, view = "*")
    @EntityAttributeAccess(entityClass = Xml.class, view = "*")
    @EntityAttributeAccess(entityClass = Organization.class, view = "*")
    @EntityAttributeAccess(entityClass = Foldertype.class, view = "*")
    @EntityAttributeAccess(entityClass = FolderTypeFields.class, view = "*")
    @EntityAttributeAccess(entityClass = FolderKeys.class, view = "*")
    @EntityAttributeAccess(entityClass = DocumentType.class, view = "*")
    @EntityAttributeAccess(entityClass = DocumentFields.class, view = "*")
    @EntityAttributeAccess(entityClass = Database.class, view = "*")
    @Override
    public EntityAttributePermissionsContainer entityAttributePermissions() {
        return super.entityAttributePermissions();
    }

    @Override
    public SpecificPermissionsContainer specificPermissions() {
        return super.specificPermissions();
    }

    @Override
    public ScreenComponentPermissionsContainer screenComponentPermissions() {
        return super.screenComponentPermissions();
    }
}

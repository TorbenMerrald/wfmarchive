package dk.bpas.wfmarchive.core.role;

import com.haulmont.cuba.core.entity.FileDescriptor;
import com.haulmont.cuba.core.entity.SendingAttachment;
import com.haulmont.cuba.security.app.role.AnnotatedRoleDefinition;
import com.haulmont.cuba.security.app.role.annotation.Role;
import com.haulmont.cuba.security.app.role.annotation.*;
import com.haulmont.cuba.security.entity.*;
import com.haulmont.cuba.security.role.*;
import dk.bpas.wfmarchive.entity.*;

@Role(name = LocalAdministratorRole.NAME, description = "A local administrator can create and modify local users in a specific tenant")
public class LocalAdministratorRole extends AnnotatedRoleDefinition {
    public final static String NAME = "LocalAdministrator";

    @ScreenAccess(screenIds = {"application-wfmarchive", "wfmarchive_Foldertypedisplay.browse", "administration", "sec$User.browse", "sec$Role.lookup", "sec$User.changePassword", "sec$User.copySettings", "sec$User.edit", "sec$User.lookup", "sec$User.newPasswords", "sec$User.resetPasswords", "help", "settings", "aboutWindow", "wfmarchive_Documents", "wfmarchive_FolderKeysNoOrg.browse", "wfmarchive_FolderKeysUser.browse", "wfmarchive_FieldinfoScreen", "wfmarchive_DatabaseAccessRole.browse", "wfmarchive_Archive", "wfmarchive_Docs", "sec$Role.edit", "saveFilter", "wfmarchive_DocumentsForDeletion.browse", "wfmarchive_DeletionLog.browse", "wfmarchive_CommentsScreen", "bproc_JobData.browse", "wfmarchive_DeletionLog.edit", "wfmarchive_DocumentsForDeletion.edit", "wfmarchive_Docstodb2", "wfmarchive_Markmongofromdb2"})
    @Override
    public ScreenPermissionsContainer screenPermissions() {
        return super.screenPermissions();
    }

    @EntityAccess(entityClass = DocumentsForDeletion.class, operations = EntityOp.READ)
    @EntityAccess(entityClass = DeletionLog.class, operations = EntityOp.READ)
    @EntityAccess(entityClass = FileDescriptor.class, operations = {EntityOp.CREATE, EntityOp.UPDATE, EntityOp.READ, EntityOp.DELETE})
    @EntityAccess(entityClass = SendingAttachment.class, operations = {EntityOp.CREATE, EntityOp.UPDATE, EntityOp.READ, EntityOp.DELETE})
    @EntityAccess(entityClass = Organization.class, operations = EntityOp.READ)
    @EntityAccess(entityClass = Foldertype.class, operations = EntityOp.READ)
    @EntityAccess(entityClass = FolderKeys.class, operations = EntityOp.READ)
    @EntityAccess(entityClass = ExtUser.class, operations = {EntityOp.CREATE, EntityOp.UPDATE, EntityOp.READ, EntityOp.DELETE})
    @EntityAccess(entityClass = DocumentType.class, operations = EntityOp.READ)
    @EntityAccess(entityClass = DocumentFields.class, operations = EntityOp.READ)
    @EntityAccess(entityClass = Database.class, operations = {EntityOp.READ, EntityOp.UPDATE})
    @EntityAccess(entityName = "sec$GroupCondition", operations = EntityOp.READ)
    @EntityAccess(entityClass = GroupHierarchy.class, operations = EntityOp.READ)
    @EntityAccess(entityClass = FilterEntity.class, operations = {EntityOp.CREATE, EntityOp.UPDATE, EntityOp.READ, EntityOp.DELETE})
    @EntityAccess(entityClass = UserSetting.class, operations = {EntityOp.CREATE, EntityOp.UPDATE, EntityOp.READ, EntityOp.DELETE})
    @EntityAccess(entityClass = DatabaseAccessRole.class, operations = {EntityOp.CREATE, EntityOp.UPDATE, EntityOp.READ, EntityOp.DELETE})
    @EntityAccess(entityClass = UserDatabase.class, operations = {EntityOp.CREATE, EntityOp.UPDATE, EntityOp.READ, EntityOp.DELETE})
    @EntityAccess(entityClass = com.haulmont.cuba.security.entity.Role.class, operations = EntityOp.READ)
    @EntityAccess(entityClass = UserRole.class, operations = {EntityOp.CREATE, EntityOp.UPDATE, EntityOp.READ, EntityOp.DELETE})
    @EntityAccess(entityClass = User.class, operations = {EntityOp.CREATE, EntityOp.UPDATE, EntityOp.READ, EntityOp.DELETE})
    @EntityAccess(entityClass = Group.class, operations = EntityOp.READ)
    @Override
    public EntityPermissionsContainer entityPermissions() {
        return super.entityPermissions();
    }

    @EntityAttributeAccess(entityClass = DocumentsForDeletion.class, view = "*")
    @EntityAttributeAccess(entityClass = DeletionLog.class, view = "*")
    @EntityAttributeAccess(entityClass = FileDescriptor.class, modify = "*")
    @EntityAttributeAccess(entityClass = SendingAttachment.class, modify = "*")
    @EntityAttributeAccess(entityClass = Organization.class, view = "*")
    @EntityAttributeAccess(entityClass = Foldertype.class, view = "*")
    @EntityAttributeAccess(entityClass = FolderKeys.class, view = "*")
    @EntityAttributeAccess(entityClass = ExtUser.class, modify = "*")
    @EntityAttributeAccess(entityClass = DocumentType.class, view = "*")
    @EntityAttributeAccess(entityClass = DocumentFields.class, view = "*")
    @EntityAttributeAccess(entityClass = Database.class, modify = "userdatabases", view = "*")
    @EntityAttributeAccess(entityName = "sec$GroupCondition", modify = "*")
    @EntityAttributeAccess(entityClass = GroupHierarchy.class, modify = "*")
    @EntityAttributeAccess(entityClass = FilterEntity.class, modify = "*")
    @EntityAttributeAccess(entityClass = UserSetting.class, modify = "*")
    @EntityAttributeAccess(entityClass = DatabaseAccessRole.class, modify = "*")
    @EntityAttributeAccess(entityClass = UserDatabase.class, modify = "*")
    @EntityAttributeAccess(entityClass = com.haulmont.cuba.security.entity.Role.class, modify = "*")
    @EntityAttributeAccess(entityClass = UserRole.class, modify = "*")
    @EntityAttributeAccess(entityClass = User.class, modify = "*", view = {"position", "timeZone", "timeZoneAuto", "substitutions", "ipMask", "group", "groupNames"})
    @EntityAttributeAccess(entityClass = Group.class, modify = "*")
    @Override
    public EntityAttributePermissionsContainer entityAttributePermissions() {
        return super.entityAttributePermissions();
    }

    @Override
    public ScreenComponentPermissionsContainer screenComponentPermissions() {
        return super.screenComponentPermissions();
    }

    @SpecificAccess(permissions = {"cuba.gui.filter.customConditions", "cuba.gui.filter.edit", "document.isDeleteDocuments", "folder.isAllowFolderBrowse"})
    @Override
    public SpecificPermissionsContainer specificPermissions() {
        return super.specificPermissions();
    }
}

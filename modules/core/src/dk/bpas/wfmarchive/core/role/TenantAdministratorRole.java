package dk.bpas.wfmarchive.core.role;

import com.haulmont.cuba.security.app.role.AnnotatedRoleDefinition;
import com.haulmont.cuba.security.app.role.annotation.*;
import com.haulmont.cuba.security.entity.EntityOp;
import com.haulmont.cuba.security.entity.Group;
import com.haulmont.cuba.security.entity.User;
import com.haulmont.cuba.security.entity.UserRole;
import com.haulmont.cuba.security.role.*;
import dk.bpas.wfmarchive.entity.*;

@Role(name = TenantAdministratorRole.NAME, description = "A tenant administrator can create users and modify the tenant configuration")
public class TenantAdministratorRole extends AnnotatedRoleDefinition {
    public final static String NAME = "TenantAdministrator";

    @ScreenAccess(screenIds = {"application-wfmarchive", "wfmarchive_Foldertypedisplay.browse", "configuration", "wfmarchive_Database.browse", "wfmarchive_Organization.browse", "wfmarchive_DocumentType.browse", "wfmarchive_Foldertype.browse", "wfmarchive_Xml.browse", "wfmarchive_Mapping.browse", "wfmarchive_FolderPolling.browse", "administration", "sec$User.browse", "sec$Group.browse", "sec$Role.browse", "sec$Group.edit", "sec$Group.lookup", "sec$Role.lookup", "sec$User.changePassword", "sec$User.copySettings", "sec$User.edit", "sec$User.lookup", "sec$User.newPasswords", "sec$User.resetPasswords", "sec$UserSubstitution.edit", "serverLog", "wfmarchive_ActivityInstanceData.browse", "bproc", "help", "settings", "aboutWindow", "wfmarchive_Documents", "wfmarchive_FolderKeysNoOrg.browse", "wfmarchive_FolderKeysUser.browse", "wfmarchive_Database.edit", "wfmarchive_ArchivingEvents.browse", "wfmarchive_ArchivingEvents.edit", "wfmarchive_CommentsScreen", "wfmarchive_FolderPolling.edit", "wfmarchive_Foldertype.edit", "wfmarchive_FolderTypeFields.edit", "wfmarchive_Mapping.edit", "wfmarchive_MappingFields.edit", "wfmarchive_Organization.edit", "wfmarchive_Workflows.edit", "wfmarchive_XmlTags.edit", "wfmarchive_XmlTags.browse", "wfmarchive_Xml.edit", "wfmarchive_FieldinfoScreen", "wfmarchive_DocumentType.edit", "wfmarchive_DocumentFields.edit", "wfmarchive_DocumentFields.browse", "wfmarchive_DocumentAllFields.browse", "wfmarchive_Document", "wfmarchive_Workflows.browse", "wfmarchive_DatabaseAccessRole.browse", "wfmarchive_DatabaseAccessRole.edit", "wfmarchive_Rest.browse", "wfmarchive_RestMapping.browse", "tenant-management"})
    @Override
    public ScreenPermissionsContainer screenPermissions() {
        return super.screenPermissions();
    }

    @EntityAccess(entityClass = RestMappingFields.class, operations = {EntityOp.CREATE, EntityOp.UPDATE, EntityOp.READ, EntityOp.DELETE})
    @EntityAccess(entityClass = RestMapping.class, operations = {EntityOp.CREATE, EntityOp.UPDATE, EntityOp.READ, EntityOp.DELETE})
    @EntityAccess(entityClass = RestFields.class, operations = {EntityOp.CREATE, EntityOp.UPDATE, EntityOp.READ, EntityOp.DELETE})
    @EntityAccess(entityClass = Rest.class, operations = {EntityOp.CREATE, EntityOp.UPDATE, EntityOp.READ, EntityOp.DELETE})
    @EntityAccess(entityClass = DatabaseAccessRole.class, operations = {EntityOp.CREATE, EntityOp.UPDATE, EntityOp.READ, EntityOp.DELETE})
    @EntityAccess(entityClass = ArchivingEvents.class, operations = {EntityOp.CREATE, EntityOp.UPDATE, EntityOp.READ, EntityOp.DELETE})
    @EntityAccess(entityClass = XmlTags.class, operations = {EntityOp.CREATE, EntityOp.UPDATE, EntityOp.READ, EntityOp.DELETE})
    @EntityAccess(entityClass = Xml.class, operations = {EntityOp.CREATE, EntityOp.UPDATE, EntityOp.READ, EntityOp.DELETE})
    @EntityAccess(entityClass = Workflows.class, operations = {EntityOp.CREATE, EntityOp.UPDATE, EntityOp.READ, EntityOp.DELETE})
    @EntityAccess(entityClass = MappingFields.class, operations = {EntityOp.CREATE, EntityOp.UPDATE, EntityOp.READ, EntityOp.DELETE})
    @EntityAccess(entityClass = Mapping.class, operations = {EntityOp.CREATE, EntityOp.UPDATE, EntityOp.READ, EntityOp.DELETE})
    @EntityAccess(entityClass = DocumentFields.class, operations = {EntityOp.CREATE, EntityOp.UPDATE, EntityOp.READ, EntityOp.DELETE})
    @EntityAccess(entityClass = Foldertype.class, operations = {EntityOp.CREATE, EntityOp.UPDATE, EntityOp.READ, EntityOp.DELETE})
    @EntityAccess(entityClass = FolderTypeFields.class, operations = {EntityOp.CREATE, EntityOp.UPDATE, EntityOp.READ, EntityOp.DELETE})
    @EntityAccess(entityClass = FolderPolling.class, operations = {EntityOp.CREATE, EntityOp.UPDATE, EntityOp.READ, EntityOp.DELETE})
    @EntityAccess(entityClass = FolderKeys.class, operations = {EntityOp.CREATE, EntityOp.UPDATE, EntityOp.READ, EntityOp.DELETE})
    @EntityAccess(entityClass = DocumentType.class, operations = {EntityOp.CREATE, EntityOp.UPDATE, EntityOp.READ, EntityOp.DELETE})
    @EntityAccess(entityClass = Organization.class, operations = {EntityOp.CREATE, EntityOp.UPDATE, EntityOp.READ, EntityOp.DELETE})
    @EntityAccess(entityClass = Database.class, operations = {EntityOp.CREATE, EntityOp.UPDATE, EntityOp.READ, EntityOp.DELETE})
    @EntityAccess(entityClass = UserDatabase.class, operations = {EntityOp.CREATE, EntityOp.UPDATE, EntityOp.READ, EntityOp.DELETE})
    @EntityAccess(entityClass = ExtUser.class, operations = {EntityOp.CREATE, EntityOp.UPDATE, EntityOp.READ, EntityOp.DELETE})
    @EntityAccess(entityClass = com.haulmont.cuba.security.entity.Role.class, operations = EntityOp.READ)
    @EntityAccess(entityClass = UserRole.class, operations = {EntityOp.CREATE, EntityOp.UPDATE, EntityOp.READ, EntityOp.DELETE})
    @EntityAccess(entityClass = User.class, operations = {EntityOp.CREATE, EntityOp.UPDATE, EntityOp.READ, EntityOp.DELETE})
    @EntityAccess(entityClass = Group.class, operations = {EntityOp.CREATE, EntityOp.UPDATE, EntityOp.READ, EntityOp.DELETE})
    @Override
    public EntityPermissionsContainer entityPermissions() {
        return super.entityPermissions();
    }

    @EntityAttributeAccess(entityClass = RestMappingFields.class, modify = "*")
    @EntityAttributeAccess(entityClass = RestMapping.class, modify = "*")
    @EntityAttributeAccess(entityClass = RestFields.class, modify = "*")
    @EntityAttributeAccess(entityClass = Rest.class, modify = "*")
    @EntityAttributeAccess(entityClass = DatabaseAccessRole.class, modify = "*")
    @EntityAttributeAccess(entityClass = ArchivingEvents.class, modify = "*")
    @EntityAttributeAccess(entityClass = XmlTags.class, modify = "*")
    @EntityAttributeAccess(entityClass = Xml.class, modify = "*")
    @EntityAttributeAccess(entityClass = Workflows.class, modify = "*")
    @EntityAttributeAccess(entityClass = MappingFields.class, modify = "*")
    @EntityAttributeAccess(entityClass = Mapping.class, modify = "*")
    @EntityAttributeAccess(entityClass = DocumentFields.class, modify = "*")
    @EntityAttributeAccess(entityClass = Foldertype.class, modify = "*")
    @EntityAttributeAccess(entityClass = FolderTypeFields.class, modify = "*")
    @EntityAttributeAccess(entityClass = FolderPolling.class, modify = "*")
    @EntityAttributeAccess(entityClass = FolderKeys.class, modify = "*")
    @EntityAttributeAccess(entityClass = DocumentType.class, modify = "*")
    @EntityAttributeAccess(entityClass = Organization.class, modify = "*")
    @EntityAttributeAccess(entityClass = Database.class, modify = "*")
    @EntityAttributeAccess(entityClass = UserDatabase.class, modify = "*")
    @EntityAttributeAccess(entityClass = ExtUser.class, modify = "*")
    @EntityAttributeAccess(entityClass = com.haulmont.cuba.security.entity.Role.class, view = "*")
    @EntityAttributeAccess(entityClass = UserRole.class, modify = "*")
    @EntityAttributeAccess(entityClass = User.class, modify = "*")
    @EntityAttributeAccess(entityClass = Group.class, modify = "*")
    @Override
    public EntityAttributePermissionsContainer entityAttributePermissions() {
        return super.entityAttributePermissions();
    }

    @Override
    public ScreenComponentPermissionsContainer screenComponentPermissions() {
        return super.screenComponentPermissions();
    }

    @SpecificAccess(permissions = "document.isStartDocumentOnWorkflow")
    @Override
    public SpecificPermissionsContainer specificPermissions() {
        return super.specificPermissions();
    }
}

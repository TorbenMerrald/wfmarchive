package dk.bpas.wfmarchive.core.role;

import com.haulmont.addon.bproc.entity.UserGroup;
import com.haulmont.cuba.security.app.role.AnnotatedRoleDefinition;
import com.haulmont.cuba.security.app.role.annotation.EntityAccess;
import com.haulmont.cuba.security.app.role.annotation.EntityAttributeAccess;
import com.haulmont.cuba.security.app.role.annotation.Role;
import com.haulmont.cuba.security.app.role.annotation.ScreenAccess;
import com.haulmont.cuba.security.entity.*;
import com.haulmont.cuba.security.role.EntityAttributePermissionsContainer;
import com.haulmont.cuba.security.role.EntityPermissionsContainer;
import com.haulmont.cuba.security.role.ScreenPermissionsContainer;
import dk.bpas.wfmarchive.entity.*;

@Role(name = SuperuserRole.NAME, description = "Superusers who needs to be able to configure settings")
public class SuperuserRole extends AnnotatedRoleDefinition {
    public final static String NAME = "Superuser";

    @ScreenAccess(screenIds = {"application-wfmarchive", "configuration", "wfmarchive_Foldertypedisplay.browse", "wfmarchive_Database.browse", "wfmarchive_Organization.browse", "wfmarchive_DocumentType.browse", "wfmarchive_Foldertype.browse", "wfmarchive_Xml.browse", "wfmarchive_Mapping.browse", "wfmarchive_FolderPolling.browse", "help", "aboutWindow", "settings", "wfmarchive_ArchivingEvents.browse", "wfmarchive_ArchivingEvents.edit", "wfmarchive_Database.edit", "wfmarchive_DocumentAllFields.browse", "wfmarchive_DocumentFields.browse", "wfmarchive_DocumentFields.edit", "wfmarchive_Documents", "wfmarchive_DocumentType.edit", "wfmarchive_FolderKeysUser.browse", "wfmarchive_FolderPolling.edit", "wfmarchive_Foldertype.edit", "wfmarchive_FolderTypeFields.edit", "wfmarchive_Mapping.edit", "wfmarchive_MappingFields.edit", "wfmarchive_Organization.edit", "wfmarchive_Xml.edit", "wfmarchive_XmlTags.browse", "wfmarchive_XmlTags.edit", "sec$User.browse", "administration", "serverLog", "sec$Role.lookup", "sec$User.changePassword", "sec$User.copySettings", "sec$User.edit", "sec$User.lookup", "sec$User.newPasswords", "sec$User.resetPasswords", "sec$UserSubstitution.edit", "userGroupUser.lookup"})
    @Override
    public ScreenPermissionsContainer screenPermissions() {
        return super.screenPermissions();
    }

    @EntityAccess(entityClass = com.haulmont.cuba.security.entity.Role.class, operations = EntityOp.READ)
    @EntityAccess(entityClass = UserSubstitution.class, operations = {EntityOp.CREATE, EntityOp.READ, EntityOp.UPDATE})
    @EntityAccess(entityClass = UserSetting.class, operations = {EntityOp.CREATE, EntityOp.READ, EntityOp.UPDATE})
    @EntityAccess(entityClass = UserSessionEntity.class, operations = {EntityOp.CREATE, EntityOp.READ, EntityOp.UPDATE})
    @EntityAccess(entityClass = UserRole.class, operations = {EntityOp.CREATE, EntityOp.READ, EntityOp.UPDATE})
    @EntityAccess(entityClass = UserGroup.class, operations = {EntityOp.READ, EntityOp.CREATE, EntityOp.UPDATE})
    @EntityAccess(entityClass = User.class, operations = {EntityOp.CREATE, EntityOp.UPDATE, EntityOp.READ})
    @EntityAccess(entityClass = XmlTags.class, operations = EntityOp.READ)
    @EntityAccess(entityClass = Xml.class, operations = EntityOp.READ)
    @EntityAccess(entityClass = Organization.class, operations = EntityOp.READ)
    @EntityAccess(entityClass = MappingFields.class, operations = EntityOp.READ)
    @EntityAccess(entityClass = Mapping.class, operations = EntityOp.READ)
    @EntityAccess(entityClass = Foldertype.class, operations = EntityOp.READ)
    @EntityAccess(entityClass = FolderTypeFields.class, operations = EntityOp.READ)
    @EntityAccess(entityClass = FolderPolling.class, operations = EntityOp.READ)
    @EntityAccess(entityClass = FolderKeys.class, operations = EntityOp.READ)
    @EntityAccess(entityClass = DocumentType.class, operations = EntityOp.READ)
    @EntityAccess(entityClass = ActivityInstanceData.class, operations = EntityOp.READ)
    @EntityAccess(entityClass = ArchivingEvents.class, operations = EntityOp.READ)
    @EntityAccess(entityClass = DocumentFields.class, operations = EntityOp.READ)
    @EntityAccess(entityClass = Database.class, operations = EntityOp.READ)
    @Override
    public EntityPermissionsContainer entityPermissions() {
        return super.entityPermissions();
    }

    @EntityAttributeAccess(entityClass = com.haulmont.cuba.security.entity.Role.class, view = "*")
    @EntityAttributeAccess(entityClass = UserSubstitution.class, modify = "*")
    @EntityAttributeAccess(entityClass = UserSetting.class, modify = "*")
    @EntityAttributeAccess(entityClass = UserSessionEntity.class, view = "*")
    @EntityAttributeAccess(entityClass = UserRole.class, modify = "*")
    @EntityAttributeAccess(entityClass = UserGroup.class, modify = "*")
    @EntityAttributeAccess(entityClass = User.class, modify = "*")
    @EntityAttributeAccess(entityClass = XmlTags.class, view = "*")
    @EntityAttributeAccess(entityClass = Xml.class, view = "*")
    @EntityAttributeAccess(entityClass = Organization.class, view = "*")
    @EntityAttributeAccess(entityClass = MappingFields.class, view = "*")
    @EntityAttributeAccess(entityClass = Mapping.class, view = "*")
    @EntityAttributeAccess(entityClass = Foldertype.class, view = "*")
    @EntityAttributeAccess(entityClass = FolderTypeFields.class, view = "*")
    @EntityAttributeAccess(entityClass = FolderPolling.class, view = "*")
    @EntityAttributeAccess(entityClass = FolderKeys.class, view = "*")
    @EntityAttributeAccess(entityClass = DocumentType.class, view = "*")
    @EntityAttributeAccess(entityClass = ActivityInstanceData.class, view = "*")
    @EntityAttributeAccess(entityClass = ArchivingEvents.class, view = "*")
    @EntityAttributeAccess(entityClass = DocumentFields.class, view = "*")
    @EntityAttributeAccess(entityClass = Database.class, view = "*")
    @Override
    public EntityAttributePermissionsContainer entityAttributePermissions() {
        return super.entityAttributePermissions();
    }
}

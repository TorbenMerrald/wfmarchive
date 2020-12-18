package dk.bpas.wfmarchive.core.role;

import com.haulmont.cuba.security.app.role.AnnotatedRoleDefinition;
import com.haulmont.cuba.security.app.role.annotation.*;
import com.haulmont.cuba.security.entity.EntityOp;
import com.haulmont.cuba.security.entity.Group;
import com.haulmont.cuba.security.entity.User;
import com.haulmont.cuba.security.entity.UserRole;
import com.haulmont.cuba.security.role.*;
import dk.bpas.wfmarchive.entity.ExtUser;
import dk.bpas.wfmarchive.entity.UserDatabase;

@Role(name = CustomerAdministratorRole.NAME, description = "A customer administrator can create users")
public class CustomerAdministratorRole extends AnnotatedRoleDefinition {
    public final static String NAME = "CustomerAdministrator";

    @ScreenAccess(screenIds = {"application-wfmarchive", "wfmarchive_Foldertypedisplay.browse", "configuration", "wfmarchive_Database.browse", "wfmarchive_Organization.browse", "wfmarchive_DocumentType.browse", "wfmarchive_Foldertype.browse", "wfmarchive_Xml.browse", "wfmarchive_Mapping.browse", "wfmarchive_FolderPolling.browse", "administration", "sec$User.browse", "sec$Group.browse", "sec$Role.browse", "sec$Group.edit", "sec$Group.lookup", "sec$Role.lookup", "sec$User.changePassword", "sec$User.copySettings", "sec$User.edit", "sec$User.lookup", "sec$User.newPasswords", "sec$User.resetPasswords", "sec$UserSubstitution.edit", "serverLog", "wfmarchive_ActivityInstanceData.browse", "bproc", "help", "settings", "aboutWindow", "wfmarchive_Documents", "wfmarchive_FolderKeysNoOrg.browse", "wfmarchive_FolderKeysUser.browse"})
    @Override
    public ScreenPermissionsContainer screenPermissions() {
        return super.screenPermissions();
    }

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

package dk.bpas.wfmarchive.core.role;

import com.haulmont.addon.sdbmt.entity.Tenant;
import com.haulmont.cuba.security.app.role.AnnotatedRoleDefinition;
import com.haulmont.cuba.security.app.role.annotation.EntityAccess;
import com.haulmont.cuba.security.app.role.annotation.EntityAttributeAccess;
import com.haulmont.cuba.security.app.role.annotation.Role;
import com.haulmont.cuba.security.app.role.annotation.ScreenAccess;
import com.haulmont.cuba.security.entity.EntityOp;
import com.haulmont.cuba.security.role.*;
import dk.bpas.wfmarchive.entity.*;

@Role(name = AnonymousRole.NAME, description = "Use for anonymous display of documents in folders")
public class AnonymousRole extends AnnotatedRoleDefinition {
    public final static String NAME = "Anonymous";

    @ScreenAccess(screenIds = {"wfmarchive_Documents", "wfmarchive_RestorepasswordScreen", "wfmarchive_Document", "wfmarchive_FieldinfoScreen", "wfmarchive_Archive", "wfmarchive_Docs", "wfmarchive_Doc", "wfmarchive_WorkflowstatusScreen", "wfmarchive_SenddocumentScreen"})
    @Override
    public ScreenPermissionsContainer screenPermissions() {
        return super.screenPermissions();
    }

    @Override
    public SpecificPermissionsContainer specificPermissions() {
        return super.specificPermissions();
    }

    @EntityAccess(entityClass = Tenant.class, operations = EntityOp.READ)
    @EntityAccess(entityClass = ExtUser.class, operations = EntityOp.READ)
    @EntityAccess(entityClass = Organization.class, operations = EntityOp.READ)
    @EntityAccess(entityClass = FolderTypeFields.class, operations = EntityOp.READ)
    @EntityAccess(entityClass = DocumentType.class, operations = EntityOp.READ)
    @EntityAccess(entityClass = DocumentFields.class, operations = EntityOp.READ)
    @EntityAccess(entityClass = Database.class, operations = EntityOp.READ)
    @EntityAccess(entityClass = Foldertype.class, operations = EntityOp.READ)
    @EntityAccess(entityClass = FolderKeys.class, operations = EntityOp.READ)
    @Override
    public EntityPermissionsContainer entityPermissions() {
        return super.entityPermissions();
    }

    @EntityAttributeAccess(entityClass = Tenant.class, view = "*")
    @EntityAttributeAccess(entityClass = ExtUser.class, view = "*")
    @EntityAttributeAccess(entityClass = Organization.class, view = "*")
    @EntityAttributeAccess(entityClass = FolderTypeFields.class, view = "*")
    @EntityAttributeAccess(entityClass = DocumentType.class, view = "*")
    @EntityAttributeAccess(entityClass = DocumentFields.class, view = "*")
    @EntityAttributeAccess(entityClass = Database.class, view = "*")
    @EntityAttributeAccess(entityClass = Foldertype.class, view = "*")
    @EntityAttributeAccess(entityClass = FolderKeys.class, view = "*")
    @Override
    public EntityAttributePermissionsContainer entityAttributePermissions() {
        return super.entityAttributePermissions();
    }

    @Override
    public ScreenComponentPermissionsContainer screenComponentPermissions() {
        return super.screenComponentPermissions();
    }
}

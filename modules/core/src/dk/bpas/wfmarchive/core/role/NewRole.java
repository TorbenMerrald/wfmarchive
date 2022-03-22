package dk.bpas.wfmarchive.core.role;

import com.haulmont.cuba.security.app.role.AnnotatedRoleDefinition;
import com.haulmont.cuba.security.app.role.annotation.Role;
import com.haulmont.cuba.security.app.role.annotation.ScreenAccess;
import com.haulmont.cuba.security.role.ScreenPermissionsContainer;

@Role(name = NewRole.NAME, description = "Testing a new role")
public class NewRole extends AnnotatedRoleDefinition {
    public final static String NAME = "NewRole";

    @ScreenAccess(screenIds = {"administration", "globaladmin"})
    @Override
    public ScreenPermissionsContainer screenPermissions() {
        return super.screenPermissions();
    }
}

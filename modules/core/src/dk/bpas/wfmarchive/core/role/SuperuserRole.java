package dk.bpas.wfmarchive.core.role;

import com.haulmont.cuba.security.app.role.AnnotatedRoleDefinition;
import com.haulmont.cuba.security.app.role.annotation.Role;
import com.haulmont.cuba.security.app.role.annotation.ScreenAccess;
import com.haulmont.cuba.security.role.ScreenPermissionsContainer;

@Role(name = SuperuserRole.NAME, description = "Superusers who needs to be able to configure settings")
public class SuperuserRole extends AnnotatedRoleDefinition {
    public final static String NAME = "Superuser";

    @ScreenAccess(screenIds = {"application-wfmarchive", "configuration", "wfmarchive_Foldertypedisplay.browse", "wfmarchive_Database.browse", "wfmarchive_Organization.browse", "wfmarchive_DocumentType.browse", "wfmarchive_Foldertype.browse", "wfmarchive_Xml.browse", "wfmarchive_Mapping.browse", "wfmarchive_FolderPolling.browse", "help", "aboutWindow", "settings"})
    @Override
    public ScreenPermissionsContainer screenPermissions() {
        return super.screenPermissions();
    }
}

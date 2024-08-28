package dk.bpas.wfmarchive.service

import com.haulmont.cuba.security.entity.Role

public interface ApplicationRolesService {
    String NAME = "wfmarchive_ApplicationRolesService";

    Role getApplicationRole(String roleName)

}
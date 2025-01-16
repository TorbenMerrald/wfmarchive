package dk.bpas.wfmarchive.service;

import com.haulmont.addon.sdbmt.entity.Tenant;
import dk.bpas.wfmarchive.entity.Database;

public interface KeycloakUserService {
    String NAME = "wfmarchive_UserService";

    public void syncUserToCuba(KeycloakService.KeycloakUser keycloakUser, Tenant tenant, Database database);

    public void deleteCubaUser(String keycloakId);
}
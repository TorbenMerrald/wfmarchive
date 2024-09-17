package dk.bpas.wfmarchive.service;

import com.haulmont.cuba.core.global.Configuration;
import com.haulmont.cuba.core.global.DataManager;
import com.haulmont.cuba.security.entity.User;
import com.haulmont.cuba.security.role.RolesService;
import dk.bpas.wfmarchive.config.KeycloakConfig;
import dk.bpas.wfmarchive.entity.ExtUser;
import org.slf4j.Logger;
import org.springframework.stereotype.Service;

import javax.inject.Inject;

@Service(KeycloakRegistrationService.NAME)
public class KeycloakRegistrationServiceBean implements KeycloakRegistrationService {

    @Inject
    private Configuration configuration;
    @Inject
    private DataManager dataManager;
    @Inject
    private RolesService rolesService;
    @Inject
    private KeycloakConfig keycloakConfig;

    @Inject
    private Logger log;

    @Inject
    private ApplicationRolesService applicationRolesService;

    @Override
    public User findKeycloakUser(KeycloakService.KeycloakAccessData userData) {
        String keycloakId = userData.getSub();

        return dataManager.load(ExtUser.class)
                .query("select u from wfmarchive_ExtUser u where u.keycloakId = :keycloakId")
                .parameter("keycloakId", keycloakId)
                .view("extUser-view")
                .optional()
                .orElse(null);
    }

}
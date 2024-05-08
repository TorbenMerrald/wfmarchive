package dk.bpas.wfmarchive.service;

import com.haulmont.cuba.security.entity.User;

public interface KeycloakRegistrationService {
    String NAME = "wfmarchive_KeycloakRegistrationService";

    User findOrRegisterUser(KeycloakService.KeycloakAccessData userData);

}
package dk.bpas.wfmarchive.service;

import dk.bpas.wfmarchive.entity.ExtUser;

public interface KeycloakRegistrationService {
    String NAME = "wfmarchive_KeycloakRegistrationService";

    ExtUser findKeycloakUser(KeycloakService.KeycloakAccessData userData);

}
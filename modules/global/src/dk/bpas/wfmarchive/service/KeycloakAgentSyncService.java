package dk.bpas.wfmarchive.service;

import java.io.IOException;

public interface KeycloakAgentSyncService {
    String NAME = "wfmarchive_KeycloakAgentSyncService";

    /**
     * Synchronizes all tenants using the provided access token.
     *
     * @param accessToken the access token used for authentication and authorization
     * @return A status message indicating the result of the synchronization process
     */
    String syncAllTenants(String accessToken);

    String syncAllTenants() throws IOException;

}
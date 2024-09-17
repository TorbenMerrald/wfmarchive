package dk.bpas.wfmarchive.service;

public interface KeycloakSyncService {
    String NAME = "wfmarchive_KeycloakSyncService";

    /**
     * Synchronizes all tenants using the provided access token.
     *
     * @param accessToken the access token used for authentication and authorization
     * @return A status message indicating the result of the synchronization process
     */
    String syncAllTenants(String accessToken);

}
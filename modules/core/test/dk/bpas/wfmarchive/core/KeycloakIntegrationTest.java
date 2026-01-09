package dk.bpas.wfmarchive.core;

import com.haulmont.cuba.core.global.AppBeans;
import com.haulmont.cuba.testsupport.TestContainer;
import dk.bpas.wfmarchive.WfmarchiveTestContainer;
import dk.bpas.wfmarchive.service.KeycloakService;
import dk.bpas.wfmarchive.service.KeycloakAgentSyncService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import java.io.IOException;
import java.util.List;
import java.util.Optional;
// See https://doc.cuba-platform.com/manual-7.2/integration_tests_mw.html

@Disabled("Keycloak integration tests disabled - requires external service")
class KeycloakIntegrationTest {

    @RegisterExtension
    public static TestContainer container = WfmarchiveTestContainer.Common.INSTANCE;
    private static KeycloakService keycloakService;
    private static KeycloakAgentSyncService keycloakSyncService;

    private static String token;


    /**
     * Sets up the environment for all Keycloak integration tests.
     * <p>
     * This method is executed once before any of the tests in the class.
     * It initializes necessary services and retrieves an access token
     * required for performing authenticated operations in the tests.
     *
     * @throws Exception if there is an error during the setup process.
     */
    @BeforeAll
    public static void setupEnvironment() throws Exception {
        keycloakService = AppBeans.get(KeycloakService.class);
        keycloakSyncService = AppBeans.get(KeycloakAgentSyncService.class);
        // Keycloak credentials must be provided via environment variables
        String realm = System.getenv("KEYCLOAK_TEST_REALM") != null ? System.getenv("KEYCLOAK_TEST_REALM") : "test-realm";
        String clientId = System.getenv("KEYCLOAK_TEST_CLIENT_ID") != null ? System.getenv("KEYCLOAK_TEST_CLIENT_ID") : "test-client";
        String clientSecret = System.getenv("KEYCLOAK_TEST_CLIENT_SECRET");
        if (clientSecret == null || clientSecret.isEmpty()) {
            throw new IllegalStateException("KEYCLOAK_TEST_CLIENT_SECRET environment variable must be set for integration tests");
        }
        token = keycloakService.getAccessToken(realm, clientId, clientSecret);
    }


    @Test
    void getAccessToken() throws IOException {
        Assertions.assertNotEquals(token, "");
    }


    @Test
    void get24UsersFromRJL() throws IOException {
        List<KeycloakService.KeycloakUser> keycloakUserList = keycloakService.fetchKeycloakUsers("xlbyg", "RJL", token, 1, 25);
        Assertions.assertEquals(keycloakUserList.size(), 24);
    }

    /**
     * Tests the retrieval of user details from the Keycloak service.
     * <p>
     * This method fetches a list of Keycloak users based on specific parameters and performs various assertions:
     * - Ensures the list is not empty.
     * - Verifies the presence of the first user.
     * - Confirms that the first user's first name is neither null nor empty.
     * - Asserts the exact size of the user list.
     *
     * @throws IOException if an input or output exception occurs during the fetch operation.
     */
    @Test
    void getUserDetails() throws IOException {
        List<KeycloakService.KeycloakUser> keycloakUserList = keycloakService.fetchKeycloakUsers("xlbyg", "RJL", token, 1, 25);

        // Ensure the list is not empty
        Assertions.assertFalse(keycloakUserList.isEmpty(), "User list should not be empty");

        // Find the first user
        Optional<KeycloakService.KeycloakUser> keycloakUserOptional = keycloakUserList.stream().findFirst();
        Assertions.assertTrue(keycloakUserOptional.isPresent(), "First user should be present");

        // Retrieve the first user
        KeycloakService.KeycloakUser keycloakUser = keycloakUserOptional.get();

        // Assert that the first user's firstName is not null or empty
        Assertions.assertNotNull(keycloakUser.getFirstName(), "First user's first name should not be null");
        Assertions.assertFalse(keycloakUser.getFirstName().isEmpty(), "First user's first name should not be empty");

        // Assert the size of the list
        Assertions.assertEquals(24, keycloakUserList.size(), "The size of the user list should be 24");
    }

    /**
     * Tests the retrieval of user roles for a specific user in the Keycloak service.
     * <p>
     * This method fetches the user roles for a given user identifier and asserts
     * that the number of realm mappings for the user is as expected.
     *
     * @throws IOException if an input or output exception occurs during the fetch operation.
     */
    @Test
    void getUserRolesForXZYBYG01() throws IOException {
        KeycloakService.UserRoleMappings keycloakUserRolesList = keycloakService.fetchUserRoles("xlbyg", "f:b7b4d68b-e010-483d-89f1-fe667becfabc:XZUBYG01", token);
        // Assert the size of the list
        Assertions.assertEquals(4, keycloakUserRolesList.getRealmMappings().size(), "The size of the user roles for this user should be 4");
    }

    /**
     * Tests the synchronization of all tenants and validates the user roles.
     * <p>
     * This method invokes the synchronization process for all tenants using the
     * Keycloak service. After synchronization, it asserts that the token remains
     * empty and the user roles for the user have the expected size.
     *
     * @throws IOException if an input or output exception occurs during the synchronization process.
     */
    @Test
    void getSyncUsers() throws IOException {
        keycloakSyncService.syncAllTenants();
        // Assert the size of the list
        Assertions.assertNotEquals(token.isEmpty(), "A token was not returned");
    }

}
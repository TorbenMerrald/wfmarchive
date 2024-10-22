package dk.bpas.wfmarchive.service;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.haulmont.bali.util.URLEncodeUtils;
import com.haulmont.cuba.core.global.Configuration;
import dk.bpas.wfmarchive.config.KeycloakConfig;
import org.apache.http.HttpResponse;
import org.apache.http.NameValuePair;
import org.apache.http.client.HttpClient;
import org.apache.http.client.entity.UrlEncodedFormEntity;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.client.methods.HttpRequestBase;
import org.apache.http.conn.HttpClientConnectionManager;
import org.apache.http.impl.client.HttpClientBuilder;
import org.apache.http.impl.conn.BasicHttpClientConnectionManager;
import org.apache.http.message.BasicNameValuePair;
import org.apache.http.util.EntityUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;

import javax.inject.Inject;
import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

@Service(KeycloakService.NAME)
public class KeycloakServiceBean implements KeycloakService {

    private static final Logger log = LoggerFactory.getLogger(KeycloakServiceBean.class);

    private static final String KEYCLOAK_AUTH_ENDPOINT = "%s/realms/%s/protocol/openid-connect/auth?%s";
    private static final String KEYCLOAK_ACCESS_TOKEN_PATH = "%s/realms/%s/protocol/openid-connect/token";
    private static final String KEYCLOAK_USERS_PATH = "%s/admin/realms/%s/groups/%s/members?first=%d&max=%d";
    private static final String KEYCLOAK_USER_ROLES_PATH = "%s/admin/realms/%s/users/%s/role-mappings";

    private static final Gson gson = new GsonBuilder()
            .setLenient()
            .create();

    @Inject
    private Configuration configuration;

    @Inject
    private KeycloakConfig keycloakConfig;

    private static String encode(String s) {
        return URLEncodeUtils.encodeUtf8(s);
    }


    /**
     * Fetch Keycloak users with pagination and return as a list of KeycloakUser objects.
     *
     * @param realm       The Keycloak realm.
     * @param group       The group from which users will be fetched.
     * @param accessToken The access token for authorization.
     * @param first       The index of the first user to be fetched.
     * @param max         The maximum number of users to fetch.
     * @return A list of KeycloakUser objects.
     * @throws IOException When an I/O exception occurs during the request.
     */
    @Override
    public List<KeycloakUser> fetchKeycloakUsers(String realm, String group, String accessToken, int first, int max) throws IOException {

        String url = String.format(KEYCLOAK_USERS_PATH, keycloakConfig.getBaseUrl(), realm, group, first, max);

        log.info(url);

        HttpGet request = new HttpGet(url);
        request.setHeader(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken);
        request.setHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE);

        String response = performRequest(request);

        // Convert the response to a List<KeycloakUser>
        Type userListType = new TypeToken<List<KeycloakUser>>() {
        }.getType();
        return gson.fromJson(response, userListType);
    }

    // Fetch roles assigned to a specific user and return as a combined structure
    @Override
    public UserRoleMappings fetchUserRoles(String realm, String userId, String accessToken) throws IOException {
        KeycloakConfig config = configuration.getConfig(KeycloakConfig.class);
        String url = String.format(KEYCLOAK_USER_ROLES_PATH, keycloakConfig.getBaseUrl(), realm, userId);

        HttpGet request = new HttpGet(url);
        request.setHeader(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken);
        request.setHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE);

        String response = performRequest(request);

        // Parse the combined structure for realm and client mappings
        return gson.fromJson(response, UserRoleMappings.class);
    }

    // Method to get Access Token using the password grant
    @Override
    public String getAccessToken(String realm, String clientId, String clientSecret) throws IOException {

        try {
            String url = String.format(KEYCLOAK_ACCESS_TOKEN_PATH, keycloakConfig.getBaseUrl(), realm);

            // Log the url
            log.info("Request URL: {}", url);

            HttpPost tokenRequest = new HttpPost(url);

            List<NameValuePair> urlParameters = new ArrayList<>();
            urlParameters.add(new BasicNameValuePair("client_id", clientId));
            urlParameters.add(new BasicNameValuePair("client_secret", clientSecret));
            urlParameters.add(new BasicNameValuePair("grant_type", "client_credentials"));

            // Log the parameters
            for (NameValuePair param : urlParameters) {
                log.info("Parameter: {}={}", param.getName(), param.getValue());
            }

            tokenRequest.setEntity(new UrlEncodedFormEntity(urlParameters, Charset.defaultCharset()));
            tokenRequest.setHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE);

            String response = performRequest(tokenRequest);
            return gson.fromJson(response, KeycloakToken.class).getAccessToken();  // Assuming KeycloakToken is a class mapping the token response
        } catch (Exception e) {
            log.error("Error occurred while getting access token - inspect the log to get more information");
            throw new RuntimeException("Error occurred while getting access token - inspect the ", e);
        }
    }

    @Override
    public String getLoginUrl(String appUrl, OAuth2ResponseType responseType) {
        KeycloakConfig config = configuration.getConfig(KeycloakConfig.class);
        String params = getAuthParams(config.getKeycloakClientId(), config.getRedirectUri());
        String baseUrl = config.getBaseUrl();
        String keycloakRealm = config.getKeycloakRealm();

        return String.format(KEYCLOAK_AUTH_ENDPOINT, baseUrl, keycloakRealm, params);
    }

    @Override
    public void logout() {

    }

    @Override
    public KeycloakRefreshData getRefreshData(KeycloakToken keycloakToken) {
        return parseExpiredDate(keycloakToken);
    }

    @Override
    public KeycloakAccessData getAccessData(KeycloakToken keycloakToken) {
        return parseUserData(keycloakToken);
    }

    @Override
    public KeycloakToken getKeycloakToken(String appUrl, String authCode) {
        return getKeycloakToken(authCode);
    }

    private String getAuthParams(String clientId, String redirectUri) {
        return "client_id=" + clientId +
                "&scope=openid" +
                "&response_type=code" +
                "&redirect_uri=" + encode(redirectUri);
    }

    private KeycloakToken getKeycloakToken(String authCode) {
        KeycloakConfig keycloakConfig = configuration.getConfig(KeycloakConfig.class);

        String realm = keycloakConfig.getKeycloakRealm();
        String clientId = keycloakConfig.getKeycloakClientId();
        String clientSecret = keycloakConfig.getKeycloakClientSecret();
        String baseUrl = keycloakConfig.getBaseUrl();
        String redirectUri = keycloakConfig.getRedirectUri();

        HttpPost tokenRequest = new HttpPost(String.format(KEYCLOAK_ACCESS_TOKEN_PATH, baseUrl, realm));

        List<NameValuePair> urlParameters = new ArrayList<NameValuePair>();
        urlParameters.add(new BasicNameValuePair("code", authCode));
        urlParameters.add(new BasicNameValuePair("grant_type", "authorization_code"));

        if (clientSecret != null) {
            urlParameters.add(new BasicNameValuePair("client_secret", clientSecret));
        }
        urlParameters.add(new BasicNameValuePair("client_id", clientId));
        urlParameters.add(new BasicNameValuePair("redirect_uri", redirectUri));

        tokenRequest.setEntity(new UrlEncodedFormEntity(urlParameters, Charset.defaultCharset()));

        tokenRequest.setHeader(HttpHeaders.ACCEPT, MediaType.ALL_VALUE);
        String response = performRequest(tokenRequest);
        return gson.fromJson(response, KeycloakToken.class);
    }

    private String performRequest(HttpRequestBase request) {
        HttpClientConnectionManager cm = new BasicHttpClientConnectionManager();
        HttpClient httpClient = HttpClientBuilder.create()
                .setConnectionManager(cm)
                .build();
        try {
            HttpResponse httpResponse = httpClient.execute(request);
            if (httpResponse.getStatusLine().getStatusCode() != 200) {
                throw new RuntimeException("Unable to perform request. Response HTTP status: "
                        + httpResponse.getStatusLine().getStatusCode());
            }
            return EntityUtils.toString(httpResponse.getEntity());
        } catch (IOException e) {
            throw new RuntimeException(e.getMessage());
        } finally {
            request.releaseConnection();
        }
    }

    public KeycloakRefreshData parseExpiredDate(KeycloakToken keycloakToken) {
        String refreshToken = keycloakToken.getRefreshToken();
        String[] chunks = refreshToken.split("\\.");

        Base64.Decoder decoder = Base64.getUrlDecoder();

        String payload = new String(decoder.decode(chunks[1]));

        return gson.fromJson(payload, KeycloakRefreshData.class);
    }

    public KeycloakAccessData parseUserData(KeycloakToken keycloakToken) {
        String accessToken = keycloakToken.getAccessToken();
        String[] chunks = accessToken.split("\\.");

        Base64.Decoder decoder = Base64.getUrlDecoder();

        String payload = new String(decoder.decode(chunks[1]));

        return gson.fromJson(payload, KeycloakAccessData.class);
    }

}
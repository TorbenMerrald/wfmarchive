package dk.bpas.wfmarchive.service;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.haulmont.bali.util.URLEncodeUtils;
import com.haulmont.cuba.core.global.Configuration;
import com.haulmont.cuba.core.global.GlobalConfig;
import dk.bpas.wfmarchive.config.KeycloakConfig;
import org.apache.http.HttpResponse;
import org.apache.http.NameValuePair;
import org.apache.http.client.HttpClient;
import org.apache.http.client.entity.UrlEncodedFormEntity;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.client.methods.HttpRequestBase;
import org.apache.http.conn.HttpClientConnectionManager;
import org.apache.http.impl.client.HttpClientBuilder;
import org.apache.http.impl.conn.BasicHttpClientConnectionManager;
import org.apache.http.message.BasicNameValuePair;
import org.apache.http.util.EntityUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;

import javax.inject.Inject;
import java.io.IOException;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

@Service(KeycloakService.NAME)
public class KeycloakServiceBean implements KeycloakService {

    private static final String KEYCLOAK_AUTH_ENDPOINT = "%s/realms/%s/protocol/openid-connect/auth?%s";
    private static final String KEYCLOAK_ACCESS_TOKEN_PATH = "%s/realms/%s/protocol/openid-connect/token";

    private static final Gson gson = new GsonBuilder()
            .setLenient()
            .create();

    @Inject
    private Configuration configuration;

    private static String encode(String s) {
        return URLEncodeUtils.encodeUtf8(s);
    }

    @Override
    public String getLoginUrl(String appUrl, OAuth2ResponseType responseType) {
        KeycloakConfig config = configuration.getConfig(KeycloakConfig.class);
        String webAppUrl = configuration.getConfig(GlobalConfig.class).getWebAppUrl();

        String params = getAuthParams(config.getKeycloakClientId(), webAppUrl);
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
        String redirectUri = configuration.getConfig(GlobalConfig.class).getWebAppUrl();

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
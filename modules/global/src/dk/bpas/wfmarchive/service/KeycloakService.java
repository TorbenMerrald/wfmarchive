package dk.bpas.wfmarchive.service;

import com.google.gson.annotations.SerializedName;

import java.io.Serializable;
import java.util.List;

public interface KeycloakService {
    String NAME = "wfmarchive_KeycloakService";

    String getLoginUrl(String appUrl, OAuth2ResponseType responseType);

    void logout();

    KeycloakAccessData getAccessData(KeycloakToken keycloakToken);

    KeycloakRefreshData getRefreshData(KeycloakToken keycloakToken);

    KeycloakToken getKeycloakToken(String appUrl, String code);

    enum OAuth2ResponseType {
        CODE("code"),
        TOKEN("token"),
        CODE_TOKEN("code%20token");

        private final String id;

        OAuth2ResponseType(String id) {
            this.id = id;
        }

        public String getId() {
            return id;
        }
    }

    class KeycloakToken implements Serializable {

        @SerializedName("access_token")
        private String accessToken;
        @SerializedName("refresh_token")
        private String refreshToken;

        public KeycloakToken() {
        }

        public KeycloakToken(String accessToken) {
            this.accessToken = accessToken;
        }

        public String getAccessToken() {
            return accessToken;
        }

        public void setAccessToken(String accessToken) {
            this.accessToken = accessToken;
        }

        public String getRefreshToken() {
            return refreshToken;
        }

        public void setRefreshToken(String refreshToken) {
            this.refreshToken = refreshToken;
        }
    }

    class KeycloakRefreshData implements Serializable {

        private Long exp;

        public Long getExp() {
            return exp;
        }

        public void setExp(Long exp) {
            this.exp = exp;
        }

        @Override
        public String toString() {
            return "KeycloakRefreshData{" +
                    "exp=" + exp +
                    '}';
        }
    }

    class RealmAccess implements Serializable {
        private List<String> roles;

        public List<String> getRoles() {
            return roles;
        }

        public void setRoles(List<String> roles) {
            this.roles = roles;
        }
    }

    class KeycloakAccessData implements Serializable {

        private String sub;
        private String email;
        private String name;
        private String tenant_id;
        private Long exp;
        private RealmAccess realm_access;
        private String applications;
        private String preferred_username;

        public KeycloakAccessData(String sub, String email, String name, Long exp, RealmAccess realm_access, String tenant_Id, String applications, String preferred_username) {
            this.sub = sub;
            this.email = email;
            this.name = name;
            this.exp = exp;
            this.tenant_id = tenant_Id;
            this.realm_access = realm_access;
            this.applications = applications;
            this.preferred_username = preferred_username;
        }

        public RealmAccess getRealmAccess() {
            return realm_access;
        }

        public void setRealmAccess(RealmAccess realm_access) {
            this.realm_access = realm_access;
        }

        public String getSub() {
            return sub;
        }

        public String getEmail() {
            return email;
        }

        public String getName() {
            return name;
        }

        public Long getExp() {
            return exp;
        }

        public void setExp(Long exp) {
            this.exp = exp;
        }

        @Override
        public String toString() {
            return "KeycloakAccessData{" +
                    "sub='" + sub + '\'' +
                    ", email='" + email + '\'' +
                    ", name='" + name + '\'' +
                    ", exp=" + exp +
                    '}';
        }

        public String getTenantId() {
            return tenant_id;
        }

        public String getApplications() {
            return applications;
        }

        public String getPreferred_username() {
            return preferred_username;
        }
    }
}
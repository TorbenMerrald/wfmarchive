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
        private String archives;
        private String roles;

        public KeycloakAccessData(String sub, String email, String name, Long exp, RealmAccess realm_access, String tenant_Id, String applications, String preferred_username, String archives, String roles) {
            this.sub = sub;
            this.email = email;
            this.name = name;
            this.exp = exp;
            this.tenant_id = tenant_Id;
            this.realm_access = realm_access;
            this.applications = applications;
            this.preferred_username = preferred_username;
            this.archives = archives;
            this.roles = roles;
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
            if (email == null || email.isEmpty()) {
                throw new IllegalArgumentException("The 'email' attribute is missing for this user");
            }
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
            if (tenant_id == null || tenant_id.isEmpty()) {
                throw new IllegalArgumentException("The 'tenant_id' attribute is missing for this user");
            }
            return tenant_id;
        }

        public String getApplications() {
            if (applications == null || applications.isEmpty()) {
                throw new IllegalArgumentException("The 'applications' attribute is missing for this user");
            }
            return applications;
        }

        public String getPreferred_username() {
            return preferred_username;
        }

        public String getArchives() {
            if (archives == null || archives.isEmpty()) {
                throw new IllegalArgumentException("The 'archives' attribute is missing for this user");
            }
            return archives;
        }

        public String getRoles() {
            return roles;
        }


    }
}
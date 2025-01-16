package dk.bpas.wfmarchive.service;

import com.google.gson.annotations.SerializedName;

import java.io.IOException;
import java.io.Serializable;
import java.util.*;
import java.util.stream.Collectors;

public interface KeycloakService {
    String NAME = "wfmarchive_KeycloakService";
    String APPLICATION_ROLE_PREFIX = "ARC.ROLE.";

    String getLoginUrl(String appUrl, OAuth2ResponseType responseType);

    List<KeycloakUser> fetchKeycloakUsers(String realm, String group, String accessToken, int first, int max) throws IOException;

    UserRoleMappings fetchUserRoles(String realm, String userId, String accessToken) throws IOException;

    String getAccessToken(String realm, String clientId, String clientSecret) throws IOException;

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

    class KeycloakUser implements Serializable {
        private static final long serialVersionUID = 1L;  // Version for the serialized class

        private String id;
        private String username;
        private String firstName;
        private String lastName;
        private String email;
        private boolean emailVerified;
        private Map<String, List<String>> attributes;  // To store attributes with key-value pairs
        private String origin;
        private boolean enabled;
        private boolean totp;

        // Getters and setters
        public String getId() {
            return id;
        }

        public void setId(String id) {
            this.id = id;
        }

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }

        public String getFirstName() {
            return firstName;
        }

        public void setFirstName(String firstName) {
            this.firstName = firstName;
        }

        public String getLastName() {
            return lastName;
        }

        public void setLastName(String lastName) {
            this.lastName = lastName;
        }

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }

        public boolean isEmailVerified() {
            return emailVerified;
        }

        public void setEmailVerified(boolean emailVerified) {
            this.emailVerified = emailVerified;
        }

        public Map<String, List<String>> getAttributes() {
            return attributes;
        }

        public void setAttributes(Map<String, List<String>> attributes) {
            this.attributes = attributes;
        }

        // New method to get list of archives
        public List<String> getArchives() {
            if (attributes != null && attributes.containsKey("archives")) {
                return attributes.get("archives").stream()
                        .flatMap(attr -> Arrays.stream(attr.split(";")))
                        .distinct()  // "distinct" to ensure no duplicates
                        .collect(Collectors.toList());
            }
            return null;
        }

        // New method to get list of groups starting with "ARC.ROLE."
        public List<String> getGroups() {
            if (attributes != null && attributes.containsKey("groups")) {
                String groupsStr = attributes.get("groups").get(0);
                return Arrays.stream(groupsStr.split(";"))
                        .filter(group -> group.startsWith(APPLICATION_ROLE_PREFIX))
                        .map(group -> group.substring(APPLICATION_ROLE_PREFIX.length()))
                        .distinct()  // "distinct" to ensure no duplicates
                        .collect(Collectors.toList());
            }
            return null;
        }

        // New method to get list of groups starting with "ARC.ROLE."
        public String getPrefix() {
            if (attributes != null && attributes.containsKey("prefix")) {
                return attributes.get("prefix").get(0).toLowerCase();
            }
            return null;
        }


        public String getOrigin() {
            return origin;
        }

        public void setOrigin(String origin) {
            this.origin = origin;
        }

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public boolean isTotp() {
            return totp;
        }

        public void setTotp(boolean totp) {
            this.totp = totp;
        }
    }

    class KeycloakRole implements Serializable {
        private static final long serialVersionUID = 1L;  // Version for the serialized class

        private String id;
        private String name;
        private String description;
        private boolean composite;
        private boolean clientRole;
        private String containerId;

        // Getters and setters
        public String getId() {
            return id;
        }

        public void setId(String id) {
            this.id = id;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getDescription() {
            return description;
        }

        public void setDescription(String description) {
            this.description = description;
        }

        public boolean isComposite() {
            return composite;
        }

        public void setComposite(boolean composite) {
            this.composite = composite;
        }

        public boolean isClientRole() {
            return clientRole;
        }

        public void setClientRole(boolean clientRole) {
            this.clientRole = clientRole;
        }

        public String getContainerId() {
            return containerId;
        }

        public void setContainerId(String containerId) {
            this.containerId = containerId;
        }
    }

    class KeycloakRealmMappings implements Serializable {
        private static final long serialVersionUID = 1L;

        private List<KeycloakRole> realmMappings;

        // Getters and setters
        public List<KeycloakRole> getRealmMappings() {
            return realmMappings;
        }

        public void setRealmMappings(List<KeycloakRole> realmMappings) {
            this.realmMappings = realmMappings;
        }
    }

    class UserRoleMappings implements Serializable {
        private static final long serialVersionUID = 1L;

        private List<KeycloakRole> realmMappings;
        private KeycloakClientMappings clientMappings;

        // Getters and setters
        public List<KeycloakRole> getRealmMappings() {
            return realmMappings;
        }

        public void setRealmMappings(List<KeycloakRole> realmMappings) {
            this.realmMappings = realmMappings;
        }

        public KeycloakClientMappings getClientMappings() {
            return clientMappings;
        }

        public void setClientMappings(KeycloakClientMappings clientMappings) {
            this.clientMappings = clientMappings;
        }
    }

    class KeycloakClientMappings implements Serializable {
        private static final long serialVersionUID = 1L;

        private Map<String, ClientMapping> clientMappings;

        // Getters and setters
        public Map<String, ClientMapping> getClientMappings() {
            return clientMappings;
        }

        public void setClientMappings(Map<String, ClientMapping> clientMappings) {
            this.clientMappings = clientMappings;
        }

        public static class ClientMapping implements Serializable {
            private static final long serialVersionUID = 1L;

            private String id;
            private String client;
            private List<KeycloakRole> mappings;

            // Getters and setters
            public String getId() {
                return id;
            }

            public void setId(String id) {
                this.id = id;
            }

            public String getClient() {
                return client;
            }

            public void setClient(String client) {
                this.client = client;
            }

            public List<KeycloakRole> getMappings() {
                return mappings;
            }

            public void setMappings(List<KeycloakRole> mappings) {
                this.mappings = mappings;
            }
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
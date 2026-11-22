package com.easyms.security.oauth2.ms.config.security;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "jwt.auth.converter")
public class JwtAuthConverterProperties {
    private String resourceId;
    private String principalAttribute;
    private String jwkSetUri;
    /**
     * When true, realm roles (realm_access.roles) are also mapped to authorities,
     * in addition to the client roles of resource_access.<resourceId>.roles.
     * Disabled by default to keep the historical client-roles-only behavior.
     */
    private boolean useRealmRoles = false;

    public String getResourceId() {
        return resourceId;
    }

    public void setResourceId(String resourceId) {
        this.resourceId = resourceId;
    }

    public String getPrincipalAttribute() {
        return principalAttribute;
    }

    public void setPrincipalAttribute(String principalAttribute) {
        this.principalAttribute = principalAttribute;
    }

    public String getJwkSetUri() {
        return jwkSetUri;
    }

    public void setJwkSetUri(String jwkSetUri) {
        this.jwkSetUri = jwkSetUri;
    }

    public boolean isUseRealmRoles() {
        return useRealmRoles;
    }

    public void setUseRealmRoles(boolean useRealmRoles) {
        this.useRealmRoles = useRealmRoles;
    }
}

package co.jinear.core.service.oauth.provider;

import co.jinear.core.config.properties.OauthProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.response.oauth.OauthServerMetadataResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class OauthDiscoveryServiceTest extends BaseTest {

    private static final String ISSUER = "https://api.jinear.test";
    private static final String DOCUMENTATION_URL = "https://jinear.co/mcp/";

    private OauthProperties oauthProperties;
    private OauthDiscoveryService oauthDiscoveryService;

    @BeforeEach
    void setUp() {
        oauthProperties = new OauthProperties();
        oauthProperties.setIssuerUrl(ISSUER);
        oauthProperties.setDocumentationUrl(DOCUMENTATION_URL);
        oauthProperties.setDcrEnabled(Boolean.TRUE);
        oauthDiscoveryService = new OauthDiscoveryService(oauthProperties);
    }

    @Test
    void should_advertise_s256_as_the_only_code_challenge_method() {
        OauthServerMetadataResponse document = oauthDiscoveryService.authorizationServerMetadata();

        assertThat(document.getCodeChallengeMethodsSupported()).isEqualTo(List.of("S256"));
    }

    @Test
    void should_enable_client_id_metadata_documents() {
        OauthServerMetadataResponse document = oauthDiscoveryService.authorizationServerMetadata();

        assertThat(document.getClientIdMetadataDocumentSupported()).isEqualTo(Boolean.TRUE);
        assertThat(document.getTokenEndpointAuthMethodsSupported()).isEqualTo(List.of("none"));
    }

    @Test
    void should_name_every_endpoint() {
        OauthServerMetadataResponse document = oauthDiscoveryService.authorizationServerMetadata();

        assertThat(document.getIssuer()).isEqualTo(ISSUER);
        assertThat(document.getAuthorizationEndpoint()).isEqualTo(ISSUER + "/v1/oauth/authorize");
        assertThat(document.getTokenEndpoint()).isEqualTo(ISSUER + "/v1/oauth/token");
        assertThat(document.getRegistrationEndpoint()).isEqualTo(ISSUER + "/v1/oauth/register");
        assertThat(document.getRevocationEndpoint()).isEqualTo(ISSUER + "/v1/oauth/revoke");
        assertThat(document.getServiceDocumentation()).isEqualTo(DOCUMENTATION_URL);
        assertThat(document.getGrantTypesSupported()).isEqualTo(List.of("authorization_code", "refresh_token"));
        assertThat(document.getResponseTypesSupported()).isEqualTo(List.of("code"));
    }

    @Test
    void should_omit_the_registration_endpoint_when_dynamic_registration_is_turned_off() {
        oauthProperties.setDcrEnabled(Boolean.FALSE);

        OauthServerMetadataResponse document = oauthDiscoveryService.authorizationServerMetadata();

        assertThat(document.getRegistrationEndpoint()).isNull();
    }

    @Test
    void should_advertise_every_scope_the_enum_defines() {
        OauthServerMetadataResponse document = oauthDiscoveryService.authorizationServerMetadata();

        assertThat(document.getScopesSupported())
                .containsExactly("workspace:read", "tasks:read", "tasks:write", "calendar:read", "notes:read", "notes:write", "files:read", "files:write", "offline_access");
    }
}

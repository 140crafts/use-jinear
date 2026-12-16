package co.jinear.core.controller.oauth.provider;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.response.oauth.OauthProtectedResourceMetadataResponse;
import co.jinear.core.model.response.oauth.OauthServerMetadataResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/base_workspace_revert.sql"})
class OauthDiscoveryControllerIT extends BaseIT {

    private static final String AUTHORIZATION_SERVER_URL = "/.well-known/oauth-authorization-server";
    private static final String OPENID_CONFIGURATION_URL = "/.well-known/openid-configuration";
    private static final String PROTECTED_RESOURCE_URL = "/.well-known/oauth-protected-resource";
    private static final String PROTECTED_RESOURCE_MCP_URL = "/.well-known/oauth-protected-resource/mcp";
    private static final String ISSUER = "https://api.jinear.test";
    private static final String RESOURCE = "https://api.jinear.test/mcp";
    private static final String PUBLIC_CACHE_CONTROL = "max-age=300, public";

    @Test
    void should_retrieve_authorization_server_metadata_without_a_session() {
        EntityExchangeResult<OauthServerMetadataResponse> result = retrieveServerMetadata(AUTHORIZATION_SERVER_URL);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        OauthServerMetadataResponse metadata = result.getResponseBody();
        assertThat(metadata.getIssuer()).isEqualTo(ISSUER);
        assertThat(metadata.getAuthorizationEndpoint()).isEqualTo(ISSUER + "/v1/oauth/authorize");
        assertThat(metadata.getTokenEndpoint()).isEqualTo(ISSUER + "/v1/oauth/token");
        assertThat(metadata.getRevocationEndpoint()).isEqualTo(ISSUER + "/v1/oauth/revoke");
        assertThat(metadata.getRegistrationEndpoint()).isEqualTo(ISSUER + "/v1/oauth/register");
        assertThat(metadata.getCodeChallengeMethodsSupported()).containsExactly("S256");
        assertThat(metadata.getResponseTypesSupported()).containsExactly("code");
        assertThat(metadata.getGrantTypesSupported()).containsExactly("authorization_code", "refresh_token");
        assertThat(metadata.getTokenEndpointAuthMethodsSupported()).containsExactly("none");
        assertThat(metadata.getClientIdMetadataDocumentSupported()).isTrue();
        assertThat(metadata.getScopesSupported()).contains("tasks:read", "tasks:write", "offline_access");
    }

    @Test
    void should_retrieve_the_same_metadata_from_the_openid_configuration_path() {
        EntityExchangeResult<OauthServerMetadataResponse> authorizationServerResult = retrieveServerMetadata(AUTHORIZATION_SERVER_URL);
        EntityExchangeResult<OauthServerMetadataResponse> openIdResult = retrieveServerMetadata(OPENID_CONFIGURATION_URL);

        assertThat(openIdResult.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(openIdResult.getResponseBody().getIssuer()).isEqualTo(authorizationServerResult.getResponseBody().getIssuer());
        assertThat(openIdResult.getResponseBody().getTokenEndpoint()).isEqualTo(authorizationServerResult.getResponseBody().getTokenEndpoint());
    }

    @Test
    void should_make_authorization_server_metadata_publicly_cacheable() {
        EntityExchangeResult<OauthServerMetadataResponse> result = retrieveServerMetadata(AUTHORIZATION_SERVER_URL);

        assertThat(result.getResponseHeaders().getCacheControl()).isEqualTo(PUBLIC_CACHE_CONTROL);
    }

    @Test
    void should_retrieve_protected_resource_metadata_without_a_session() {
        EntityExchangeResult<OauthProtectedResourceMetadataResponse> result = retrieveResourceMetadata(PROTECTED_RESOURCE_URL);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        OauthProtectedResourceMetadataResponse metadata = result.getResponseBody();
        assertThat(metadata.getResource()).isEqualTo(RESOURCE);
        assertThat(metadata.getAuthorizationServers()).containsExactly(ISSUER);
        assertThat(metadata.getBearerMethodsSupported()).containsExactly("header");
        assertThat(metadata.getScopesSupported()).contains("tasks:read", "offline_access");
        assertThat(result.getResponseHeaders().getCacheControl()).isEqualTo(PUBLIC_CACHE_CONTROL);
    }

    @Test
    void should_retrieve_protected_resource_metadata_from_the_mcp_path() {
        EntityExchangeResult<OauthProtectedResourceMetadataResponse> result = retrieveResourceMetadata(PROTECTED_RESOURCE_MCP_URL);

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody().getResource()).isEqualTo(RESOURCE);
        assertThat(result.getResponseBody().getAuthorizationServers()).containsExactly(ISSUER);
    }

    private EntityExchangeResult<OauthServerMetadataResponse> retrieveServerMetadata(String url) {
        return restTestClient.get()
                .uri(url)
                .exchange()
                .expectBody(OauthServerMetadataResponse.class)
                .returnResult();
    }

    private EntityExchangeResult<OauthProtectedResourceMetadataResponse> retrieveResourceMetadata(String url) {
        return restTestClient.get()
                .uri(url)
                .exchange()
                .expectBody(OauthProtectedResourceMetadataResponse.class)
                .returnResult();
    }
}

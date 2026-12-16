package co.jinear.core.manager.oauth.provider;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.response.oauth.OauthProtectedResourceMetadataResponse;
import co.jinear.core.model.response.oauth.OauthServerMetadataResponse;
import co.jinear.core.service.mcp.McpDiscoveryService;
import co.jinear.core.service.oauth.provider.OauthDiscoveryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class OauthDiscoveryManagerTest extends BaseTest {

    @Mock
    private OauthDiscoveryService oauthDiscoveryService;
    @Mock
    private McpDiscoveryService mcpDiscoveryService;

    private OauthDiscoveryManager oauthDiscoveryManager;

    @BeforeEach
    void setUp() {
        oauthDiscoveryManager = new OauthDiscoveryManager(
                oauthDiscoveryService,
                mcpDiscoveryService
        );
    }

    @Test
    void should_retrieve_the_protected_resource_metadata_from_the_mcp_discovery_service() {
        OauthProtectedResourceMetadataResponse metadata = new OauthProtectedResourceMetadataResponse();
        when(mcpDiscoveryService.protectedResourceMetadata()).thenReturn(metadata);

        OauthProtectedResourceMetadataResponse retrieved = oauthDiscoveryManager.retrieveProtectedResourceMetadata();

        assertThat(retrieved).isSameAs(metadata);
    }

    @Test
    void should_retrieve_the_authorization_server_metadata_from_the_oauth_discovery_service() {
        OauthServerMetadataResponse metadata = new OauthServerMetadataResponse();
        when(oauthDiscoveryService.authorizationServerMetadata()).thenReturn(metadata);

        OauthServerMetadataResponse retrieved = oauthDiscoveryManager.retrieveAuthorizationServerMetadata();

        assertThat(retrieved).isSameAs(metadata);
    }
}

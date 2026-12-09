package co.jinear.core.service.mcp;

import co.jinear.core.config.properties.McpProperties;
import co.jinear.core.config.properties.OauthProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.response.oauth.OauthProtectedResourceMetadataResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class McpDiscoveryServiceTest extends BaseTest {

    private McpDiscoveryService mcpDiscoveryService;

    @BeforeEach
    void setUp() {
        OauthProperties oauthProperties = new OauthProperties();
        oauthProperties.setIssuerUrl("https://api.jinear.test");
        McpProperties mcpProperties = new McpProperties();
        mcpProperties.setResourceUrl("https://api.jinear.test/mcp");
        mcpProperties.setDocumentationUrl("https://jinear.co/mcp/");
        mcpDiscoveryService = new McpDiscoveryService(mcpProperties, oauthProperties);
    }

    @Test
    void should_name_the_resource_and_its_authorization_server_in_the_metadata() {
        OauthProtectedResourceMetadataResponse document = mcpDiscoveryService.protectedResourceMetadata();

        assertThat(document.getResource()).isEqualTo("https://api.jinear.test/mcp");
        assertThat(document.getAuthorizationServers()).isEqualTo(List.of("https://api.jinear.test"));
        assertThat(document.getBearerMethodsSupported()).isEqualTo(List.of("header"));
        assertThat(document.getResourceDocumentation()).isEqualTo("https://jinear.co/mcp/");
        assertThat(document.getScopesSupported()).contains("tasks:read", "tasks:write", "offline_access");
        assertThat(document.getScopesSupported()).hasSize(OauthScope.values().length);
    }

    @Test
    void should_use_the_path_suffixed_form_of_the_metadata_url() {
        String url = mcpDiscoveryService.protectedResourceMetadataUrl();

        assertThat(url).isEqualTo("https://api.jinear.test/.well-known/oauth-protected-resource/mcp");
    }
}

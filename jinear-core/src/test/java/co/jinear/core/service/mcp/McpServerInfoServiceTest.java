package co.jinear.core.service.mcp;

import co.jinear.core.config.properties.McpProperties;
import co.jinear.core.config.properties.OauthProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.mcp.McpServerInfoDto;
import co.jinear.core.model.enumtype.management.InstanceFlagType;
import co.jinear.core.service.management.InstanceFlagService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class McpServerInfoServiceTest extends BaseTest {

    private static final String RESOURCE_URL = "https://api.jinear.test/mcp";
    private static final String DOCUMENTATION_URL = "https://jinear.test/mcp/";

    @Mock
    private InstanceFlagService instanceFlagService;

    private McpProperties mcpProperties;

    private OauthProperties oauthProperties;

    private McpServerInfoService mcpServerInfoService;

    @BeforeEach
    void setUp() {
        mcpProperties = new McpProperties();
        mcpProperties.setEnabled(Boolean.TRUE);
        mcpProperties.setResourceUrl(RESOURCE_URL);
        mcpProperties.setDocumentationUrl(DOCUMENTATION_URL);
        oauthProperties = new OauthProperties();
        oauthProperties.setEnabled(Boolean.TRUE);
        oauthProperties.setIssuerUrl("https://api.jinear.test");
        mcpServerInfoService = new McpServerInfoService(mcpProperties, oauthProperties, instanceFlagService);
    }

    @Test
    void should_report_the_server_address_when_both_switches_agree() {
        when(instanceFlagService.isEnabled(InstanceFlagType.MCP_SERVER)).thenReturn(true);

        McpServerInfoDto info = mcpServerInfoService.retrieveServerInfo();

        assertThat(info.getEnabled()).isTrue();
        assertThat(info.getServerUrl()).isEqualTo(RESOURCE_URL);
        assertThat(info.getDocumentationUrl()).isEqualTo(DOCUMENTATION_URL);
    }

    @Test
    void should_withhold_the_address_when_the_administrator_has_not_turned_it_on() {
        when(instanceFlagService.isEnabled(InstanceFlagType.MCP_SERVER)).thenReturn(false);

        McpServerInfoDto info = mcpServerInfoService.retrieveServerInfo();

        assertThat(info.getEnabled()).isFalse();
        assertThat(info.getServerUrl()).isNull();
    }

    @Test
    void should_withhold_the_address_when_the_authorization_server_is_off() {
        oauthProperties.setEnabled(Boolean.FALSE);

        McpServerInfoDto info = mcpServerInfoService.retrieveServerInfo();

        assertThat(info.getEnabled()).isFalse();
        assertThat(info.getServerUrl()).isNull();
        verifyNoInteractions(instanceFlagService);
    }

    @Test
    void should_withhold_the_address_when_the_server_is_not_configured() {
        mcpProperties.setEnabled(Boolean.FALSE);

        McpServerInfoDto info = mcpServerInfoService.retrieveServerInfo();

        assertThat(info.getEnabled()).isFalse();
        assertThat(info.getServerUrl()).isNull();
        verifyNoInteractions(instanceFlagService);
    }

    @Test
    void should_withhold_the_address_when_the_resource_url_is_blank() {
        mcpProperties.setResourceUrl(" ");

        McpServerInfoDto info = mcpServerInfoService.retrieveServerInfo();

        assertThat(info.getEnabled()).isFalse();
        assertThat(info.getServerUrl()).isNull();
    }

    @Test
    void should_always_report_the_documentation_url() {
        mcpProperties.setEnabled(Boolean.FALSE);

        McpServerInfoDto info = mcpServerInfoService.retrieveServerInfo();

        assertThat(info.getDocumentationUrl()).isEqualTo(DOCUMENTATION_URL);
    }
}

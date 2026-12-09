package co.jinear.core.converter.mcp;

import co.jinear.core.config.properties.OauthProperties;
import co.jinear.core.configuration.BaseTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class McpLinkConverterTest extends BaseTest {

    private McpLinkConverter mcpLinkConverter;

    @BeforeEach
    void setUp() {
        OauthProperties oauthProperties = new OauthProperties();
        oauthProperties.setIssuerUrl("https://api.jinear.test");
        mcpLinkConverter = new McpLinkConverter(oauthProperties);
    }

    @Test
    void should_point_a_task_attachment_at_the_task_media_download_endpoint() {
        String url = mcpLinkConverter.taskAttachmentDownloadUrl("task-1", "media-1");

        assertThat(url).isEqualTo("https://api.jinear.test/v1/task/media/task-1/download/media-1");
    }

    @Test
    void should_point_a_file_at_the_material_media_endpoint() {
        String url = mcpLinkConverter.fileDownloadUrl("material-1");

        assertThat(url).isEqualTo("https://api.jinear.test/v1/material/media/material-1");
    }
}

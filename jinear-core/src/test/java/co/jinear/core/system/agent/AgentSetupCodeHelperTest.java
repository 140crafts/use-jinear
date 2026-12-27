package co.jinear.core.system.agent;

import co.jinear.core.config.properties.OauthProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;

class AgentSetupCodeHelperTest {

    private static final String ISSUER_URL = "https://api.jinear.example.com";
    private static final String TOKEN = "jna_secret";

    private final ObjectMapper objectMapper = JsonMapper.builder().build();
    private AgentSetupCodeHelper agentSetupCodeHelper;

    @BeforeEach
    void setUp() {
        OauthProperties oauthProperties = new OauthProperties();
        oauthProperties.setIssuerUrl(ISSUER_URL);
        agentSetupCodeHelper = new AgentSetupCodeHelper(oauthProperties, objectMapper);
    }

    @Test
    void should_pack_the_version_the_issuer_url_and_the_token() {
        String setupCode = agentSetupCodeHelper.buildSetupCode(TOKEN);

        assertThat(setupCode).startsWith("jna_setup_");
        String encodedPayload = setupCode.substring("jna_setup_".length(), setupCode.lastIndexOf('.'));
        JsonNode payload = objectMapper.readTree(new String(Base64.getUrlDecoder().decode(encodedPayload), StandardCharsets.UTF_8));
        assertThat(payload.path("v").asInt()).isEqualTo(1);
        assertThat(payload.path("url").asString()).isEqualTo(ISSUER_URL);
        assertThat(payload.path("token").asString()).isEqualTo(TOKEN);
        assertThat(payload.propertyNames()).containsExactlyInAnyOrder("v", "url", "token");
    }

    @Test
    void should_end_with_a_checksum_of_the_encoded_payload() {
        String setupCode = agentSetupCodeHelper.buildSetupCode(TOKEN);

        String encodedPayload = setupCode.substring("jna_setup_".length(), setupCode.lastIndexOf('.'));
        String checksum = setupCode.substring(setupCode.lastIndexOf('.') + 1);
        assertThat(encodedPayload).matches("[A-Za-z0-9_-]+");
        assertThat(checksum).matches("[0-9a-f]{8}").isEqualTo(agentSetupCodeHelper.checksumOf(encodedPayload));
        assertThat(agentSetupCodeHelper.checksumOf(encodedPayload.substring(1))).isNotEqualTo(checksum);
    }
}

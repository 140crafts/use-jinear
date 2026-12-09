package co.jinear.core.service.oauth.provider;

import co.jinear.core.config.properties.OauthProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.oauth.OauthClientMetadataVoConverter;
import co.jinear.core.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;

class CimdResolverTest extends BaseTest {

    private static final String INVALID_CLIENT = "oauth.error.invalid-client";

    @Mock
    private OauthClientMetadataVoConverter oauthClientMetadataVoConverter;

    private OauthProperties oauthProperties;
    private CimdResolver cimdResolver;

    @BeforeEach
    void setUp() {
        oauthProperties = new OauthProperties();
        oauthProperties.setCimdFetchTimeoutMillis(200);
        ObjectMapper objectMapper = JsonMapper.builder().build();
        cimdResolver = new CimdResolver(
                oauthProperties,
                objectMapper,
                oauthClientMetadataVoConverter
        );
    }

    @Test
    void should_recognise_an_https_client_id_as_a_metadata_document_url() {
        assertThat(cimdResolver.looksLikeCimdClientId("https://claude.ai/client.json")).isTrue();
    }

    @Test
    void should_not_treat_other_client_ids_as_metadata_document_urls() {
        assertThat(cimdResolver.looksLikeCimdClientId("01hs0000000000000000000000")).isFalse();
        assertThat(cimdResolver.looksLikeCimdClientId("http://claude.ai/client.json")).isFalse();
        assertThat(cimdResolver.looksLikeCimdClientId(null)).isFalse();
    }

    @Test
    void should_refuse_a_client_id_that_is_not_https() {
        assertThatThrownBy(() -> cimdResolver.resolve("http://claude.ai/client.json"))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_CLIENT);
    }

    @Test
    void should_refuse_a_client_id_without_a_path() {
        assertThatThrownBy(() -> cimdResolver.resolve("https://claude.ai"))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_CLIENT);
        assertThatThrownBy(() -> cimdResolver.resolve("https://claude.ai/"))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_CLIENT);
    }

    @Test
    void should_refuse_a_client_id_with_a_fragment() {
        assertThatThrownBy(() -> cimdResolver.resolve("https://claude.ai/client.json#section"))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_CLIENT);
    }

    @Test
    void should_refuse_a_client_id_that_is_not_a_uri() {
        assertThatThrownBy(() -> cimdResolver.resolve("https://claude .ai/client.json"))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_CLIENT);
    }

    @Test
    void should_refuse_a_host_outside_the_configured_allowlist() {
        oauthProperties.setCimdAllowedHosts("claude.ai, Other.example");

        assertThatThrownBy(() -> cimdResolver.resolve("https://evil.example/client.json"))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_CLIENT);
    }

    @Test
    void should_refuse_a_loopback_host() {
        assertThatThrownBy(() -> cimdResolver.resolve("https://127.0.0.1/client.json"))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_CLIENT);
        assertThatThrownBy(() -> cimdResolver.resolve("https://localhost/client.json"))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_CLIENT);
    }

    @Test
    void should_refuse_a_private_site_local_host() {
        assertThatThrownBy(() -> cimdResolver.resolve("https://10.0.0.5/client.json"))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_CLIENT);
        assertThatThrownBy(() -> cimdResolver.resolve("https://192.168.1.10/client.json"))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_CLIENT);
    }

    @Test
    void should_refuse_a_link_local_host() {
        assertThatThrownBy(() -> cimdResolver.resolve("https://169.254.169.254/latest/meta-data"))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_CLIENT);
    }

    @Test
    void should_refuse_a_wildcard_and_a_multicast_host() {
        assertThatThrownBy(() -> cimdResolver.resolve("https://0.0.0.0/client.json"))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_CLIENT);
        assertThatThrownBy(() -> cimdResolver.resolve("https://224.0.0.1/client.json"))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_CLIENT);
    }

    @Test
    void should_refuse_an_ipv6_loopback_and_unique_local_host() {
        assertThatThrownBy(() -> cimdResolver.resolve("https://[::1]/client.json"))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_CLIENT);
        assertThatThrownBy(() -> cimdResolver.resolve("https://[fd00::1]/client.json"))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_CLIENT);
    }

    @Test
    void should_refuse_a_document_that_cannot_be_fetched() {
        assertThatThrownBy(() -> cimdResolver.resolve("https://192.0.2.1/client.json"))
                .isInstanceOf(BusinessException.class)
                .hasMessage(INVALID_CLIENT);
        verifyNoInteractions(oauthClientMetadataVoConverter);
    }
}

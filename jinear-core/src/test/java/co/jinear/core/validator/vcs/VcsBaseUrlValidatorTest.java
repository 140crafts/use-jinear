package co.jinear.core.validator.vcs;

import co.jinear.core.config.properties.VcsProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class VcsBaseUrlValidatorTest extends BaseTest {

    private VcsProperties vcsProperties;
    private VcsBaseUrlValidator vcsBaseUrlValidator;

    @BeforeEach
    void setUp() {
        vcsProperties = new VcsProperties();
        vcsBaseUrlValidator = new VcsBaseUrlValidator(vcsProperties);
    }

    @ParameterizedTest
    @ValueSource(strings = {"https://gitlab.com", "https://git.example.com:8443", "https://example.com/gitlab"})
    void should_accept_https_web_addresses(String baseUrl) {
        assertThatCode(() -> vcsBaseUrlValidator.validateBaseUrl(baseUrl)).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "http://gitlab.example.com",
            "gitlab.example.com",
            "ftp://gitlab.example.com",
            "file:///etc/passwd",
            "https://user:password@gitlab.example.com",
            "https://gitlab.example.com?a=b",
            "https://gitlab.example.com#fragment",
            "https://gitlab.example.com:99999",
            "https://git lab.example.com",
            "https://"
    })
    void should_refuse_other_addresses(String baseUrl) {
        assertThatThrownBy(() -> vcsBaseUrlValidator.validateBaseUrl(baseUrl))
                .isInstanceOf(BusinessException.class)
                .hasMessage("vcs.connection.base-url-invalid");
    }

    @Test
    void should_accept_plain_http_when_private_networks_are_allowed() {
        vcsProperties.setPrivateNetworkAccessEnabled(true);

        assertThatCode(() -> vcsBaseUrlValidator.validateBaseUrl("http://gitlab.internal")).doesNotThrowAnyException();
    }
}

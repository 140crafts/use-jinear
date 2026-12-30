package co.jinear.core.config.client.vcs;

import co.jinear.core.config.properties.VcsProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.springframework.http.HttpMethod;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.mock.http.client.MockClientHttpRequest;

import java.io.IOException;
import java.net.URI;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class VcsAddressGuardInterceptorTest extends BaseTest {

    private static final byte[] EMPTY_BODY = new byte[0];

    @Mock
    private ClientHttpRequestExecution clientHttpRequestExecution;

    private VcsProperties vcsProperties;
    private VcsAddressGuardInterceptor vcsAddressGuardInterceptor;

    @BeforeEach
    void setUp() {
        vcsProperties = new VcsProperties();
        vcsAddressGuardInterceptor = new VcsAddressGuardInterceptor(vcsProperties);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "https://localhost/api/v4",
            "https://127.0.0.1/api/v4",
            "https://10.0.0.5/api/v4",
            "https://172.17.0.1/api/v4",
            "https://192.168.1.10/api/v4",
            "https://169.254.169.254/latest/meta-data",
            "https://0.0.0.0/api/v4",
            "https://[::1]/api/v4",
            "https://[fd00::1]/api/v4",
            "https://[::ffff:10.0.0.5]/api/v4"
    })
    void should_refuse_an_address_that_is_not_public(String url) {
        MockClientHttpRequest request = new MockClientHttpRequest(HttpMethod.GET, URI.create(url));

        assertThatThrownBy(() -> vcsAddressGuardInterceptor.intercept(request, EMPTY_BODY, clientHttpRequestExecution))
                .isInstanceOf(BusinessException.class)
                .hasMessage("vcs.connection.private-address-not-allowed");
        verifyNoInteractions(clientHttpRequestExecution);
    }

    @Test
    void should_call_a_public_address() throws IOException {
        MockClientHttpRequest request = new MockClientHttpRequest(HttpMethod.GET, URI.create("https://93.184.216.34/api/v4"));

        vcsAddressGuardInterceptor.intercept(request, EMPTY_BODY, clientHttpRequestExecution);

        verify(clientHttpRequestExecution).execute(request, EMPTY_BODY);
    }

    @Test
    void should_call_a_private_address_when_the_instance_allows_it() throws IOException {
        vcsProperties.setPrivateNetworkAccessEnabled(true);
        MockClientHttpRequest request = new MockClientHttpRequest(HttpMethod.GET, URI.create("http://192.168.1.10/api/v4"));

        vcsAddressGuardInterceptor.intercept(request, EMPTY_BODY, clientHttpRequestExecution);

        verify(clientHttpRequestExecution).execute(request, EMPTY_BODY);
    }
}

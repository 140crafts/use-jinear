package co.jinear.core.service.session;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.vo.auth.RequestClientVo;
import co.jinear.ratelimiter.resolver.ClientIpResolver;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class RequestClientRetrieveServiceTest extends BaseTest {

    private static final String CLIENT_IP = "203.0.113.7";
    private static final String USER_AGENT = "Mozilla/5.0 (Macintosh)";

    @Mock
    private ClientIpResolver clientIpResolver;

    private RequestClientRetrieveService requestClientRetrieveService;

    @BeforeEach
    void setUp() {
        requestClientRetrieveService = new RequestClientRetrieveService(clientIpResolver);
    }

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void should_return_ip_and_user_agent_of_the_current_request() {
        MockHttpServletRequest request = givenCurrentRequest(USER_AGENT);
        when(clientIpResolver.resolveClientIp(request)).thenReturn(CLIENT_IP);

        RequestClientVo requestClientVo = requestClientRetrieveService.retrieveClientOfCurrentRequest();

        assertThat(requestClientVo.getRemoteAddr()).isEqualTo(CLIENT_IP);
        assertThat(requestClientVo.getUserAgent()).isEqualTo(USER_AGENT);
    }

    @Test
    void should_cut_values_that_are_longer_than_their_columns() {
        MockHttpServletRequest request = givenCurrentRequest("u".repeat(600));
        when(clientIpResolver.resolveClientIp(request)).thenReturn("1".repeat(300));

        RequestClientVo requestClientVo = requestClientRetrieveService.retrieveClientOfCurrentRequest();

        assertThat(requestClientVo.getRemoteAddr()).hasSize(255);
        assertThat(requestClientVo.getUserAgent()).hasSize(512);
    }

    @Test
    void should_return_an_empty_client_when_there_is_no_request() {
        RequestClientVo requestClientVo = requestClientRetrieveService.retrieveClientOfCurrentRequest();

        assertThat(requestClientVo.getRemoteAddr()).isNull();
        assertThat(requestClientVo.getUserAgent()).isNull();
        verifyNoInteractions(clientIpResolver);
    }

    private MockHttpServletRequest givenCurrentRequest(String userAgent) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(HttpHeaders.USER_AGENT, userAgent);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        return request;
    }
}

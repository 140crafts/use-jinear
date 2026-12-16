package co.jinear.core.system.util;

import co.jinear.core.configuration.BaseTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static org.assertj.core.api.Assertions.assertThat;

class HttpReqRespUtilsTest extends BaseTest {

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void should_answer_the_zero_address_without_a_request() {
        RequestContextHolder.resetRequestAttributes();

        assertThat(HttpReqRespUtils.getClientIpAddressIfServletRequestExist()).isEqualTo("0.0.0.0");
    }

    @Test
    void should_use_the_first_address_of_the_forwarded_for_header() {
        MockHttpServletRequest request = bindRequest();
        request.addHeader("X-Forwarded-For", "203.0.113.5, 10.0.0.1");

        assertThat(HttpReqRespUtils.getClientIpAddressIfServletRequestExist()).isEqualTo("203.0.113.5");
    }

    @Test
    void should_skip_a_header_with_the_value_unknown() {
        MockHttpServletRequest request = bindRequest();
        request.addHeader("X-Forwarded-For", "unknown");
        request.addHeader("Proxy-Client-IP", "198.51.100.7");

        assertThat(HttpReqRespUtils.getClientIpAddressIfServletRequestExist()).isEqualTo("198.51.100.7");
    }

    @Test
    void should_skip_an_empty_header() {
        MockHttpServletRequest request = bindRequest();
        request.addHeader("X-Forwarded-For", "");
        request.addHeader("WL-Proxy-Client-IP", "198.51.100.8");

        assertThat(HttpReqRespUtils.getClientIpAddressIfServletRequestExist()).isEqualTo("198.51.100.8");
    }

    @Test
    void should_prefer_the_earlier_header_candidate() {
        MockHttpServletRequest request = bindRequest();
        request.addHeader("REMOTE_ADDR", "192.0.2.9");
        request.addHeader("X-Forwarded-For", "203.0.113.5");

        assertThat(HttpReqRespUtils.getClientIpAddressIfServletRequestExist()).isEqualTo("203.0.113.5");
    }

    @Test
    void should_use_the_remote_address_when_no_header_is_present() {
        MockHttpServletRequest request = bindRequest();
        request.setRemoteAddr("192.0.2.44");

        assertThat(HttpReqRespUtils.getClientIpAddressIfServletRequestExist()).isEqualTo("192.0.2.44");
    }

    private MockHttpServletRequest bindRequest() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        return request;
    }
}

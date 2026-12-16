package co.jinear.core.converter.oauth;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.request.oauth.OauthAuthorizeRequest;
import co.jinear.core.model.vo.oauth.OauthAuthorizeRequestVo;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class OauthAuthorizeRequestVoConverterTest extends BaseTest {

    private final OauthAuthorizeRequestVoConverter oauthAuthorizeRequestVoConverter = Mappers.getMapper(OauthAuthorizeRequestVoConverter.class);

    @Test
    void should_map() {
        OauthAuthorizeRequest request = new OauthAuthorizeRequest();
        request.setResponse_type("code");
        request.setClient_id("client-1");
        request.setRedirect_uri("https://claude.ai/cb");
        request.setScope("tasks:read");
        request.setState("state-1");
        request.setCode_challenge("challenge");
        request.setCode_challenge_method("S256");
        request.setResource("https://api.jinear.test/mcp");

        OauthAuthorizeRequestVo vo = oauthAuthorizeRequestVoConverter.map(request);

        assertThat(vo.getResponseType()).isEqualTo("code");
        assertThat(vo.getClientId()).isEqualTo("client-1");
        assertThat(vo.getRedirectUri()).isEqualTo("https://claude.ai/cb");
        assertThat(vo.getScope()).isEqualTo("tasks:read");
        assertThat(vo.getState()).isEqualTo("state-1");
        assertThat(vo.getCodeChallenge()).isEqualTo("challenge");
        assertThat(vo.getCodeChallengeMethod()).isEqualTo("S256");
        assertThat(vo.getResource()).isEqualTo("https://api.jinear.test/mcp");
    }

    @Test
    void should_map_a_null_request_to_null() {
        OauthAuthorizeRequestVo vo = oauthAuthorizeRequestVoConverter.map(null);

        assertThat(vo).isNull();
    }
}

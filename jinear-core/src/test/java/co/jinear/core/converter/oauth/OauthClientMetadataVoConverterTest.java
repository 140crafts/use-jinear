package co.jinear.core.converter.oauth;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.request.oauth.OauthClientRegistrationRequest;
import co.jinear.core.model.vo.oauth.OauthClientMetadataVo;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class OauthClientMetadataVoConverterTest extends BaseTest {

    private final OauthClientMetadataVoConverter oauthClientMetadataVoConverter = Mappers.getMapper(OauthClientMetadataVoConverter.class);

    @Test
    void should_map() {
        OauthClientRegistrationRequest request = new OauthClientRegistrationRequest();
        request.setClientId("https://claude.ai/client.json");
        request.setClientName("Claude");
        request.setClientUri("https://claude.ai");
        request.setLogoUri("https://claude.ai/logo.png");
        request.setPolicyUri("https://claude.ai/policy");
        request.setTosUri("https://claude.ai/tos");
        request.setRedirectUris(List.of("https://claude.ai/cb", "http://localhost/cb"));
        request.setGrantTypes(List.of("authorization_code", "refresh_token"));
        request.setTokenEndpointAuthMethod("none");
        request.setSoftwareId("software-1");
        request.setSoftwareVersion("1.0");

        OauthClientMetadataVo vo = oauthClientMetadataVoConverter.map(request);

        assertThat(vo.getClientId()).isEqualTo("https://claude.ai/client.json");
        assertThat(vo.getClientName()).isEqualTo("Claude");
        assertThat(vo.getClientUri()).isEqualTo("https://claude.ai");
        assertThat(vo.getLogoUri()).isEqualTo("https://claude.ai/logo.png");
        assertThat(vo.getPolicyUri()).isEqualTo("https://claude.ai/policy");
        assertThat(vo.getTosUri()).isEqualTo("https://claude.ai/tos");
        assertThat(vo.getRedirectUris()).containsExactly("https://claude.ai/cb", "http://localhost/cb");
        assertThat(vo.getGrantTypes()).containsExactly("authorization_code", "refresh_token");
        assertThat(vo.getTokenEndpointAuthMethod()).isEqualTo("none");
        assertThat(vo.getSoftwareId()).isEqualTo("software-1");
        assertThat(vo.getSoftwareVersion()).isEqualTo("1.0");
    }

    @Test
    void should_map_a_null_request_to_null() {
        OauthClientMetadataVo vo = oauthClientMetadataVoConverter.map(null);

        assertThat(vo).isNull();
    }
}

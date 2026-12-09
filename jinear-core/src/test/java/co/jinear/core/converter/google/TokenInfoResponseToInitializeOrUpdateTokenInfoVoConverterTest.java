package co.jinear.core.converter.google;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.vo.google.InitializeOrUpdateTokenInfoVo;
import co.jinear.core.system.gcloud.auth.model.response.TokenInfoResponse;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class TokenInfoResponseToInitializeOrUpdateTokenInfoVoConverterTest extends BaseTest {

    @Test
    void should_map_the_identity_fields_the_flow_depends_on() {
        TokenInfoResponseToInitializeOrUpdateTokenInfoVoConverter converter = Mappers.getMapper(TokenInfoResponseToInitializeOrUpdateTokenInfoVoConverter.class);
        TokenInfoResponse response = new TokenInfoResponse();
        response.setAud("client-id");
        response.setSub("google-sub");
        response.setEmail("user@jinear.test");
        response.setEmailVerified("true");
        response.setName("Jinear User");
        response.setPicture("https://jinear.test/picture.png");
        response.setGivenName("Jinear");
        response.setFamilyName("User");
        response.setLocale("en");

        InitializeOrUpdateTokenInfoVo result = converter.convert(response);

        assertThat(result.getAud()).isEqualTo("client-id");
        assertThat(result.getSub()).isEqualTo("google-sub");
        assertThat(result.getEmail()).isEqualTo("user@jinear.test");
        assertThat(result.getEmailVerified()).isEqualTo("true");
        assertThat(result.getName()).isEqualTo("Jinear User");
        assertThat(result.getPicture()).isEqualTo("https://jinear.test/picture.png");
        assertThat(result.getGivenName()).isEqualTo("Jinear");
        assertThat(result.getFamilyName()).isEqualTo("User");
        assertThat(result.getLocale()).isEqualTo("en");
    }
}

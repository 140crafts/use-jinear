package co.jinear.core.converter.google;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.entity.google.GoogleUserInfo;
import co.jinear.core.model.vo.google.InitializeOrUpdateTokenInfoVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class InitializeOrUpdateTokenInfoVoToEntityConverterTest extends BaseTest {

    private InitializeOrUpdateTokenInfoVoToEntityConverter converter;

    @BeforeEach
    void setUp() {
        converter = new InitializeOrUpdateTokenInfoVoToEntityConverter();
    }

    @Test
    void should_map_every_field_into_a_new_entity_when_none_exists() {
        InitializeOrUpdateTokenInfoVo vo = buildVo();

        GoogleUserInfo result = converter.map(vo, Optional.empty());

        assertThat(result.getSub()).isEqualTo("google-sub");
        assertThat(result.getEmail()).isEqualTo("user@jinear.test");
        assertThat(result.getEmailVerified()).isEqualTo("true");
        assertThat(result.getName()).isEqualTo("Jinear User");
        assertThat(result.getPicture()).isEqualTo("https://jinear.test/picture.png");
        assertThat(result.getGivenName()).isEqualTo("Jinear");
        assertThat(result.getFamilyName()).isEqualTo("User");
        assertThat(result.getLocale()).isEqualTo("en");
    }

    @Test
    void should_overwrite_the_existing_entity_and_keep_its_id() {
        GoogleUserInfo existing = new GoogleUserInfo();
        existing.setGoogleUserInfoId("existing-id");
        existing.setName("Old Name");
        InitializeOrUpdateTokenInfoVo vo = buildVo();

        GoogleUserInfo result = converter.map(vo, Optional.of(existing));

        assertThat(result).isSameAs(existing);
        assertThat(result.getGoogleUserInfoId()).isEqualTo("existing-id");
        assertThat(result.getName()).isEqualTo("Jinear User");
    }

    private InitializeOrUpdateTokenInfoVo buildVo() {
        InitializeOrUpdateTokenInfoVo vo = new InitializeOrUpdateTokenInfoVo();
        vo.setSub("google-sub");
        vo.setEmail("user@jinear.test");
        vo.setEmailVerified("true");
        vo.setName("Jinear User");
        vo.setPicture("https://jinear.test/picture.png");
        vo.setGivenName("Jinear");
        vo.setFamilyName("User");
        vo.setLocale("en");
        return vo;
    }
}

package co.jinear.core.converter.account;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.request.account.InitializeResetPasswordRequest;
import co.jinear.core.model.vo.account.password.InitializeResetPasswordVo;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class InitializeResetPasswordVoConverterTest extends BaseTest {

    private static final String EMAIL = "user@jinear.test";

    private final InitializeResetPasswordVoConverter initializeResetPasswordVoConverter = Mappers.getMapper(InitializeResetPasswordVoConverter.class);

    @Test
    void should_map() {
        InitializeResetPasswordRequest initializeResetPasswordRequest = new InitializeResetPasswordRequest();
        initializeResetPasswordRequest.setEmail(EMAIL);
        initializeResetPasswordRequest.setLocale(LocaleType.TR);

        InitializeResetPasswordVo initializeResetPasswordVo = initializeResetPasswordVoConverter.map(initializeResetPasswordRequest);

        assertThat(initializeResetPasswordVo.getEmail()).isEqualTo(EMAIL);
        assertThat(initializeResetPasswordVo.getLocale()).isEqualTo(LocaleType.TR);
    }
}

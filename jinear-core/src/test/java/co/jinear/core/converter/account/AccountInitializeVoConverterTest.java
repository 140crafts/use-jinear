package co.jinear.core.converter.account;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.request.account.register.RegisterViaMailRequest;
import co.jinear.core.model.vo.account.AccountInitializeVo;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class AccountInitializeVoConverterTest extends BaseTest {

    private static final String EMAIL = "user@jinear.test";
    private static final String PASSWORD = "strong-password";

    private final AccountInitializeVoConverter accountInitializeVoConverter = Mappers.getMapper(AccountInitializeVoConverter.class);

    @Test
    void should_map_register_request_as_unconfirmed_account_with_initial_workspace() {
        RegisterViaMailRequest registerViaMailRequest = new RegisterViaMailRequest();
        registerViaMailRequest.setEmail(EMAIL);
        registerViaMailRequest.setPassword(PASSWORD);
        registerViaMailRequest.setLocale(LocaleType.TR);

        AccountInitializeVo accountInitializeVo = accountInitializeVoConverter.map(registerViaMailRequest);

        assertThat(accountInitializeVo.getEmail()).isEqualTo(EMAIL);
        assertThat(accountInitializeVo.getPassword()).isEqualTo(PASSWORD);
        assertThat(accountInitializeVo.getLocale()).isEqualTo(LocaleType.TR);
        assertThat(accountInitializeVo.getEmailConfirmed()).isFalse();
        assertThat(accountInitializeVo.getInitialWorkspaceCreationSkipped()).isFalse();
    }
}

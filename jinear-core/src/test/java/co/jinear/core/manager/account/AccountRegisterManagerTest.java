package co.jinear.core.manager.account;

import co.jinear.core.config.properties.MailProperties;
import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.account.AccountInitializeVoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.enumtype.management.InstanceFlagType;
import co.jinear.core.model.request.account.register.RegisterViaMailRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.vo.account.AccountInitializeVo;
import co.jinear.core.service.account.AccountInitializeService;
import co.jinear.core.service.management.InstanceFlagService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AccountRegisterManagerTest extends BaseTest {

    @Mock
    private AccountInitializeService accountInitializeService;
    @Mock
    private AccountInitializeVoConverter accountInitializeVoConverter;
    @Mock
    private InstanceFlagService instanceFlagService;

    private MailProperties mailProperties;
    private AccountRegisterManager accountRegisterManager;

    @BeforeEach
    void setUp() {
        mailProperties = new MailProperties();
        accountRegisterManager = new AccountRegisterManager(
                accountInitializeService,
                accountInitializeVoConverter,
                instanceFlagService,
                mailProperties
        );
    }

    @Test
    void should_register_account_waiting_for_confirmation_when_mail_is_configured() {
        mailProperties.setMailHost("smtp.real-host.com");

        Boolean emailConfirmed = registerAndCaptureEmailConfirmed();

        assertThat(emailConfirmed).isFalse();
    }

    @Test
    void should_register_confirmed_account_when_mail_host_is_the_installer_placeholder() {
        mailProperties.setMailHost("smtp.example.com");

        Boolean emailConfirmed = registerAndCaptureEmailConfirmed();

        assertThat(emailConfirmed).isTrue();
    }

    @Test
    void should_register_confirmed_account_when_mail_username_is_the_manual_setup_placeholder() {
        mailProperties.setMailHost("smtp.real-host.com");
        mailProperties.setMailUserName("change-me");

        Boolean emailConfirmed = registerAndCaptureEmailConfirmed();

        assertThat(emailConfirmed).isTrue();
    }

    @Test
    void should_register_confirmed_account_when_mail_host_is_blank() {
        mailProperties.setMailHost("");

        Boolean emailConfirmed = registerAndCaptureEmailConfirmed();

        assertThat(emailConfirmed).isTrue();
    }

    @Test
    void should_validate_register_flag_before_account_is_initialized() {
        mailProperties.setMailHost("");
        RegisterViaMailRequest registerViaMailRequest = new RegisterViaMailRequest();
        AccountInitializeVo accountInitializeVo = new AccountInitializeVo();
        when(accountInitializeVoConverter.map(registerViaMailRequest)).thenReturn(accountInitializeVo);

        BaseResponse response = accountRegisterManager.registerViaMail(registerViaMailRequest);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(instanceFlagService, accountInitializeVoConverter, accountInitializeService);
        inOrder.verify(instanceFlagService).validateFlagValueMatches(InstanceFlagType.REGISTER_WITH_MAIL, Boolean.TRUE);
        inOrder.verify(accountInitializeVoConverter).map(registerViaMailRequest);
        inOrder.verify(accountInitializeService).initializeAccount(accountInitializeVo);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_throw_exception_when_register_with_mail_is_disabled() {
        RegisterViaMailRequest registerViaMailRequest = new RegisterViaMailRequest();
        doThrow(new BusinessException("common.error.system.validation-fail")).when(instanceFlagService).validateFlagValueMatches(InstanceFlagType.REGISTER_WITH_MAIL, Boolean.TRUE);

        assertThatThrownBy(() -> accountRegisterManager.registerViaMail(registerViaMailRequest))
                .isInstanceOf(BusinessException.class)
                .hasMessage("common.error.system.validation-fail");

        verifyNoInteractions(accountInitializeVoConverter, accountInitializeService);
    }

    private Boolean registerAndCaptureEmailConfirmed() {
        RegisterViaMailRequest registerViaMailRequest = new RegisterViaMailRequest();
        when(accountInitializeVoConverter.map(registerViaMailRequest)).thenReturn(new AccountInitializeVo());

        accountRegisterManager.registerViaMail(registerViaMailRequest);

        ArgumentCaptor<AccountInitializeVo> captor = ArgumentCaptor.forClass(AccountInitializeVo.class);
        verify(accountInitializeService).initializeAccount(captor.capture());
        return captor.getValue().getEmailConfirmed();
    }
}

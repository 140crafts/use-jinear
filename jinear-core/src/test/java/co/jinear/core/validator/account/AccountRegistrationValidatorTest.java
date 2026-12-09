package co.jinear.core.validator.account;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.enumtype.management.InstanceFlagType;
import co.jinear.core.service.management.InstanceFlagService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

class AccountRegistrationValidatorTest extends BaseTest {

    @Mock
    private InstanceFlagService instanceFlagService;

    private AccountRegistrationValidator accountRegistrationValidator;

    @BeforeEach
    void setUp() {
        accountRegistrationValidator = new AccountRegistrationValidator(instanceFlagService);
    }

    @Test
    void should_allow_new_account_when_registration_is_open() {
        when(instanceFlagService.isEnabled(InstanceFlagType.REGISTER_WITH_MAIL)).thenReturn(Boolean.TRUE);

        assertThatCode(() -> accountRegistrationValidator.validateRegistrationIsOpen())
                .doesNotThrowAnyException();
    }

    @Test
    void should_refuse_new_account_when_registration_is_closed() {
        when(instanceFlagService.isEnabled(InstanceFlagType.REGISTER_WITH_MAIL)).thenReturn(Boolean.FALSE);

        assertThatThrownBy(() -> accountRegistrationValidator.validateRegistrationIsOpen())
                .isInstanceOf(BusinessException.class)
                .hasMessage("account.registration-closed");
    }
}

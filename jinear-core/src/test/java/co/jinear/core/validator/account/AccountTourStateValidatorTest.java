package co.jinear.core.validator.account;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.enumtype.account.AccountTourState;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AccountTourStateValidatorTest extends BaseTest {

    private final AccountTourStateValidator accountTourStateValidator = new AccountTourStateValidator();

    @ParameterizedTest
    @EnumSource(value = AccountTourState.class, names = {"COMPLETED", "SKIPPED"})
    void should_accept_the_states_that_end_the_tour(AccountTourState tourState) {
        assertThatCode(() -> accountTourStateValidator.validateAccountCanSet(tourState))
                .doesNotThrowAnyException();
    }

    @ParameterizedTest
    @EnumSource(value = AccountTourState.class, names = {"COMPLETED", "SKIPPED"}, mode = EnumSource.Mode.EXCLUDE)
    void should_refuse_every_other_state(AccountTourState tourState) {
        assertThatThrownBy(() -> accountTourStateValidator.validateAccountCanSet(tourState))
                .isInstanceOf(BusinessException.class)
                .hasMessage("common.error.system.validation-fail");
    }
}

package co.jinear.core.service.account;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.lock.LockedException;
import co.jinear.core.model.enumtype.lock.LockSourceType;
import co.jinear.core.service.lock.LockService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

class AccountLockServiceTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";

    @Mock
    private LockService lockService;

    private AccountLockService accountLockService;

    @BeforeEach
    void setUp() {
        accountLockService = new AccountLockService(lockService);
    }

    @Test
    void should_start_confirm_email_mail_cooldown_on_first_mail() {
        assertThatCode(() -> accountLockService.startConfirmEmailMailCooldown(ACCOUNT_ID))
                .doesNotThrowAnyException();

        verify(lockService).lock(ACCOUNT_ID, LockSourceType.ACCOUNT_CONFIRM_EMAIL_MAIL);
        verifyNoMoreInteractions(lockService);
    }

    @Test
    void should_reject_confirm_email_mail_during_cooldown() {
        doThrow(new LockedException(LockSourceType.ACCOUNT_CONFIRM_EMAIL_MAIL, ACCOUNT_ID))
                .when(lockService).lock(ACCOUNT_ID, LockSourceType.ACCOUNT_CONFIRM_EMAIL_MAIL);

        assertThatThrownBy(() -> accountLockService.startConfirmEmailMailCooldown(ACCOUNT_ID))
                .isInstanceOf(BusinessException.class)
                .hasMessage("account.confirm-email-mail-cooldown");
    }

    @Test
    void should_lock_account_for_password_reset() {
        accountLockService.lockAccountForPasswordReset(ACCOUNT_ID);

        verify(lockService).lock(ACCOUNT_ID, LockSourceType.ACCOUNT_PASSWORD_RESET);
        verifyNoMoreInteractions(lockService);
    }

    @Test
    void should_pass_locked_exception_through_when_password_reset_is_already_locked() {
        doThrow(new LockedException(LockSourceType.ACCOUNT_PASSWORD_RESET, ACCOUNT_ID))
                .when(lockService).lock(ACCOUNT_ID, LockSourceType.ACCOUNT_PASSWORD_RESET);

        assertThatThrownBy(() -> accountLockService.lockAccountForPasswordReset(ACCOUNT_ID))
                .isInstanceOf(LockedException.class);
    }

    @Test
    void should_unlock_account_for_password_reset() {
        accountLockService.unlockAccountForPasswordReset(ACCOUNT_ID);

        verify(lockService).unlock(ACCOUNT_ID, LockSourceType.ACCOUNT_PASSWORD_RESET);
        verifyNoMoreInteractions(lockService);
    }
}

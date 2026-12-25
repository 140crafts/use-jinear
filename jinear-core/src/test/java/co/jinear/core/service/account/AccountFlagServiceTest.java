package co.jinear.core.service.account;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.entity.account.AccountFlag;
import co.jinear.core.model.enumtype.account.AccountFlagType;
import co.jinear.core.model.enumtype.account.AccountTourState;
import co.jinear.core.repository.AccountFlagRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AccountFlagServiceTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";

    @Mock
    private AccountFlagRepository accountFlagRepository;

    private AccountFlagService accountFlagService;

    @BeforeEach
    void setUp() {
        accountFlagService = new AccountFlagService(accountFlagRepository);
    }

    @Test
    void should_create_the_flag_when_the_account_has_none() {
        when(accountFlagRepository.findByAccountIdAndFlagType(ACCOUNT_ID, AccountFlagType.TOUR_STATE)).thenReturn(Optional.empty());

        accountFlagService.setTourState(ACCOUNT_ID, AccountTourState.WAITING);

        ArgumentCaptor<AccountFlag> accountFlagCaptor = ArgumentCaptor.forClass(AccountFlag.class);
        verify(accountFlagRepository).save(accountFlagCaptor.capture());
        AccountFlag saved = accountFlagCaptor.getValue();
        assertThat(saved.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(saved.getFlagType()).isEqualTo(AccountFlagType.TOUR_STATE);
        assertThat(saved.getFlagValue()).isEqualTo(AccountTourState.WAITING.getValue());
    }

    @Test
    void should_update_the_existing_flag() {
        AccountFlag accountFlag = new AccountFlag();
        when(accountFlagRepository.findByAccountIdAndFlagType(ACCOUNT_ID, AccountFlagType.TOUR_STATE)).thenReturn(Optional.of(accountFlag));

        accountFlagService.setTourState(ACCOUNT_ID, AccountTourState.SKIPPED);

        verify(accountFlagRepository).save(accountFlag);
        assertThat(accountFlag.getFlagValue()).isEqualTo(AccountTourState.SKIPPED.getValue());
    }
}

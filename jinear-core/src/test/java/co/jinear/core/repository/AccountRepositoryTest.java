package co.jinear.core.repository;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.account.Account;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/account_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/account_repository_revert.sql")
class AccountRepositoryTest extends BaseJpaTest {

    private static final String OLD_ACCOUNT_ID = "jpa-auth-account-old";
    private static final String MIDDLE_ACCOUNT_ID = "jpa-auth-account-middle";
    private static final String NEW_ACCOUNT_ID = "jpa-auth-account-new";
    private static final String GHOST_ACCOUNT_ID = "jpa-auth-account-ghost";
    private static final String PASSIVE_ACCOUNT_ID = "jpa-auth-account-passive";

    @Autowired
    private AccountRepository accountRepository;

    @Test
    void should_find_active_account_by_email() {
        Optional<Account> account = accountRepository.findByEmailAndPassiveIdIsNull("old@jinear.test");

        assertThat(account).map(Account::getAccountId).contains(OLD_ACCOUNT_ID);
    }

    @Test
    void should_not_find_ghost_or_passive_account_by_email() {
        Optional<Account> ghost = accountRepository.findByEmailAndPassiveIdIsNull("ghost@jinear.test");
        Optional<Account> passive = accountRepository.findByEmailAndPassiveIdIsNull("passive@jinear.test");

        assertThat(ghost).isEmpty();
        assertThat(passive).isEmpty();
    }

    @Test
    void should_find_account_by_id_only_when_not_passive() {
        Optional<Account> active = accountRepository.findByAccountIdAndPassiveIdIsNull(GHOST_ACCOUNT_ID);
        Optional<Account> passive = accountRepository.findByAccountIdAndPassiveIdIsNull(PASSIVE_ACCOUNT_ID);
        Long activeCount = accountRepository.countAllByAccountIdAndPassiveIdIsNull(OLD_ACCOUNT_ID);
        Long passiveCount = accountRepository.countAllByAccountIdAndPassiveIdIsNull(PASSIVE_ACCOUNT_ID);

        assertThat(active).isPresent();
        assertThat(passive).isEmpty();
        assertThat(activeCount).isEqualTo(1L);
        assertThat(passiveCount).isZero();
    }

    @Test
    void should_retrieve_requested_accounts_without_passive_ones() {
        List<Account> accounts = accountRepository.findAllByAccountIdIsInAndPassiveIdIsNull(List.of(OLD_ACCOUNT_ID, GHOST_ACCOUNT_ID, PASSIVE_ACCOUNT_ID));

        assertThat(accounts)
                .extracting(Account::getAccountId)
                .containsExactlyInAnyOrder(OLD_ACCOUNT_ID, GHOST_ACCOUNT_ID);
    }

    @Test
    void should_page_real_accounts_newest_first_without_ghost_and_passive_accounts() {
        Page<Account> firstPage = accountRepository.findAllByGhostFalseAndPassiveIdIsNullOrderByCreatedDateDesc(PageRequest.of(0, 2));
        Page<Account> secondPage = accountRepository.findAllByGhostFalseAndPassiveIdIsNullOrderByCreatedDateDesc(PageRequest.of(1, 2));
        Long count = accountRepository.countAllByGhostFalseAndPassiveIdIsNull();

        assertThat(firstPage.getContent())
                .extracting(Account::getAccountId)
                .containsExactly(NEW_ACCOUNT_ID, MIDDLE_ACCOUNT_ID);
        assertThat(secondPage.getContent())
                .extracting(Account::getAccountId)
                .containsExactly(OLD_ACCOUNT_ID);
        assertThat(firstPage.getTotalElements()).isEqualTo(3L);
        assertThat(count).isEqualTo(3L);
    }

    @Test
    void should_update_email_confirmed_only_for_active_account() {
        accountRepository.updateEmailConfirmed(OLD_ACCOUNT_ID, true);
        accountRepository.updateEmailConfirmed(PASSIVE_ACCOUNT_ID, true);

        assertThat(testEntityManager.find(Account.class, OLD_ACCOUNT_ID).getEmailConfirmed()).isTrue();
        assertThat(testEntityManager.find(Account.class, PASSIVE_ACCOUNT_ID).getEmailConfirmed()).isFalse();
    }

    @Test
    void should_update_email_and_email_confirmed_only_for_active_account() {
        accountRepository.updateEmailConfirmed(OLD_ACCOUNT_ID, true);
        accountRepository.updateEmailAndEmailConfirmed(OLD_ACCOUNT_ID, "renewed@jinear.test", false);
        accountRepository.updateEmailAndEmailConfirmed(PASSIVE_ACCOUNT_ID, "renewed-passive@jinear.test", false);

        Account updatedAccount = testEntityManager.find(Account.class, OLD_ACCOUNT_ID);
        Account passiveAccount = testEntityManager.find(Account.class, PASSIVE_ACCOUNT_ID);
        assertThat(updatedAccount.getEmail()).isEqualTo("renewed@jinear.test");
        assertThat(updatedAccount.getEmailConfirmed()).isFalse();
        assertThat(passiveAccount.getEmail()).isEqualTo("passive@jinear.test");
    }

    @Test
    void should_update_locale_type_only_for_active_account() {
        accountRepository.updateLocaleType(OLD_ACCOUNT_ID, LocaleType.TR);
        accountRepository.updateLocaleType(PASSIVE_ACCOUNT_ID, LocaleType.TR);

        assertThat(testEntityManager.find(Account.class, OLD_ACCOUNT_ID).getLocaleType()).isEqualTo(LocaleType.TR);
        assertThat(testEntityManager.find(Account.class, PASSIVE_ACCOUNT_ID).getLocaleType()).isEqualTo(LocaleType.EN);
    }

    @Test
    void should_update_time_zone_only_for_active_account() {
        accountRepository.updateTimeZone(OLD_ACCOUNT_ID, "Europe/Istanbul");
        accountRepository.updateTimeZone(PASSIVE_ACCOUNT_ID, "Europe/Istanbul");

        assertThat(testEntityManager.find(Account.class, OLD_ACCOUNT_ID).getTimeZone()).isEqualTo("Europe/Istanbul");
        assertThat(testEntityManager.find(Account.class, PASSIVE_ACCOUNT_ID).getTimeZone()).isEqualTo("UTC");
    }

    @Test
    void should_make_account_ghost_and_clear_email() {
        accountRepository.updateGhostAndEmailAsEmpty(OLD_ACCOUNT_ID);
        accountRepository.updateGhostAndEmailAsEmpty(PASSIVE_ACCOUNT_ID);

        Account ghosted = testEntityManager.find(Account.class, OLD_ACCOUNT_ID);
        Account passive = testEntityManager.find(Account.class, PASSIVE_ACCOUNT_ID);
        assertThat(ghosted.getGhost()).isTrue();
        assertThat(ghosted.getEmail()).isEmpty();
        assertThat(passive.getGhost()).isFalse();
        assertThat(passive.getEmail()).isEqualTo("passive@jinear.test");
        assertThat(accountRepository.findByEmailAndPassiveIdIsNull("old@jinear.test")).isEmpty();
    }
}

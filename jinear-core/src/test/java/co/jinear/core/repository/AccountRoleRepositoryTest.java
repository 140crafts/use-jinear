package co.jinear.core.repository;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.account.AccountRole;
import co.jinear.core.model.enumtype.account.RoleType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/account_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/account_repository_revert.sql")
class AccountRoleRepositoryTest extends BaseJpaTest {

    @Autowired
    private AccountRoleRepository accountRoleRepository;

    @Test
    void should_retrieve_role_holders_without_passive_roles_and_passive_accounts() {
        List<AccountRole> admins = accountRoleRepository.findAllByRoleAndPassiveIdIsNullAndAccount_PassiveIdIsNull(RoleType.ADMIN);

        assertThat(admins)
                .extracting(AccountRole::getAccountRoleId)
                .containsExactlyInAnyOrder(9201L, 9204L);
    }

    @Test
    void should_retrieve_active_roles_of_account() {
        List<AccountRole> oldAccountRoles = accountRoleRepository.findAllByAccountIdAndPassiveIdIsNull("jpa-auth-account-old");
        List<AccountRole> newAccountRoles = accountRoleRepository.findAllByAccountIdAndPassiveIdIsNull("jpa-auth-account-new");

        assertThat(oldAccountRoles)
                .extracting(AccountRole::getRole)
                .containsExactlyInAnyOrder(RoleType.USER, RoleType.ADMIN);
        assertThat(newAccountRoles).isEmpty();
    }

    @Test
    void should_find_active_role_of_account_by_type() {
        Optional<AccountRole> active = accountRoleRepository.findByAccountIdAndRoleAndPassiveIdIsNull("jpa-auth-account-old", RoleType.ADMIN);
        Optional<AccountRole> passive = accountRoleRepository.findByAccountIdAndRoleAndPassiveIdIsNull("jpa-auth-account-new", RoleType.ADMIN);
        Optional<AccountRole> missing = accountRoleRepository.findByAccountIdAndRoleAndPassiveIdIsNull("jpa-auth-account-middle", RoleType.USER);

        assertThat(active).map(AccountRole::getAccountRoleId).contains(9201L);
        assertThat(passive).isEmpty();
        assertThat(missing).isEmpty();
    }
}

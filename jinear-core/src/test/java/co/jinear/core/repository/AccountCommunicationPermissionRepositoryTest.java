package co.jinear.core.repository;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.account.AccountCommunicationPermission;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.jdbc.Sql;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/account_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/account_repository_revert.sql")
class AccountCommunicationPermissionRepositoryTest extends BaseJpaTest {

    @Autowired
    private AccountCommunicationPermissionRepository accountCommunicationPermissionRepository;

    @Test
    void should_find_only_active_permissions_of_account() {
        Optional<AccountCommunicationPermission> active = accountCommunicationPermissionRepository.findByAccountIdAndPassiveIdIsNull("jpa-auth-account-old");
        Optional<AccountCommunicationPermission> passive = accountCommunicationPermissionRepository.findByAccountIdAndPassiveIdIsNull("jpa-auth-account-new");

        assertThat(active).map(AccountCommunicationPermission::getAccountCommunicationPermissionId).contains("jpa-auth-permission-old");
        assertThat(passive).isEmpty();
    }
}

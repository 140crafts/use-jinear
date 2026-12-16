package co.jinear.core.repository;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.account.AccountPassword;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.jdbc.Sql;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/account_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/account_repository_revert.sql")
class AccountPasswordRepositoryTest extends BaseJpaTest {

    @Autowired
    private AccountPasswordRepository accountPasswordRepository;

    @Test
    void should_find_only_active_password_of_account() {
        Optional<AccountPassword> active = accountPasswordRepository.findByAccountIdAndPassiveIdIsNull("jpa-auth-account-old");
        Optional<AccountPassword> passive = accountPasswordRepository.findByAccountIdAndPassiveIdIsNull("jpa-auth-account-new");

        assertThat(active).map(AccountPassword::getPassword).contains("jpa-hash-old");
        assertThat(passive).isEmpty();
    }
}

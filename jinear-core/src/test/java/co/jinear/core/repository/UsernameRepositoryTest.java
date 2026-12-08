package co.jinear.core.repository;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.username.Username;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.jdbc.Sql;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/account_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/account_repository_revert.sql")
class UsernameRepositoryTest extends BaseJpaTest {

    @Autowired
    private UsernameRepository usernameRepository;

    @Test
    void should_find_username_by_exact_handle() {
        Optional<Username> existing = usernameRepository.findByUsername("jpa-old");
        Optional<Username> missing = usernameRepository.findByUsername("jpa-missing");

        assertThat(existing).map(Username::getRelatedObjectId).contains("jpa-auth-account-old");
        assertThat(missing).isEmpty();
    }

    @Test
    void should_count_only_active_usernames_of_related_object() {
        Long activeCount = usernameRepository.countAllByRelatedObjectIdAndPassiveIdIsNull("jpa-auth-account-old");
        Long passiveCount = usernameRepository.countAllByRelatedObjectIdAndPassiveIdIsNull("jpa-auth-account-new");

        assertThat(activeCount).isEqualTo(1L);
        assertThat(passiveCount).isZero();
    }
}

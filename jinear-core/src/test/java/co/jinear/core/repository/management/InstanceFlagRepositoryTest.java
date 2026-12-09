package co.jinear.core.repository.management;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.management.InstanceFlag;
import co.jinear.core.model.enumtype.management.InstanceFlagType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/jpa_instance_flag_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/jpa_instance_flag_revert.sql")
class InstanceFlagRepositoryTest extends BaseJpaTest {

    @Autowired
    private InstanceFlagRepository instanceFlagRepository;

    @Test
    void should_list_active_flags_ordered_by_flag_id_without_deleted_flags() {
        List<InstanceFlag> flags = instanceFlagRepository.findAllByPassiveIdIsNullOrderByInstanceFlagId();

        assertThat(flags)
                .extracting(InstanceFlag::getInstanceFlagId)
                .containsExactly("jpa-flag-a", "jpa-flag-b");
    }

    @Test
    void should_find_a_flag_by_its_type_through_the_converter() {
        Optional<InstanceFlag> flag = instanceFlagRepository.findFirstByFlagType(InstanceFlagType.FORGOT_PASSWORD);

        assertThat(flag).isPresent();
        assertThat(flag.get().getInstanceFlagId()).isEqualTo("jpa-flag-b");
        assertThat(flag.get().getFlagValue()).isEqualTo("false");
    }

    @Test
    void should_not_find_a_flag_type_that_is_not_stored() {
        Optional<InstanceFlag> flag = instanceFlagRepository.findFirstByFlagType(InstanceFlagType.MCP_SERVER);

        assertThat(flag).isEmpty();
    }

    @Test
    void should_still_find_a_deleted_flag_by_type() {
        Optional<InstanceFlag> flag = instanceFlagRepository.findFirstByFlagType(InstanceFlagType.SIGN_IN_WITH_APPLE);

        assertThat(flag).isPresent();
        assertThat(flag.get().getPassiveId()).isEqualTo("jpa-passive");
    }

    @Test
    void should_store_the_database_value_of_the_flag_type() {
        InstanceFlag stored = instanceFlagRepository.findById("jpa-flag-a").orElseThrow();
        stored.setFlagType(InstanceFlagType.WORKSPACE_INIT);
        instanceFlagRepository.saveAndFlush(stored);
        testEntityManager.clear();

        InstanceFlag reloaded = instanceFlagRepository.findById("jpa-flag-a").orElseThrow();

        assertThat(reloaded.getFlagType()).isEqualTo(InstanceFlagType.WORKSPACE_INIT);
    }
}

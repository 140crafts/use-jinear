package co.jinear.core.repository.management;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.management.InstanceInfo;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.jdbc.Sql;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class InstanceInfoRepositoryTest extends BaseJpaTest {

    @Autowired
    private InstanceInfoRepository instanceInfoRepository;

    @Test
    @Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/jpa_instance_info_add.sql")
    @Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/jpa_instance_info_revert.sql")
    void should_find_the_oldest_active_instance_info() {
        Optional<InstanceInfo> info = instanceInfoRepository.findFirstByPassiveIdIsNullOrderByCreatedDateAsc();

        assertThat(info).isPresent();
        assertThat(info.get().getInstanceInfoId()).isEqualTo("jpa-info-old");
        assertThat(info.get().getTelemetryInstanceId()).isEqualTo("jpa-telemetry-old");
    }

    @Test
    void should_find_nothing_when_no_instance_info_is_stored() {
        Optional<InstanceInfo> info = instanceInfoRepository.findFirstByPassiveIdIsNullOrderByCreatedDateAsc();

        assertThat(info).isEmpty();
    }
}

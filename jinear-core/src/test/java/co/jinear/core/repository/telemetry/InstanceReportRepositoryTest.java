package co.jinear.core.repository.telemetry;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.telemetry.InstanceReport;
import co.jinear.core.model.enumtype.telemetry.SizeBucket;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.jdbc.Sql;

import java.time.ZonedDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/jpa_instance_report_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/jpa_instance_report_revert.sql")
class InstanceReportRepositoryTest extends BaseJpaTest {

    @Autowired
    private InstanceReportRepository instanceReportRepository;

    @Test
    void should_find_the_active_report_of_an_instance() {
        Optional<InstanceReport> report = instanceReportRepository.findByInstanceIdAndPassiveIdIsNull("jpa-instance-1");

        assertThat(report).isPresent();
        assertThat(report.get().getInstanceReportId()).isEqualTo("jpa-report-active");
        assertThat(report.get().getUsageShared()).isTrue();
    }

    @Test
    void should_not_find_the_deleted_report_of_an_instance() {
        Optional<InstanceReport> report = instanceReportRepository.findByInstanceIdAndPassiveIdIsNull("jpa-instance-2");

        assertThat(report).isEmpty();
    }

    @Test
    void should_not_find_the_report_of_an_unknown_instance() {
        Optional<InstanceReport> report = instanceReportRepository.findByInstanceIdAndPassiveIdIsNull("unknown");

        assertThat(report).isEmpty();
    }

    @Test
    void should_store_size_buckets_by_name() {
        InstanceReport report = new InstanceReport();
        report.setInstanceId("jpa-instance-3");
        report.setVersion("v0.1.5");
        report.setLastReportDate(ZonedDateTime.parse("2026-02-01T10:00:00Z"));
        report.setUsageShared(Boolean.TRUE);
        report.setAccountsBucket(SizeBucket.SIX_TO_TWENTY_FIVE);
        report.setTasksCreatedLast30DaysBucket(SizeBucket.OVER_FIVE_HUNDRED);
        instanceReportRepository.saveAndFlush(report);
        testEntityManager.clear();

        InstanceReport reloaded = instanceReportRepository.findByInstanceIdAndPassiveIdIsNull("jpa-instance-3").orElseThrow();

        assertThat(reloaded.getAccountsBucket()).isEqualTo(SizeBucket.SIX_TO_TWENTY_FIVE);
        assertThat(reloaded.getTasksCreatedLast30DaysBucket()).isEqualTo(SizeBucket.OVER_FIVE_HUNDRED);
        assertThat(reloaded.getLastReportDate().toInstant()).isEqualTo(ZonedDateTime.parse("2026-02-01T10:00:00Z").toInstant());
        instanceReportRepository.deleteById(reloaded.getInstanceReportId());
    }
}

package co.jinear.core.repository.mcp;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.mcp.McpUsageDaily;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.jdbc.Sql;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/mcp_usage_daily_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/mcp_usage_daily_repository_revert.sql")
class McpUsageDailyRepositoryTest extends BaseJpaTest {

    private static final LocalDate SECOND_DAY = LocalDate.of(2026, 1, 2);

    @Autowired
    private McpUsageDailyRepository mcpUsageDailyRepository;

    @Test
    void should_find_the_active_rows_from_the_given_date_on() {
        List<McpUsageDaily> rows = mcpUsageDailyRepository.findAllByUsageDateGreaterThanEqualAndPassiveIdIsNull(SECOND_DAY);

        assertThat(rows).extracting(McpUsageDaily::getMcpUsageDailyId)
                .containsExactlyInAnyOrder("jpa-mcp-daily-2", "jpa-mcp-daily-3", "jpa-mcp-daily-5");
    }

    @Test
    void should_find_only_the_active_rows_of_the_workspace_from_the_given_date_on() {
        List<McpUsageDaily> rows = mcpUsageDailyRepository.findAllByUsageDateGreaterThanEqualAndWorkspaceIdAndPassiveIdIsNull(SECOND_DAY, "jpa-workspace");

        assertThat(rows).extracting(McpUsageDaily::getMcpUsageDailyId).containsExactly("jpa-mcp-daily-3");
        assertThat(rows.getFirst().getCallCount()).isEqualTo(6L);
        assertThat(rows.getFirst().getErrorCount()).isEqualTo(2L);
        assertThat(rows.getFirst().getTotalDurationMs()).isEqualTo(600L);
    }

    @Test
    void should_tell_whether_a_date_is_already_rolled_up() {
        boolean firstDayExists = mcpUsageDailyRepository.existsByUsageDate(LocalDate.of(2026, 1, 1));
        boolean dayBeforeExists = mcpUsageDailyRepository.existsByUsageDate(LocalDate.of(2025, 12, 31));

        assertThat(firstDayExists).isTrue();
        assertThat(dayBeforeExists).isFalse();
    }
}

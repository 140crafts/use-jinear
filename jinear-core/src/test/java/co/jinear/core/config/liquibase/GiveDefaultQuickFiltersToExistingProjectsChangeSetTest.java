package co.jinear.core.config.liquibase;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.converter.task.quickfilter.TaskQuickFilterDtoConverterImpl;
import co.jinear.core.converter.task.quickfilter.TaskQuickFilterEntityConverterImpl;
import co.jinear.core.converter.task.quickfilter.TaskQuickFilterValueConverter;
import co.jinear.core.converter.task.quickfilter.TaskQuickFilterValueDtoConverterImpl;
import co.jinear.core.model.dto.task.quickfilter.TaskQuickFilterDto;
import co.jinear.core.service.passive.PassiveService;
import co.jinear.core.service.task.quickfilter.TaskQuickFilterOperationService;
import co.jinear.core.service.task.quickfilter.TaskQuickFilterRetrieveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@Import({TaskQuickFilterOperationService.class, TaskQuickFilterRetrieveService.class, TaskQuickFilterEntityConverterImpl.class, TaskQuickFilterValueConverter.class, TaskQuickFilterDtoConverterImpl.class, TaskQuickFilterValueDtoConverterImpl.class, PassiveService.class})
@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_CLASS, statements = "CREATE ALIAS IF NOT EXISTS gen_random_uuid FOR \"java.util.UUID.randomUUID\"")
@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/project_member_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/project_member_repository_revert.sql")
class GiveDefaultQuickFiltersToExistingProjectsChangeSetTest extends BaseJpaTest {

    private static final String CHANGELOG_PATH = "db/changelog/changes/changelog-v32.xml";
    private static final String CHANGESET_ID = "jin-696-give-default-quick-filters-to-existing-projects";

    @Autowired
    private TaskQuickFilterOperationService taskQuickFilterOperationService;
    @Autowired
    private TaskQuickFilterRetrieveService taskQuickFilterRetrieveService;

    @BeforeEach
    void runChangeSetSql() throws Exception {
        List<String> statements = ChangeSetSqlReader.readStatements(CHANGELOG_PATH, CHANGESET_ID);
        statements.forEach(this::executeStatement);
    }

    @Test
    void should_give_existing_project_the_same_quick_filters_as_a_new_project() {
        taskQuickFilterOperationService.initializeDefaultQuickFiltersOfNewProject("jpa-qf-workspace", "jpa-qf-new-project");

        List<TaskQuickFilterDto> quickFiltersOfExistingProject = taskQuickFilterRetrieveService.retrieveQuickFiltersOfProjectInOrder("jpa-tm-project-a");
        List<TaskQuickFilterDto> quickFiltersOfNewProject = taskQuickFilterRetrieveService.retrieveQuickFiltersOfProjectInOrder("jpa-qf-new-project");

        assertThat(quickFiltersOfExistingProject).hasSize(6);
        assertThat(quickFiltersOfExistingProject)
                .extracting(this::toComparableText)
                .containsExactlyElementsOf(quickFiltersOfNewProject.stream().map(this::toComparableText).toList());
        assertThat(quickFiltersOfExistingProject)
                .extracting(TaskQuickFilterDto::getTaskQuickFilterId)
                .doesNotHaveDuplicates()
                .allSatisfy(taskQuickFilterId -> assertThat(taskQuickFilterId).hasSize(26));
    }

    @Test
    void should_give_quick_filters_to_archived_project_but_not_to_removed_project() {
        assertThat(taskQuickFilterRetrieveService.countQuickFiltersOfProject("jpa-tm-project-archived")).isEqualTo(6L);
        assertThat(taskQuickFilterRetrieveService.countQuickFiltersOfProject("jpa-tm-project-removed")).isZero();
    }

    private String toComparableText(TaskQuickFilterDto taskQuickFilterDto) {
        return "%s %s %s %s %s".formatted(
                taskQuickFilterDto.getQuickFilterType(),
                taskQuickFilterDto.getOrder(),
                taskQuickFilterDto.getIsHidden(),
                taskQuickFilterDto.getCriteria().getRelativeTimespan(),
                Set.copyOf(taskQuickFilterDto.getCriteria().getWorkflowStateGroups()).stream().sorted().toList());
    }

    private void executeStatement(String statement) {
        testEntityManager.getEntityManager()
                .createNativeQuery(statement)
                .executeUpdate();
    }
}

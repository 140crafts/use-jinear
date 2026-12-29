package co.jinear.core.service.task.quickfilter;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.converter.task.quickfilter.TaskQuickFilterDtoConverterImpl;
import co.jinear.core.converter.task.quickfilter.TaskQuickFilterEntityConverterImpl;
import co.jinear.core.converter.task.quickfilter.TaskQuickFilterValueConverter;
import co.jinear.core.converter.task.quickfilter.TaskQuickFilterValueDtoConverterImpl;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.task.quickfilter.TaskQuickFilterDto;
import co.jinear.core.model.entity.task.TaskQuickFilter;
import co.jinear.core.model.entity.task.TaskQuickFilterValue;
import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
import co.jinear.core.model.enumtype.task.TaskQuickFilterRelativeTimespan;
import co.jinear.core.model.enumtype.task.TaskQuickFilterType;
import co.jinear.core.model.vo.task.quickfilter.TaskQuickFilterCriteriaVo;
import co.jinear.core.model.vo.task.quickfilter.TaskQuickFilterInitializeVo;
import co.jinear.core.service.passive.PassiveService;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

@Import({TaskQuickFilterOperationService.class, TaskQuickFilterRetrieveService.class, TaskQuickFilterEntityConverterImpl.class, TaskQuickFilterValueConverter.class, TaskQuickFilterDtoConverterImpl.class, TaskQuickFilterValueDtoConverterImpl.class, PassiveService.class})
class TaskQuickFilterOperationServiceTest extends BaseJpaTest {

    private static final String WORKSPACE_ID = "jpa-qf-workspace";
    private static final String PROJECT_ID = "jpa-qf-project";
    private static final String OTHER_PROJECT_ID = "jpa-qf-project-other";
    private static final String ACCOUNT_ID = "jpa-qf-account";

    @Autowired
    private TaskQuickFilterOperationService taskQuickFilterOperationService;
    @Autowired
    private TaskQuickFilterRetrieveService taskQuickFilterRetrieveService;

    @AfterEach
    void tearDown() {
        Statistics statistics = retrieveStatistics();
        statistics.setStatisticsEnabled(false);
    }

    @Test
    void should_give_a_new_project_the_default_quick_filters_in_order() {
        taskQuickFilterOperationService.initializeDefaultQuickFiltersOfNewProject(WORKSPACE_ID, PROJECT_ID);

        List<TaskQuickFilterDto> quickFilters = taskQuickFilterRetrieveService.retrieveQuickFiltersOfProjectInOrder(PROJECT_ID);
        assertThat(quickFilters)
                .extracting(TaskQuickFilterDto::getQuickFilterType, TaskQuickFilterDto::getOrder, quickFilter -> quickFilter.getCriteria().getRelativeTimespan())
                .containsExactly(
                        tuple(TaskQuickFilterType.THIS_WEEK, 0, TaskQuickFilterRelativeTimespan.THIS_WEEK),
                        tuple(TaskQuickFilterType.THIS_MONTH, 1, TaskQuickFilterRelativeTimespan.THIS_MONTH),
                        tuple(TaskQuickFilterType.ACTIVE, 2, null),
                        tuple(TaskQuickFilterType.UNDONE, 3, null),
                        tuple(TaskQuickFilterType.BACKLOG, 4, null),
                        tuple(TaskQuickFilterType.ARCHIVED, 5, null));
        assertThat(quickFilters.get(2).getCriteria().getWorkflowStateGroups())
                .containsExactlyInAnyOrder(ProjectWorkflowStateGroup.NOT_STARTED, ProjectWorkflowStateGroup.STARTED);
        assertThat(quickFilters.get(5).getCriteria().getWorkflowStateGroups())
                .containsExactlyInAnyOrder(ProjectWorkflowStateGroup.COMPLETED, ProjectWorkflowStateGroup.CANCELLED);
        assertThat(quickFilters).extracting(TaskQuickFilterDto::getName).containsOnlyNulls();
        assertThat(quickFilters).extracting(TaskQuickFilterDto::getIsHidden).containsOnly(false);
    }

    @Test
    void should_add_a_new_quick_filter_at_the_end_with_trimmed_name() {
        initialize(PROJECT_ID, "First");
        initialize(OTHER_PROJECT_ID, "Of another project");

        TaskQuickFilterDto created = initialize(PROJECT_ID, "  Assigned to me  ");

        assertThat(created.getName()).isEqualTo("Assigned to me");
        assertThat(created.getOrder()).isEqualTo(1);
        assertThat(created.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(created.getQuickFilterType()).isEqualTo(TaskQuickFilterType.USER_DEFINED);
        assertThat(created.getIsHidden()).isFalse();
        assertThat(created.getCriteria().getAssigneesIncludeCurrentAccount()).isTrue();
    }

    @Test
    void should_refuse_name_that_another_quick_filter_of_the_project_has() {
        initialize(PROJECT_ID, "Urgent");
        TaskQuickFilterDto other = initialize(PROJECT_ID, "Later");
        initialize(OTHER_PROJECT_ID, "Later in other project");

        assertRefusedWith(() -> initialize(PROJECT_ID, "URGENT"), "task.quick-filter.name-taken");
        assertRefusedWith(() -> taskQuickFilterOperationService.updateName(other.getTaskQuickFilterId(), "urgent "), "task.quick-filter.name-taken");
    }

    @Test
    void should_accept_own_name_in_another_letter_case_and_name_of_a_removed_quick_filter() {
        TaskQuickFilterDto urgent = initialize(PROJECT_ID, "Urgent");
        TaskQuickFilterDto removed = initialize(PROJECT_ID, "Later");
        taskQuickFilterOperationService.removeAndCloseGapInOrder(PROJECT_ID, removed.getTaskQuickFilterId(), ACCOUNT_ID);

        TaskQuickFilterDto renamed = taskQuickFilterOperationService.updateName(urgent.getTaskQuickFilterId(), "URGENT");
        initialize(PROJECT_ID, "Later");

        assertThat(renamed.getName()).isEqualTo("URGENT");
        assertThat(renamed.getCriteria().getAssigneesIncludeCurrentAccount()).isTrue();
        assertThat(retrieveNamesInOrder()).containsExactly("URGENT", "Later");
    }

    @Test
    void should_hide_and_show_quick_filter_and_keep_its_place_in_order() {
        List<TaskQuickFilterDto> quickFilters = initializeFourQuickFilters();
        String hiddenId = quickFilters.get(1).getTaskQuickFilterId();

        TaskQuickFilterDto hidden = taskQuickFilterOperationService.updateIsHidden(hiddenId, true);

        assertThat(hidden.getIsHidden()).isTrue();
        assertThat(hidden.getCriteria().getAssigneesIncludeCurrentAccount()).isTrue();
        assertThat(retrieveNamesInOrder()).containsExactly("A", "B", "C", "D");
        assertThat(retrieveIsHiddenInOrder()).containsExactly(false, true, false, false);
        assertThat(taskQuickFilterOperationService.updateIsHidden(hiddenId, false).getIsHidden()).isFalse();
        assertThat(retrieveIsHiddenInOrder()).containsOnly(false);
    }

    @Test
    void should_refuse_more_than_the_maximum_number_of_quick_filters() {
        IntStream.range(0, TaskQuickFilterOperationService.MAX_QUICK_FILTER_COUNT_OF_PROJECT)
                .mapToObj(index -> "Filter " + index)
                .forEach(name -> initialize(PROJECT_ID, name));

        assertRefusedWith(() -> initialize(PROJECT_ID, "One too many"), "task.quick-filter.max-count-exceeded");
    }

    @Test
    void should_replace_all_criteria_and_keep_name_and_order() {
        TaskQuickFilterDto created = initialize(PROJECT_ID, "Urgent");
        TaskQuickFilterCriteriaVo criteria = new TaskQuickFilterCriteriaVo();
        criteria.setTopicIds(List.of("topic-1"));
        criteria.setRelativeTimespan(TaskQuickFilterRelativeTimespan.THIS_MONTH);

        TaskQuickFilterDto updated = taskQuickFilterOperationService.replaceCriteria(created.getTaskQuickFilterId(), criteria, ACCOUNT_ID);

        assertThat(updated.getName()).isEqualTo("Urgent");
        assertThat(updated.getOrder()).isZero();
        assertThat(updated.getCriteria().getTopicIds()).containsExactly("topic-1");
        assertThat(updated.getCriteria().getRelativeTimespan()).isEqualTo(TaskQuickFilterRelativeTimespan.THIS_MONTH);
        assertThat(updated.getCriteria().getAssigneesIncludeCurrentAccount()).isFalse();
    }

    @Test
    void should_save_dates_and_clear_them_when_the_new_criteria_have_a_relative_period() {
        ZonedDateTime start = ZonedDateTime.parse("2026-12-01T00:00:00Z");
        TaskQuickFilterCriteriaVo criteriaWithDates = new TaskQuickFilterCriteriaVo();
        criteriaWithDates.setTimespanStart(start);
        criteriaWithDates.setTimespanEnd(start.plusDays(7));
        TaskQuickFilterCriteriaVo criteriaWithRelativePeriod = new TaskQuickFilterCriteriaVo();
        criteriaWithRelativePeriod.setRelativeTimespan(TaskQuickFilterRelativeTimespan.THIS_WEEK);

        TaskQuickFilterDto created = initialize(PROJECT_ID, "First week", criteriaWithDates);
        TaskQuickFilterDto updated = taskQuickFilterOperationService.replaceCriteria(created.getTaskQuickFilterId(), criteriaWithRelativePeriod, ACCOUNT_ID);

        assertThat(created.getCriteria().getTimespanStart()).isEqualTo(start);
        assertThat(created.getCriteria().getTimespanEnd()).isEqualTo(start.plusDays(7));
        assertThat(created.getCriteria().getRelativeTimespan()).isNull();
        assertThat(updated.getCriteria().getTimespanStart()).isNull();
        assertThat(updated.getCriteria().getTimespanEnd()).isNull();
        assertThat(updated.getCriteria().getRelativeTimespan()).isEqualTo(TaskQuickFilterRelativeTimespan.THIS_WEEK);
    }

    @Test
    void should_read_quick_filters_with_only_their_active_values_in_one_query() {
        TaskQuickFilterDto changed = initialize(PROJECT_ID, "Changed");
        initialize(PROJECT_ID, "Not changed");
        TaskQuickFilterDto withoutValues = initialize(PROJECT_ID, "Without values");
        TaskQuickFilterCriteriaVo criteriaWithTopics = new TaskQuickFilterCriteriaVo();
        criteriaWithTopics.setTopicIds(List.of("topic-1", "topic-2"));
        TaskQuickFilterCriteriaVo criteriaWithoutValues = new TaskQuickFilterCriteriaVo();
        criteriaWithoutValues.setRelativeTimespan(TaskQuickFilterRelativeTimespan.THIS_WEEK);
        taskQuickFilterOperationService.replaceCriteria(changed.getTaskQuickFilterId(), criteriaWithTopics, ACCOUNT_ID);
        taskQuickFilterOperationService.replaceCriteria(withoutValues.getTaskQuickFilterId(), criteriaWithoutValues, ACCOUNT_ID);
        testEntityManager.flush();
        testEntityManager.clear();
        Statistics statistics = enabledAndClearedStatistics();

        List<TaskQuickFilterDto> quickFilters = taskQuickFilterRetrieveService.retrieveQuickFiltersOfProjectInOrder(PROJECT_ID);

        assertThat(statistics.getPrepareStatementCount()).isEqualTo(1L);
        assertThat(quickFilters).extracting(TaskQuickFilterDto::getName).containsExactly("Changed", "Not changed", "Without values");
        assertThat(quickFilters.get(0).getCriteria().getTopicIds()).containsExactlyInAnyOrder("topic-1", "topic-2");
        assertThat(quickFilters.get(0).getCriteria().getAssigneesIncludeCurrentAccount()).isFalse();
        assertThat(quickFilters.get(1).getCriteria().getAssigneesIncludeCurrentAccount()).isTrue();
        assertThat(quickFilters.get(2).getCriteria().getAssigneesIncludeCurrentAccount()).isFalse();
    }

    @ParameterizedTest
    @CsvSource({"0, 3, 'B,C,D,A'", "3, 0, 'D,A,B,C'", "1, 2, 'A,C,B,D'", "2, 2, 'A,B,C,D'"})
    void should_move_quick_filter_and_shift_the_ones_between(int currentOrder, int newOrder, String expectedNamesInOrder) {
        List<TaskQuickFilterDto> quickFilters = initializeFourQuickFilters();
        initialize(OTHER_PROJECT_ID, "Of another project");

        taskQuickFilterOperationService.changeOrder(PROJECT_ID, quickFilters.get(currentOrder).getTaskQuickFilterId(), newOrder);

        assertThat(retrieveNamesInOrder()).containsExactly(expectedNamesInOrder.split(","));
        assertThat(retrieveOrders()).containsExactly(0, 1, 2, 3);
    }

    @Test
    void should_use_the_order_in_the_database_when_a_quick_filter_was_read_before_another_change() {
        List<TaskQuickFilterDto> quickFilters = initializeFourQuickFilters();
        String idOfLast = quickFilters.get(3).getTaskQuickFilterId();
        testEntityManager.find(TaskQuickFilter.class, idOfLast);
        changeOrderInDatabaseOnly(idOfLast, 0);
        changeOrderInDatabaseOnly(quickFilters.get(0).getTaskQuickFilterId(), 1);
        changeOrderInDatabaseOnly(quickFilters.get(1).getTaskQuickFilterId(), 2);
        changeOrderInDatabaseOnly(quickFilters.get(2).getTaskQuickFilterId(), 3);

        taskQuickFilterOperationService.changeOrder(PROJECT_ID, idOfLast, 1);

        assertThat(retrieveNamesInOrder()).containsExactly("A", "D", "B", "C");
        assertThat(retrieveOrders()).containsExactly(0, 1, 2, 3);
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 4})
    void should_refuse_order_out_of_range(int newOrder) {
        List<TaskQuickFilterDto> quickFilters = initializeFourQuickFilters();
        String taskQuickFilterId = quickFilters.getFirst().getTaskQuickFilterId();

        assertRefusedWith(() -> taskQuickFilterOperationService.changeOrder(PROJECT_ID, taskQuickFilterId, newOrder), "task.quick-filter.order-out-of-range");
    }

    @Test
    void should_remove_quick_filter_with_its_values_and_close_the_gap() {
        List<TaskQuickFilterDto> quickFilters = initializeFourQuickFilters();
        String removedId = quickFilters.get(1).getTaskQuickFilterId();

        taskQuickFilterOperationService.removeAndCloseGapInOrder(PROJECT_ID, removedId, ACCOUNT_ID);

        assertThat(retrieveNamesInOrder()).containsExactly("A", "C", "D");
        assertThat(retrieveOrders()).containsExactly(0, 1, 2);
        assertThatThrownBy(() -> taskQuickFilterRetrieveService.retrieve(removedId)).isInstanceOf(NotFoundException.class);
        List<TaskQuickFilterValue> valuesOfRemoved = testEntityManager.getEntityManager()
                .createQuery("select v from TaskQuickFilterValue v where v.taskQuickFilterId = :id", TaskQuickFilterValue.class)
                .setParameter("id", removedId)
                .getResultList();
        assertThat(valuesOfRemoved).hasSize(1).allSatisfy(value -> assertThat(value.getPassiveId()).isNotNull());
    }

    private List<TaskQuickFilterDto> initializeFourQuickFilters() {
        return List.of(initialize(PROJECT_ID, "A"), initialize(PROJECT_ID, "B"), initialize(PROJECT_ID, "C"), initialize(PROJECT_ID, "D"));
    }

    private TaskQuickFilterDto initialize(String projectId, String name) {
        TaskQuickFilterCriteriaVo criteria = new TaskQuickFilterCriteriaVo();
        criteria.setAssigneesIncludeCurrentAccount(true);
        return initialize(projectId, name, criteria);
    }

    private TaskQuickFilterDto initialize(String projectId, String name, TaskQuickFilterCriteriaVo criteria) {
        TaskQuickFilterInitializeVo vo = new TaskQuickFilterInitializeVo();
        vo.setWorkspaceId(WORKSPACE_ID);
        vo.setProjectId(projectId);
        vo.setName(name);
        vo.setCriteria(criteria);
        return taskQuickFilterOperationService.initialize(vo);
    }

    private void changeOrderInDatabaseOnly(String taskQuickFilterId, int order) {
        testEntityManager.getEntityManager()
                .createNativeQuery("update task_quick_filter set \"order\" = :order where task_quick_filter_id = :id")
                .setParameter("order", order)
                .setParameter("id", taskQuickFilterId)
                .executeUpdate();
    }

    private List<String> retrieveNamesInOrder() {
        testEntityManager.clear();
        return taskQuickFilterRetrieveService.retrieveQuickFiltersOfProjectInOrder(PROJECT_ID)
                .stream()
                .map(TaskQuickFilterDto::getName)
                .toList();
    }

    private List<Integer> retrieveOrders() {
        return taskQuickFilterRetrieveService.retrieveQuickFiltersOfProjectInOrder(PROJECT_ID)
                .stream()
                .map(TaskQuickFilterDto::getOrder)
                .toList();
    }

    private List<Boolean> retrieveIsHiddenInOrder() {
        testEntityManager.clear();
        return taskQuickFilterRetrieveService.retrieveQuickFiltersOfProjectInOrder(PROJECT_ID)
                .stream()
                .map(TaskQuickFilterDto::getIsHidden)
                .toList();
    }

    private Statistics enabledAndClearedStatistics() {
        Statistics statistics = retrieveStatistics();
        statistics.setStatisticsEnabled(true);
        statistics.clear();
        return statistics;
    }

    private Statistics retrieveStatistics() {
        SessionFactory sessionFactory = testEntityManager.getEntityManager().getEntityManagerFactory().unwrap(SessionFactory.class);
        return sessionFactory.getStatistics();
    }

    private void assertRefusedWith(Runnable operation, String messageKey) {
        assertThatThrownBy(operation::run)
                .isInstanceOf(BusinessException.class)
                .hasMessage(messageKey);
    }
}

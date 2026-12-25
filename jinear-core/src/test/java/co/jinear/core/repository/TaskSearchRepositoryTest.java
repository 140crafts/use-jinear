package co.jinear.core.repository;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.entity.task.Task;
import co.jinear.core.model.enumtype.FilterSort;
import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
import co.jinear.core.model.vo.task.TaskSearchFilterVo;
import co.jinear.core.model.vo.task.TaskTagVo;
import co.jinear.core.repository.criteriabuilder.TaskSearchCriteriaBuilder;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.test.context.jdbc.Sql;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Import({TaskSearchRepository.class, TaskSearchCriteriaBuilder.class})
@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/task_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/task_repository_revert.sql")
class TaskSearchRepositoryTest extends BaseJpaTest {

    private static final String WORKSPACE_ID = "jpa-task-workspace";
    private static final String OPEN_PROJECT_ID = "jpa-task-project-open";
    private static final String CLOSED_PROJECT_ID = "jpa-task-project-closed";
    private static final String OWNER_ID = "jpa-task-account-owner";
    private static final String MEMBER_ID = "jpa-task-account-member";

    @Autowired
    private TaskSearchRepository taskSearchRepository;

    @Test
    void should_retrieve_active_tasks_of_open_project_newest_first() {
        TaskSearchFilterVo taskSearchFilterVo = buildFilter(openProjectMembership(), null);

        Page<Task> taskPage = taskSearchRepository.filterBy(taskSearchFilterVo);

        assertThat(taskPage.getContent())
                .extracting(Task::getTaskId)
                .containsExactly("jpa-task-open-4", "jpa-task-open-3", "jpa-task-open-2", "jpa-task-open-1");
        assertThat(taskPage.getTotalElements()).isEqualTo(4L);
    }

    @Test
    void should_retrieve_only_own_and_assigned_tasks_of_closed_project_for_member() {
        ProjectMemberDto closedProjectMembership = buildMembership(MEMBER_ID, CLOSED_PROJECT_ID, ProjectMemberRoleType.MEMBER);
        TaskSearchFilterVo taskSearchFilterVo = buildFilter(null, closedProjectMembership);
        taskSearchFilterVo.setSort(FilterSort.IDATE_ASC);

        Page<Task> taskPage = taskSearchRepository.filterBy(taskSearchFilterVo);

        assertThat(taskPage.getContent())
                .extracting(Task::getTaskId)
                .containsExactly("jpa-task-closed-owned-by-member", "jpa-task-closed-assigned-to-member");
    }

    @Test
    void should_retrieve_only_own_tasks_of_closed_project_when_member_filters_by_other_owner() {
        ProjectMemberDto closedProjectMembership = buildMembership(MEMBER_ID, CLOSED_PROJECT_ID, ProjectMemberRoleType.MEMBER);
        TaskSearchFilterVo taskSearchFilterVo = buildFilter(null, closedProjectMembership);
        taskSearchFilterVo.setOwnerIds(List.of(OWNER_ID));

        Page<Task> taskPage = taskSearchRepository.filterBy(taskSearchFilterVo);

        assertThat(taskPage.getContent())
                .extracting(Task::getTaskId)
                .containsExactly("jpa-task-closed-owned-by-member");
    }

    @Test
    void should_retrieve_all_tasks_of_closed_project_for_admin() {
        ProjectMemberDto closedProjectMembership = buildMembership(OWNER_ID, CLOSED_PROJECT_ID, ProjectMemberRoleType.ADMIN);
        TaskSearchFilterVo taskSearchFilterVo = buildFilter(null, closedProjectMembership);

        Page<Task> taskPage = taskSearchRepository.filterBy(taskSearchFilterVo);

        assertThat(taskPage.getContent())
                .extracting(Task::getTaskId)
                .containsExactly("jpa-task-closed-other", "jpa-task-closed-assigned-to-member", "jpa-task-closed-owned-by-member");
    }

    @Test
    void should_combine_open_and_closed_projects_and_count_all_pages() {
        ProjectMemberDto closedProjectMembership = buildMembership(MEMBER_ID, CLOSED_PROJECT_ID, ProjectMemberRoleType.MEMBER);
        TaskSearchFilterVo taskSearchFilterVo = buildFilter(openProjectMembership(), closedProjectMembership);
        taskSearchFilterVo.setSize(4);

        Page<Task> taskPage = taskSearchRepository.filterBy(taskSearchFilterVo);

        assertThat(taskPage.getContent())
                .extracting(Task::getTaskId)
                .containsExactly("jpa-task-open-4", "jpa-task-closed-assigned-to-member", "jpa-task-closed-owned-by-member", "jpa-task-open-3");
        assertThat(taskPage.getTotalElements()).isEqualTo(6L);
    }

    @Test
    void should_filter_by_active_collaborator() {
        TaskSearchFilterVo memberFilter = buildFilter(openProjectMembership(), null);
        memberFilter.setCollaboratorIds(List.of(MEMBER_ID));
        TaskSearchFilterVo removedCollaboratorFilter = buildFilter(openProjectMembership(), null);
        removedCollaboratorFilter.setCollaboratorIds(List.of("jpa-task-account-unsubscribed"));

        Page<Task> memberPage = taskSearchRepository.filterBy(memberFilter);
        Page<Task> removedCollaboratorPage = taskSearchRepository.filterBy(removedCollaboratorFilter);

        assertThat(memberPage.getContent())
                .extracting(Task::getTaskId)
                .containsExactly("jpa-task-open-2");
        assertThat(removedCollaboratorPage.getContent()).isEmpty();
    }

    @Test
    void should_filter_by_task_tag() {
        TaskSearchFilterVo taskSearchFilterVo = buildFilter(openProjectMembership(), null);
        TaskTagVo taskTagVo = new TaskTagVo(OPEN_PROJECT_ID, 3);
        taskSearchFilterVo.setTaskTags(List.of(taskTagVo));

        Page<Task> taskPage = taskSearchRepository.filterBy(taskSearchFilterVo);

        assertThat(taskPage.getContent())
                .extracting(Task::getTaskId)
                .containsExactly("jpa-task-open-3");
    }

    @Test
    void should_filter_by_workflow_state_group() {
        TaskSearchFilterVo taskSearchFilterVo = buildFilter(openProjectMembership(), null);
        taskSearchFilterVo.setWorkflowStateGroups(List.of(ProjectWorkflowStateGroup.STARTED, ProjectWorkflowStateGroup.COMPLETED));

        Page<Task> taskPage = taskSearchRepository.filterBy(taskSearchFilterVo);

        assertThat(taskPage.getContent())
                .extracting(Task::getTaskId)
                .containsExactly("jpa-task-open-3", "jpa-task-open-2");
    }

    @Test
    void should_filter_by_tasks_that_intersect_the_timespan() {
        TaskSearchFilterVo firstWeekFilter = buildFilter(openProjectMembership(), null);
        firstWeekFilter.setTimespanStart(atLocalTime(2026, 1, 4));
        firstWeekFilter.setTimespanEnd(atLocalTime(2026, 1, 10));
        TaskSearchFilterVo innerSpanFilter = buildFilter(openProjectMembership(), null);
        innerSpanFilter.setTimespanStart(atLocalTime(2026, 1, 10));
        innerSpanFilter.setTimespanEnd(atLocalTime(2026, 1, 15));

        Page<Task> firstWeekPage = taskSearchRepository.filterBy(firstWeekFilter);
        Page<Task> innerSpanPage = taskSearchRepository.filterBy(innerSpanFilter);

        assertThat(firstWeekPage.getContent())
                .extracting(Task::getTaskId)
                .containsExactly("jpa-task-open-3", "jpa-task-open-2", "jpa-task-open-1");
        assertThat(innerSpanPage.getContent())
                .extracting(Task::getTaskId)
                .containsExactly("jpa-task-open-2");
    }

    @Test
    void should_filter_by_task_board() {
        TaskSearchFilterVo taskSearchFilterVo = buildFilter(openProjectMembership(), null);
        taskSearchFilterVo.setTaskboardIds(List.of("jpa-task-board"));

        Page<Task> taskPage = taskSearchRepository.filterBy(taskSearchFilterVo);

        assertThat(taskPage.getContent())
                .extracting(Task::getTaskId)
                .containsExactly("jpa-task-open-2", "jpa-task-open-1");
        assertThat(taskPage.getTotalElements()).isEqualTo(2L);
    }

    @Test
    void should_order_by_task_board_entry_order() {
        TaskSearchFilterVo taskSearchFilterVo = buildFilter(openProjectMembership(), null);
        taskSearchFilterVo.setTaskboardIds(List.of("jpa-task-board"));
        taskSearchFilterVo.setSort(FilterSort.TASK_BOARD_ORDER);

        Page<Task> taskPage = taskSearchRepository.filterBy(taskSearchFilterVo);

        assertThat(taskPage.getContent())
                .extracting(Task::getTaskId)
                .containsExactly("jpa-task-open-2", "jpa-task-open-1");
    }

    @Test
    void should_leave_out_excluded_projects() {
        ProjectMemberDto closedAdminMembership = buildMembership(OWNER_ID, CLOSED_PROJECT_ID, ProjectMemberRoleType.ADMIN);
        TaskSearchFilterVo taskSearchFilterVo = buildFilter(openProjectMembership(), closedAdminMembership);
        taskSearchFilterVo.setExcludingProjectIdList(List.of(OPEN_PROJECT_ID));

        Page<Task> taskPage = taskSearchRepository.filterBy(taskSearchFilterVo);

        assertThat(taskPage.getContent())
                .extracting(Task::getTaskId)
                .containsExactly("jpa-task-closed-other", "jpa-task-closed-assigned-to-member", "jpa-task-closed-owned-by-member");
    }

    @Test
    void should_filter_by_topic() {
        testEntityManager.getEntityManager()
                .createNativeQuery("update task set topic_id = 'jpa-task-topic' where task_id = 'jpa-task-open-2'")
                .executeUpdate();
        TaskSearchFilterVo taskSearchFilterVo = buildFilter(openProjectMembership(), null);
        taskSearchFilterVo.setTopicIds(List.of("jpa-task-topic"));

        Page<Task> taskPage = taskSearchRepository.filterBy(taskSearchFilterVo);

        assertThat(taskPage.getContent())
                .extracting(Task::getTaskId)
                .containsExactly("jpa-task-open-2");
    }

    @Test
    void should_filter_by_assignee() {
        TaskSearchFilterVo taskSearchFilterVo = buildFilter(openProjectMembership(), null);
        taskSearchFilterVo.setAssigneeIds(List.of(MEMBER_ID));

        Page<Task> taskPage = taskSearchRepository.filterBy(taskSearchFilterVo);

        assertThat(taskPage.getContent())
                .extracting(Task::getTaskId)
                .containsExactly("jpa-task-open-1");
    }

    @Test
    void should_filter_by_owner() {
        TaskSearchFilterVo taskSearchFilterVo = buildFilter(openProjectMembership(), null);
        taskSearchFilterVo.setOwnerIds(List.of(MEMBER_ID));

        Page<Task> taskPage = taskSearchRepository.filterBy(taskSearchFilterVo);

        assertThat(taskPage.getContent())
                .extracting(Task::getTaskId)
                .containsExactly("jpa-task-open-2");
    }

    @Test
    void should_filter_by_workflow_status() {
        TaskSearchFilterVo taskSearchFilterVo = buildFilter(openProjectMembership(), null);
        taskSearchFilterVo.setWorkflowStatusIdList(List.of("jpa-task-status-backlog"));

        Page<Task> taskPage = taskSearchRepository.filterBy(taskSearchFilterVo);

        assertThat(taskPage.getContent())
                .extracting(Task::getTaskId)
                .containsExactly("jpa-task-open-4", "jpa-task-open-1");
    }

    @Test
    void should_return_tasks_of_any_given_task_tag() {
        TaskSearchFilterVo taskSearchFilterVo = buildFilter(openProjectMembership(), null);
        TaskTagVo firstTag = new TaskTagVo(OPEN_PROJECT_ID, 3);
        TaskTagVo secondTag = new TaskTagVo(OPEN_PROJECT_ID, 4);
        taskSearchFilterVo.setTaskTags(List.of(firstTag, secondTag));

        Page<Task> taskPage = taskSearchRepository.filterBy(taskSearchFilterVo);

        assertThat(taskPage.getContent())
                .extracting(Task::getTaskId)
                .containsExactly("jpa-task-open-4", "jpa-task-open-3");
    }

    @Test
    void should_filter_by_tasks_that_start_or_end_after_the_timespan_start() {
        TaskSearchFilterVo taskSearchFilterVo = buildFilter(openProjectMembership(), null);
        taskSearchFilterVo.setTimespanStart(atLocalTime(2026, 1, 8));

        Page<Task> taskPage = taskSearchRepository.filterBy(taskSearchFilterVo);

        assertThat(taskPage.getContent())
                .extracting(Task::getTaskId)
                .containsExactly("jpa-task-open-3", "jpa-task-open-2");
    }

    @Test
    void should_filter_by_tasks_that_start_or_end_before_the_timespan_end() {
        TaskSearchFilterVo taskSearchFilterVo = buildFilter(openProjectMembership(), null);
        taskSearchFilterVo.setTimespanEnd(atLocalTime(2026, 1, 6));

        Page<Task> taskPage = taskSearchRepository.filterBy(taskSearchFilterVo);

        assertThat(taskPage.getContent())
                .extracting(Task::getTaskId)
                .containsExactly("jpa-task-open-2");
    }

    @Test
    void should_sort_by_creation_date_in_both_directions() {
        TaskSearchFilterVo ascendingFilter = buildFilter(openProjectMembership(), null);
        ascendingFilter.setSort(FilterSort.IDATE_ASC);
        TaskSearchFilterVo descendingFilter = buildFilter(openProjectMembership(), null);
        descendingFilter.setSort(FilterSort.IDATE_DESC);

        Page<Task> ascendingPage = taskSearchRepository.filterBy(ascendingFilter);
        Page<Task> descendingPage = taskSearchRepository.filterBy(descendingFilter);

        assertThat(ascendingPage.getContent())
                .extracting(Task::getTaskId)
                .containsExactly("jpa-task-open-1", "jpa-task-open-2", "jpa-task-open-3", "jpa-task-open-4");
        assertThat(descendingPage.getContent())
                .extracting(Task::getTaskId)
                .containsExactly("jpa-task-open-4", "jpa-task-open-3", "jpa-task-open-2", "jpa-task-open-1");
    }

    @Test
    void should_retrieve_only_tasks_assigned_to_the_member_in_closed_project_when_member_filters_by_assignee() {
        ProjectMemberDto closedProjectMembership = buildMembership(MEMBER_ID, CLOSED_PROJECT_ID, ProjectMemberRoleType.MEMBER);
        TaskSearchFilterVo taskSearchFilterVo = buildFilter(null, closedProjectMembership);
        taskSearchFilterVo.setAssigneeIds(List.of(OWNER_ID));

        Page<Task> taskPage = taskSearchRepository.filterBy(taskSearchFilterVo);

        assertThat(taskPage.getContent())
                .extracting(Task::getTaskId)
                .containsExactly("jpa-task-closed-assigned-to-member");
    }

    @Test
    void should_retrieve_only_tasks_owned_by_and_assigned_to_the_member_in_closed_project_when_member_filters_by_both() {
        ProjectMemberDto closedProjectMembership = buildMembership(MEMBER_ID, CLOSED_PROJECT_ID, ProjectMemberRoleType.MEMBER);
        TaskSearchFilterVo taskSearchFilterVo = buildFilter(null, closedProjectMembership);
        taskSearchFilterVo.setOwnerIds(List.of(OWNER_ID));
        taskSearchFilterVo.setAssigneeIds(List.of(OWNER_ID));

        Page<Task> taskPage = taskSearchRepository.filterBy(taskSearchFilterVo);

        assertThat(taskPage.getContent()).isEmpty();
    }

    @Test
    void should_retrieve_requested_owner_tasks_of_closed_project_for_admin() {
        ProjectMemberDto closedAdminMembership = buildMembership(OWNER_ID, CLOSED_PROJECT_ID, ProjectMemberRoleType.ADMIN);
        TaskSearchFilterVo taskSearchFilterVo = buildFilter(null, closedAdminMembership);
        taskSearchFilterVo.setOwnerIds(List.of(MEMBER_ID));

        Page<Task> taskPage = taskSearchRepository.filterBy(taskSearchFilterVo);

        assertThat(taskPage.getContent())
                .extracting(Task::getTaskId)
                .containsExactly("jpa-task-closed-owned-by-member");
    }

    @Test
    void should_retrieve_requested_assignee_tasks_of_closed_project_for_admin() {
        ProjectMemberDto closedAdminMembership = buildMembership(OWNER_ID, CLOSED_PROJECT_ID, ProjectMemberRoleType.ADMIN);
        TaskSearchFilterVo taskSearchFilterVo = buildFilter(null, closedAdminMembership);
        taskSearchFilterVo.setAssigneeIds(List.of(OWNER_ID));

        Page<Task> taskPage = taskSearchRepository.filterBy(taskSearchFilterVo);

        assertThat(taskPage.getContent())
                .extracting(Task::getTaskId)
                .containsExactly("jpa-task-closed-other");
    }

    @Test
    void should_refuse_task_board_order_when_more_than_one_task_board_is_given() {
        TaskSearchFilterVo taskSearchFilterVo = buildFilter(openProjectMembership(), null);
        taskSearchFilterVo.setTaskboardIds(List.of("jpa-task-board", "jpa-task-board-other"));
        taskSearchFilterVo.setSort(FilterSort.TASK_BOARD_ORDER);

        assertThatThrownBy(() -> taskSearchRepository.filterBy(taskSearchFilterVo))
                .isInstanceOf(BusinessException.class);
    }

    private TaskSearchFilterVo buildFilter(ProjectMemberDto visibleToAllMembership, ProjectMemberDto ownerAssigneeAndAdminsMembership) {
        Map<ProjectTaskVisibilityType, List<ProjectMemberDto>> projectMemberMap = new EnumMap<>(ProjectTaskVisibilityType.class);
        if (Objects.nonNull(visibleToAllMembership)) {
            projectMemberMap.put(ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS, List.of(visibleToAllMembership));
        }
        if (Objects.nonNull(ownerAssigneeAndAdminsMembership)) {
            projectMemberMap.put(ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS, List.of(ownerAssigneeAndAdminsMembership));
        }
        TaskSearchFilterVo taskSearchFilterVo = new TaskSearchFilterVo();
        taskSearchFilterVo.setWorkspaceId(WORKSPACE_ID);
        taskSearchFilterVo.setProjectMemberMap(projectMemberMap);
        return taskSearchFilterVo;
    }

    private ProjectMemberDto openProjectMembership() {
        return buildMembership(MEMBER_ID, OPEN_PROJECT_ID, ProjectMemberRoleType.MEMBER);
    }

    private ProjectMemberDto buildMembership(String accountId, String projectId, ProjectMemberRoleType role) {
        ProjectMemberDto projectMemberDto = new ProjectMemberDto();
        projectMemberDto.setAccountId(accountId);
        projectMemberDto.setProjectId(projectId);
        projectMemberDto.setWorkspaceId(WORKSPACE_ID);
        projectMemberDto.setRole(role);
        return projectMemberDto;
    }

    private ZonedDateTime atLocalTime(int year, int month, int day) {
        LocalDateTime localDateTime = LocalDateTime.of(year, month, day, 0, 0);
        ZoneId zoneId = ZoneId.systemDefault();
        return localDateTime.atZone(zoneId);
    }
}

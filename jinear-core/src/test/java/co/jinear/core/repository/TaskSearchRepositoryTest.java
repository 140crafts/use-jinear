package co.jinear.core.repository;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.model.entity.task.Task;
import co.jinear.core.model.enumtype.FilterSort;
import co.jinear.core.model.enumtype.team.TeamMemberRoleType;
import co.jinear.core.model.enumtype.team.TeamTaskVisibilityType;
import co.jinear.core.model.enumtype.team.TeamWorkflowStateGroup;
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
    private static final String OPEN_TEAM_ID = "jpa-task-team-open";
    private static final String CLOSED_TEAM_ID = "jpa-task-team-closed";
    private static final String OWNER_ID = "jpa-task-account-owner";
    private static final String MEMBER_ID = "jpa-task-account-member";

    @Autowired
    private TaskSearchRepository taskSearchRepository;

    @Test
    void should_retrieve_active_tasks_of_open_team_newest_first() {
        TaskSearchFilterVo taskSearchFilterVo = buildFilter(openTeamMembership(), null);

        Page<Task> taskPage = taskSearchRepository.filterBy(taskSearchFilterVo);

        assertThat(taskPage.getContent())
                .extracting(Task::getTaskId)
                .containsExactly("jpa-task-open-4", "jpa-task-open-3", "jpa-task-open-2", "jpa-task-open-1");
        assertThat(taskPage.getTotalElements()).isEqualTo(4L);
    }

    @Test
    void should_retrieve_only_own_and_assigned_tasks_of_closed_team_for_member() {
        TeamMemberDto closedTeamMembership = buildMembership(MEMBER_ID, CLOSED_TEAM_ID, TeamMemberRoleType.MEMBER);
        TaskSearchFilterVo taskSearchFilterVo = buildFilter(null, closedTeamMembership);
        taskSearchFilterVo.setSort(FilterSort.IDATE_ASC);

        Page<Task> taskPage = taskSearchRepository.filterBy(taskSearchFilterVo);

        assertThat(taskPage.getContent())
                .extracting(Task::getTaskId)
                .containsExactly("jpa-task-closed-owned-by-member", "jpa-task-closed-assigned-to-member");
    }

    @Test
    void should_retrieve_only_own_tasks_of_closed_team_when_member_filters_by_other_owner() {
        TeamMemberDto closedTeamMembership = buildMembership(MEMBER_ID, CLOSED_TEAM_ID, TeamMemberRoleType.MEMBER);
        TaskSearchFilterVo taskSearchFilterVo = buildFilter(null, closedTeamMembership);
        taskSearchFilterVo.setOwnerIds(List.of(OWNER_ID));

        Page<Task> taskPage = taskSearchRepository.filterBy(taskSearchFilterVo);

        assertThat(taskPage.getContent())
                .extracting(Task::getTaskId)
                .containsExactly("jpa-task-closed-owned-by-member");
    }

    @Test
    void should_retrieve_all_tasks_of_closed_team_for_admin() {
        TeamMemberDto closedTeamMembership = buildMembership(OWNER_ID, CLOSED_TEAM_ID, TeamMemberRoleType.ADMIN);
        TaskSearchFilterVo taskSearchFilterVo = buildFilter(null, closedTeamMembership);

        Page<Task> taskPage = taskSearchRepository.filterBy(taskSearchFilterVo);

        assertThat(taskPage.getContent())
                .extracting(Task::getTaskId)
                .containsExactly("jpa-task-closed-other", "jpa-task-closed-assigned-to-member", "jpa-task-closed-owned-by-member");
    }

    @Test
    void should_combine_open_and_closed_teams_and_count_all_pages() {
        TeamMemberDto closedTeamMembership = buildMembership(MEMBER_ID, CLOSED_TEAM_ID, TeamMemberRoleType.MEMBER);
        TaskSearchFilterVo taskSearchFilterVo = buildFilter(openTeamMembership(), closedTeamMembership);
        taskSearchFilterVo.setSize(4);

        Page<Task> taskPage = taskSearchRepository.filterBy(taskSearchFilterVo);

        assertThat(taskPage.getContent())
                .extracting(Task::getTaskId)
                .containsExactly("jpa-task-open-4", "jpa-task-closed-assigned-to-member", "jpa-task-closed-owned-by-member", "jpa-task-open-3");
        assertThat(taskPage.getTotalElements()).isEqualTo(6L);
    }

    @Test
    void should_filter_by_active_collaborator() {
        TaskSearchFilterVo memberFilter = buildFilter(openTeamMembership(), null);
        memberFilter.setCollaboratorIds(List.of(MEMBER_ID));
        TaskSearchFilterVo removedCollaboratorFilter = buildFilter(openTeamMembership(), null);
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
        TaskSearchFilterVo taskSearchFilterVo = buildFilter(openTeamMembership(), null);
        TaskTagVo taskTagVo = new TaskTagVo(OPEN_TEAM_ID, 3);
        taskSearchFilterVo.setTaskTags(List.of(taskTagVo));

        Page<Task> taskPage = taskSearchRepository.filterBy(taskSearchFilterVo);

        assertThat(taskPage.getContent())
                .extracting(Task::getTaskId)
                .containsExactly("jpa-task-open-3");
    }

    @Test
    void should_filter_by_workflow_state_group() {
        TaskSearchFilterVo taskSearchFilterVo = buildFilter(openTeamMembership(), null);
        taskSearchFilterVo.setWorkflowStateGroups(List.of(TeamWorkflowStateGroup.STARTED, TeamWorkflowStateGroup.COMPLETED));

        Page<Task> taskPage = taskSearchRepository.filterBy(taskSearchFilterVo);

        assertThat(taskPage.getContent())
                .extracting(Task::getTaskId)
                .containsExactly("jpa-task-open-3", "jpa-task-open-2");
    }

    @Test
    void should_filter_by_tasks_that_intersect_the_timespan() {
        TaskSearchFilterVo firstWeekFilter = buildFilter(openTeamMembership(), null);
        firstWeekFilter.setTimespanStart(atLocalTime(2026, 1, 4));
        firstWeekFilter.setTimespanEnd(atLocalTime(2026, 1, 10));
        TaskSearchFilterVo innerSpanFilter = buildFilter(openTeamMembership(), null);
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
        TaskSearchFilterVo taskSearchFilterVo = buildFilter(openTeamMembership(), null);
        taskSearchFilterVo.setTaskboardIds(List.of("jpa-task-board"));

        Page<Task> taskPage = taskSearchRepository.filterBy(taskSearchFilterVo);

        assertThat(taskPage.getContent())
                .extracting(Task::getTaskId)
                .containsExactly("jpa-task-open-2", "jpa-task-open-1");
        assertThat(taskPage.getTotalElements()).isEqualTo(2L);
    }

    @Test
    void should_order_by_task_board_entry_order() {
        TaskSearchFilterVo taskSearchFilterVo = buildFilter(openTeamMembership(), null);
        taskSearchFilterVo.setTaskboardIds(List.of("jpa-task-board"));
        taskSearchFilterVo.setSort(FilterSort.TASK_BOARD_ORDER);

        Page<Task> taskPage = taskSearchRepository.filterBy(taskSearchFilterVo);

        assertThat(taskPage.getContent())
                .extracting(Task::getTaskId)
                .containsExactly("jpa-task-open-2", "jpa-task-open-1");
    }

    @Test
    void should_leave_out_excluded_teams() {
        TeamMemberDto closedAdminMembership = buildMembership(OWNER_ID, CLOSED_TEAM_ID, TeamMemberRoleType.ADMIN);
        TaskSearchFilterVo taskSearchFilterVo = buildFilter(openTeamMembership(), closedAdminMembership);
        taskSearchFilterVo.setExcludingTeamIdList(List.of(OPEN_TEAM_ID));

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
        TaskSearchFilterVo taskSearchFilterVo = buildFilter(openTeamMembership(), null);
        taskSearchFilterVo.setTopicIds(List.of("jpa-task-topic"));

        Page<Task> taskPage = taskSearchRepository.filterBy(taskSearchFilterVo);

        assertThat(taskPage.getContent())
                .extracting(Task::getTaskId)
                .containsExactly("jpa-task-open-2");
    }

    @Test
    void should_filter_by_assignee() {
        TaskSearchFilterVo taskSearchFilterVo = buildFilter(openTeamMembership(), null);
        taskSearchFilterVo.setAssigneeIds(List.of(MEMBER_ID));

        Page<Task> taskPage = taskSearchRepository.filterBy(taskSearchFilterVo);

        assertThat(taskPage.getContent())
                .extracting(Task::getTaskId)
                .containsExactly("jpa-task-open-1");
    }

    @Test
    void should_filter_by_owner() {
        TaskSearchFilterVo taskSearchFilterVo = buildFilter(openTeamMembership(), null);
        taskSearchFilterVo.setOwnerIds(List.of(MEMBER_ID));

        Page<Task> taskPage = taskSearchRepository.filterBy(taskSearchFilterVo);

        assertThat(taskPage.getContent())
                .extracting(Task::getTaskId)
                .containsExactly("jpa-task-open-2");
    }

    @Test
    void should_filter_by_workflow_status() {
        TaskSearchFilterVo taskSearchFilterVo = buildFilter(openTeamMembership(), null);
        taskSearchFilterVo.setWorkflowStatusIdList(List.of("jpa-task-status-backlog"));

        Page<Task> taskPage = taskSearchRepository.filterBy(taskSearchFilterVo);

        assertThat(taskPage.getContent())
                .extracting(Task::getTaskId)
                .containsExactly("jpa-task-open-4", "jpa-task-open-1");
    }

    @Test
    void should_filter_by_project() {
        TaskSearchFilterVo taskSearchFilterVo = buildFilter(openTeamMembership(), null);
        taskSearchFilterVo.setProjectIds(List.of("jpa-task-project"));

        Page<Task> taskPage = taskSearchRepository.filterBy(taskSearchFilterVo);

        assertThat(taskPage.getContent())
                .extracting(Task::getTaskId)
                .containsExactly("jpa-task-open-2", "jpa-task-open-1");
    }

    @Test
    void should_filter_by_milestone() {
        TaskSearchFilterVo taskSearchFilterVo = buildFilter(openTeamMembership(), null);
        taskSearchFilterVo.setMilestoneIds(List.of("jpa-task-milestone"));

        Page<Task> taskPage = taskSearchRepository.filterBy(taskSearchFilterVo);

        assertThat(taskPage.getContent())
                .extracting(Task::getTaskId)
                .containsExactly("jpa-task-open-2", "jpa-task-open-1");
    }

    @Test
    void should_return_tasks_of_any_given_task_tag() {
        TaskSearchFilterVo taskSearchFilterVo = buildFilter(openTeamMembership(), null);
        TaskTagVo firstTag = new TaskTagVo(OPEN_TEAM_ID, 3);
        TaskTagVo secondTag = new TaskTagVo(OPEN_TEAM_ID, 4);
        taskSearchFilterVo.setTaskTags(List.of(firstTag, secondTag));

        Page<Task> taskPage = taskSearchRepository.filterBy(taskSearchFilterVo);

        assertThat(taskPage.getContent())
                .extracting(Task::getTaskId)
                .containsExactly("jpa-task-open-4", "jpa-task-open-3");
    }

    @Test
    void should_filter_by_tasks_that_start_or_end_after_the_timespan_start() {
        TaskSearchFilterVo taskSearchFilterVo = buildFilter(openTeamMembership(), null);
        taskSearchFilterVo.setTimespanStart(atLocalTime(2026, 1, 8));

        Page<Task> taskPage = taskSearchRepository.filterBy(taskSearchFilterVo);

        assertThat(taskPage.getContent())
                .extracting(Task::getTaskId)
                .containsExactly("jpa-task-open-3", "jpa-task-open-2");
    }

    @Test
    void should_filter_by_tasks_that_start_or_end_before_the_timespan_end() {
        TaskSearchFilterVo taskSearchFilterVo = buildFilter(openTeamMembership(), null);
        taskSearchFilterVo.setTimespanEnd(atLocalTime(2026, 1, 6));

        Page<Task> taskPage = taskSearchRepository.filterBy(taskSearchFilterVo);

        assertThat(taskPage.getContent())
                .extracting(Task::getTaskId)
                .containsExactly("jpa-task-open-2");
    }

    @Test
    void should_sort_by_creation_date_in_both_directions() {
        TaskSearchFilterVo ascendingFilter = buildFilter(openTeamMembership(), null);
        ascendingFilter.setSort(FilterSort.IDATE_ASC);
        TaskSearchFilterVo descendingFilter = buildFilter(openTeamMembership(), null);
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
    void should_retrieve_only_tasks_assigned_to_the_member_in_closed_team_when_member_filters_by_assignee() {
        TeamMemberDto closedTeamMembership = buildMembership(MEMBER_ID, CLOSED_TEAM_ID, TeamMemberRoleType.MEMBER);
        TaskSearchFilterVo taskSearchFilterVo = buildFilter(null, closedTeamMembership);
        taskSearchFilterVo.setAssigneeIds(List.of(OWNER_ID));

        Page<Task> taskPage = taskSearchRepository.filterBy(taskSearchFilterVo);

        assertThat(taskPage.getContent())
                .extracting(Task::getTaskId)
                .containsExactly("jpa-task-closed-assigned-to-member");
    }

    @Test
    void should_retrieve_only_tasks_owned_by_and_assigned_to_the_member_in_closed_team_when_member_filters_by_both() {
        TeamMemberDto closedTeamMembership = buildMembership(MEMBER_ID, CLOSED_TEAM_ID, TeamMemberRoleType.MEMBER);
        TaskSearchFilterVo taskSearchFilterVo = buildFilter(null, closedTeamMembership);
        taskSearchFilterVo.setOwnerIds(List.of(OWNER_ID));
        taskSearchFilterVo.setAssigneeIds(List.of(OWNER_ID));

        Page<Task> taskPage = taskSearchRepository.filterBy(taskSearchFilterVo);

        assertThat(taskPage.getContent()).isEmpty();
    }

    @Test
    void should_retrieve_requested_owner_tasks_of_closed_team_for_admin() {
        TeamMemberDto closedAdminMembership = buildMembership(OWNER_ID, CLOSED_TEAM_ID, TeamMemberRoleType.ADMIN);
        TaskSearchFilterVo taskSearchFilterVo = buildFilter(null, closedAdminMembership);
        taskSearchFilterVo.setOwnerIds(List.of(MEMBER_ID));

        Page<Task> taskPage = taskSearchRepository.filterBy(taskSearchFilterVo);

        assertThat(taskPage.getContent())
                .extracting(Task::getTaskId)
                .containsExactly("jpa-task-closed-owned-by-member");
    }

    @Test
    void should_retrieve_requested_assignee_tasks_of_closed_team_for_admin() {
        TeamMemberDto closedAdminMembership = buildMembership(OWNER_ID, CLOSED_TEAM_ID, TeamMemberRoleType.ADMIN);
        TaskSearchFilterVo taskSearchFilterVo = buildFilter(null, closedAdminMembership);
        taskSearchFilterVo.setAssigneeIds(List.of(OWNER_ID));

        Page<Task> taskPage = taskSearchRepository.filterBy(taskSearchFilterVo);

        assertThat(taskPage.getContent())
                .extracting(Task::getTaskId)
                .containsExactly("jpa-task-closed-other");
    }

    @Test
    void should_refuse_task_board_order_when_more_than_one_task_board_is_given() {
        TaskSearchFilterVo taskSearchFilterVo = buildFilter(openTeamMembership(), null);
        taskSearchFilterVo.setTaskboardIds(List.of("jpa-task-board", "jpa-task-board-other"));
        taskSearchFilterVo.setSort(FilterSort.TASK_BOARD_ORDER);

        assertThatThrownBy(() -> taskSearchRepository.filterBy(taskSearchFilterVo))
                .isInstanceOf(BusinessException.class);
    }

    private TaskSearchFilterVo buildFilter(TeamMemberDto visibleToAllMembership, TeamMemberDto ownerAssigneeAndAdminsMembership) {
        Map<TeamTaskVisibilityType, List<TeamMemberDto>> teamMemberMap = new EnumMap<>(TeamTaskVisibilityType.class);
        if (Objects.nonNull(visibleToAllMembership)) {
            teamMemberMap.put(TeamTaskVisibilityType.VISIBLE_TO_ALL_TEAM_MEMBERS, List.of(visibleToAllMembership));
        }
        if (Objects.nonNull(ownerAssigneeAndAdminsMembership)) {
            teamMemberMap.put(TeamTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS, List.of(ownerAssigneeAndAdminsMembership));
        }
        TaskSearchFilterVo taskSearchFilterVo = new TaskSearchFilterVo();
        taskSearchFilterVo.setWorkspaceId(WORKSPACE_ID);
        taskSearchFilterVo.setTeamMemberMap(teamMemberMap);
        return taskSearchFilterVo;
    }

    private TeamMemberDto openTeamMembership() {
        return buildMembership(MEMBER_ID, OPEN_TEAM_ID, TeamMemberRoleType.MEMBER);
    }

    private TeamMemberDto buildMembership(String accountId, String teamId, TeamMemberRoleType role) {
        TeamMemberDto teamMemberDto = new TeamMemberDto();
        teamMemberDto.setAccountId(accountId);
        teamMemberDto.setTeamId(teamId);
        teamMemberDto.setWorkspaceId(WORKSPACE_ID);
        teamMemberDto.setRole(role);
        return teamMemberDto;
    }

    private ZonedDateTime atLocalTime(int year, int month, int day) {
        LocalDateTime localDateTime = LocalDateTime.of(year, month, day, 0, 0);
        ZoneId zoneId = ZoneId.systemDefault();
        return localDateTime.atZone(zoneId);
    }
}

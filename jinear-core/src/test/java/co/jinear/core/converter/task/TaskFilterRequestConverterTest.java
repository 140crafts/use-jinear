package co.jinear.core.converter.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.team.TeamMembershipTeamVisibilityTypeMapConverter;
import co.jinear.core.model.dto.team.member.TeamMemberDto;
import co.jinear.core.model.enumtype.FilterSort;
import co.jinear.core.model.enumtype.team.TeamTaskVisibilityType;
import co.jinear.core.model.enumtype.team.TeamWorkflowStateGroup;
import co.jinear.core.model.request.task.TaskFilterRequest;
import co.jinear.core.model.vo.task.TaskSearchFilterVo;
import co.jinear.core.model.vo.task.TaskTagVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class TaskFilterRequestConverterTest extends BaseTest {

    private static final ZonedDateTime TIMESPAN_START = ZonedDateTime.parse("2026-12-01T00:00:00Z");
    private static final ZonedDateTime TIMESPAN_END = ZonedDateTime.parse("2026-12-31T23:59:59Z");

    @Mock
    private TeamMembershipTeamVisibilityTypeMapConverter teamMembershipTeamVisibilityTypeMapConverter;
    @Mock
    private TaskTagVoConverter taskTagVoConverter;

    private TaskFilterRequestConverter taskFilterRequestConverter;

    @BeforeEach
    void setUp() {
        taskFilterRequestConverter = Mappers.getMapper(TaskFilterRequestConverter.class);
        ReflectionTestUtils.setField(taskFilterRequestConverter, "teamMembershipTeamVisibilityTypeMapConverter", teamMembershipTeamVisibilityTypeMapConverter);
        ReflectionTestUtils.setField(taskFilterRequestConverter, "taskTagVoConverter", taskTagVoConverter);
    }

    @Test
    void should_map() {
        TeamMemberDto membership = new TeamMemberDto();
        List<TeamMemberDto> memberships = List.of(membership);
        List<String> taskTags = List.of("jit-1");
        TaskTagVo taskTagVo = new TaskTagVo("team-1", 1);
        Map<TeamTaskVisibilityType, List<TeamMemberDto>> teamMemberMap = Map.of(TeamTaskVisibilityType.VISIBLE_TO_ALL_TEAM_MEMBERS, memberships);
        TaskFilterRequest taskFilterRequest = new TaskFilterRequest();
        taskFilterRequest.setPage(2);
        taskFilterRequest.setSize(25);
        taskFilterRequest.setWorkspaceId("workspace-1");
        taskFilterRequest.setTeamIdList(List.of("team-1"));
        taskFilterRequest.setExcludingTeamIdList(List.of("team-9"));
        taskFilterRequest.setTopicIds(List.of("topic-1"));
        taskFilterRequest.setOwnerIds(List.of("account-owner"));
        taskFilterRequest.setAssigneeIds(List.of("account-member"));
        taskFilterRequest.setCollaboratorIds(List.of("account-collaborator"));
        taskFilterRequest.setWorkflowStatusIdList(List.of("status-started"));
        taskFilterRequest.setWorkflowStateGroups(List.of(TeamWorkflowStateGroup.STARTED));
        taskFilterRequest.setTimespanStart(TIMESPAN_START);
        taskFilterRequest.setTimespanEnd(TIMESPAN_END);
        taskFilterRequest.setSort(FilterSort.IDATE_ASC);
        taskFilterRequest.setProjectIds(List.of("project-1"));
        taskFilterRequest.setMilestoneIds(List.of("milestone-1"));
        taskFilterRequest.setTaskboardIds(List.of("board-1"));
        taskFilterRequest.setTaskTags(taskTags);
        when(teamMembershipTeamVisibilityTypeMapConverter.convert(memberships)).thenReturn(teamMemberMap);
        when(taskTagVoConverter.convert(taskTags, memberships)).thenReturn(List.of(taskTagVo));

        TaskSearchFilterVo taskSearchFilterVo = taskFilterRequestConverter.convert(taskFilterRequest, memberships);

        assertThat(taskSearchFilterVo.getPage()).isEqualTo(2);
        assertThat(taskSearchFilterVo.getSize()).isEqualTo(25);
        assertThat(taskSearchFilterVo.getWorkspaceId()).isEqualTo("workspace-1");
        assertThat(taskSearchFilterVo.getExcludingTeamIdList()).containsExactly("team-9");
        assertThat(taskSearchFilterVo.getTopicIds()).containsExactly("topic-1");
        assertThat(taskSearchFilterVo.getOwnerIds()).containsExactly("account-owner");
        assertThat(taskSearchFilterVo.getAssigneeIds()).containsExactly("account-member");
        assertThat(taskSearchFilterVo.getCollaboratorIds()).containsExactly("account-collaborator");
        assertThat(taskSearchFilterVo.getWorkflowStatusIdList()).containsExactly("status-started");
        assertThat(taskSearchFilterVo.getWorkflowStateGroups()).containsExactly(TeamWorkflowStateGroup.STARTED);
        assertThat(taskSearchFilterVo.getTimespanStart()).isEqualTo(TIMESPAN_START);
        assertThat(taskSearchFilterVo.getTimespanEnd()).isEqualTo(TIMESPAN_END);
        assertThat(taskSearchFilterVo.getSort()).isEqualTo(FilterSort.IDATE_ASC);
        assertThat(taskSearchFilterVo.getProjectIds()).containsExactly("project-1");
        assertThat(taskSearchFilterVo.getMilestoneIds()).containsExactly("milestone-1");
        assertThat(taskSearchFilterVo.getTaskboardIds()).containsExactly("board-1");
        assertThat(taskSearchFilterVo.getTeamMemberMap()).isSameAs(teamMemberMap);
        assertThat(taskSearchFilterVo.getTaskTags()).containsExactly(taskTagVo);
    }

    @Test
    void should_keep_default_page_size_and_sort_when_request_does_not_set_them() {
        List<TeamMemberDto> memberships = List.of();
        TaskFilterRequest taskFilterRequest = new TaskFilterRequest();
        taskFilterRequest.setPage(null);
        taskFilterRequest.setSize(null);
        when(teamMembershipTeamVisibilityTypeMapConverter.convert(memberships)).thenReturn(Map.of());

        TaskSearchFilterVo taskSearchFilterVo = taskFilterRequestConverter.convert(taskFilterRequest, memberships);

        assertThat(taskSearchFilterVo.getPage()).isZero();
        assertThat(taskSearchFilterVo.getSize()).isEqualTo(250);
        assertThat(taskSearchFilterVo.getSort()).isEqualTo(FilterSort.IDATE_DESC);
    }
}

package co.jinear.core.converter.calendar;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.project.ProjectMembershipProjectVisibilityTypeMapConverter;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
import co.jinear.core.model.request.calendar.CalendarEventFilterRequest;
import co.jinear.core.model.vo.calendar.CalendarEventSearchFilterVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class CalendarEventFilterRequestToTaskSearchFilterVoConverterTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";
    private static final ZonedDateTime TIMESPAN_START = ZonedDateTime.parse("2026-03-01T00:00:00Z");
    private static final ZonedDateTime TIMESPAN_END = ZonedDateTime.parse("2026-03-31T23:59:59Z");

    @Mock
    private ProjectMembershipProjectVisibilityTypeMapConverter projectMembershipProjectVisibilityTypeMapConverter;

    private CalendarEventFilterRequestToTaskSearchFilterVoConverter converter;

    @BeforeEach
    void setUp() {
        converter = new CalendarEventFilterRequestToTaskSearchFilterVoConverterImpl();
        ReflectionTestUtils.setField(converter, "projectMembershipProjectVisibilityTypeMapConverter", projectMembershipProjectVisibilityTypeMapConverter);
    }

    @Test
    void should_map_request_with_copied_lists_and_membership_map() {
        CalendarEventFilterRequest request = new CalendarEventFilterRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setExcludingProjectIdList(List.of("project-excluded"));
        request.setCalendarIdList(List.of("calendar-1", "calendar-2"));
        request.setTaskboardIds(List.of("board-1"));
        request.setTimespanStart(TIMESPAN_START);
        request.setTimespanEnd(TIMESPAN_END);
        request.setAssigneeIds(List.of("assignee-1"));
        request.setCollaboratorIds(List.of("collaborator-1"));
        request.setWorkflowStatusIdList(List.of("status-1"));
        List<ProjectMemberDto> memberships = List.of(new ProjectMemberDto());
        Map<ProjectTaskVisibilityType, List<ProjectMemberDto>> membershipMap = Map.of(ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS, memberships);
        when(projectMembershipProjectVisibilityTypeMapConverter.convert(memberships)).thenReturn(membershipMap);

        CalendarEventSearchFilterVo result = converter.convert(request, memberships);

        assertThat(result.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(result.getExcludingProjectIdList()).containsExactly("project-excluded");
        assertThat(result.getCalendarIdList()).containsExactly("calendar-1", "calendar-2");
        assertThat(result.getTaskboardIds()).containsExactly("board-1");
        assertThat(result.getTimespanStart()).isEqualTo(TIMESPAN_START);
        assertThat(result.getTimespanEnd()).isEqualTo(TIMESPAN_END);
        assertThat(result.getAssigneeIds()).containsExactly("assignee-1");
        assertThat(result.getCollaboratorIds()).containsExactly("collaborator-1");
        assertThat(result.getWorkflowStatusIdList()).containsExactly("status-1");
        assertThat(result.getProjectMemberMap()).isSameAs(membershipMap);
    }

    @Test
    void should_leave_optional_lists_null_when_request_has_none() {
        CalendarEventFilterRequest request = new CalendarEventFilterRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setTimespanStart(TIMESPAN_START);
        request.setTimespanEnd(TIMESPAN_END);
        List<ProjectMemberDto> memberships = List.of();

        CalendarEventSearchFilterVo result = converter.convert(request, memberships);

        assertThat(result.getCalendarIdList()).isNull();
        assertThat(result.getAssigneeIds()).isNull();
        assertThat(result.getCollaboratorIds()).isNull();
        assertThat(result.getWorkflowStatusIdList()).isNull();
        assertThat(result.getExcludingProjectIdList()).isNull();
        assertThat(result.getTaskboardIds()).isNull();
    }

    @Test
    void should_map_workspace_and_timespan_with_membership_map() {
        List<ProjectMemberDto> memberships = List.of(new ProjectMemberDto());
        Map<ProjectTaskVisibilityType, List<ProjectMemberDto>> membershipMap = Map.of(ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS, memberships);
        when(projectMembershipProjectVisibilityTypeMapConverter.convert(memberships)).thenReturn(membershipMap);

        CalendarEventSearchFilterVo result = converter.convert(WORKSPACE_ID, TIMESPAN_START, TIMESPAN_END, memberships);

        assertThat(result.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(result.getTimespanStart()).isEqualTo(TIMESPAN_START);
        assertThat(result.getTimespanEnd()).isEqualTo(TIMESPAN_END);
        assertThat(result.getProjectMemberMap()).isSameAs(membershipMap);
        assertThat(result.getCalendarIdList()).isNull();
    }
}

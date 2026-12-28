package co.jinear.core.converter.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.project.ProjectMembershipProjectVisibilityTypeMapConverter;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.enumtype.FilterSort;
import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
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
    private ProjectMembershipProjectVisibilityTypeMapConverter projectMembershipProjectVisibilityTypeMapConverter;
    @Mock
    private TaskTagVoConverter taskTagVoConverter;

    private TaskFilterRequestConverter taskFilterRequestConverter;

    @BeforeEach
    void setUp() {
        taskFilterRequestConverter = Mappers.getMapper(TaskFilterRequestConverter.class);
        ReflectionTestUtils.setField(taskFilterRequestConverter, "projectMembershipProjectVisibilityTypeMapConverter", projectMembershipProjectVisibilityTypeMapConverter);
        ReflectionTestUtils.setField(taskFilterRequestConverter, "taskTagVoConverter", taskTagVoConverter);
    }

    @Test
    void should_map() {
        ProjectMemberDto membership = new ProjectMemberDto();
        List<ProjectMemberDto> memberships = List.of(membership);
        List<String> taskTags = List.of("jit-1");
        TaskTagVo taskTagVo = new TaskTagVo("project-1", 1);
        Map<ProjectTaskVisibilityType, List<ProjectMemberDto>> projectMemberMap = Map.of(ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS, memberships);
        TaskFilterRequest taskFilterRequest = new TaskFilterRequest();
        taskFilterRequest.setPage(2);
        taskFilterRequest.setSize(25);
        taskFilterRequest.setWorkspaceId("workspace-1");
        taskFilterRequest.setProjectIdList(List.of("project-1"));
        taskFilterRequest.setExcludingProjectIdList(List.of("project-9"));
        taskFilterRequest.setTopicIds(List.of("topic-1"));
        taskFilterRequest.setOwnerIds(List.of("account-owner"));
        taskFilterRequest.setAssigneeIds(List.of("account-member"));
        taskFilterRequest.setCollaboratorIds(List.of("account-collaborator"));
        taskFilterRequest.setWorkflowStatusIdList(List.of("status-started"));
        taskFilterRequest.setWorkflowStateGroups(List.of(ProjectWorkflowStateGroup.STARTED));
        taskFilterRequest.setTimespanStart(TIMESPAN_START);
        taskFilterRequest.setTimespanEnd(TIMESPAN_END);
        taskFilterRequest.setSort(FilterSort.IDATE_ASC);
        taskFilterRequest.setTaskboardIds(List.of("board-1"));
        taskFilterRequest.setTaskTags(taskTags);
        when(projectMembershipProjectVisibilityTypeMapConverter.convert(memberships)).thenReturn(projectMemberMap);
        when(taskTagVoConverter.convert(taskTags, memberships)).thenReturn(List.of(taskTagVo));

        TaskSearchFilterVo taskSearchFilterVo = taskFilterRequestConverter.convert(taskFilterRequest, memberships);

        assertThat(taskSearchFilterVo.getPage()).isEqualTo(2);
        assertThat(taskSearchFilterVo.getSize()).isEqualTo(25);
        assertThat(taskSearchFilterVo.getWorkspaceId()).isEqualTo("workspace-1");
        assertThat(taskSearchFilterVo.getExcludingProjectIdList()).containsExactly("project-9");
        assertThat(taskSearchFilterVo.getTopicIds()).containsExactly("topic-1");
        assertThat(taskSearchFilterVo.getOwnerIds()).containsExactly("account-owner");
        assertThat(taskSearchFilterVo.getAssigneeIds()).containsExactly("account-member");
        assertThat(taskSearchFilterVo.getCollaboratorIds()).containsExactly("account-collaborator");
        assertThat(taskSearchFilterVo.getWorkflowStatusIdList()).containsExactly("status-started");
        assertThat(taskSearchFilterVo.getWorkflowStateGroups()).containsExactly(ProjectWorkflowStateGroup.STARTED);
        assertThat(taskSearchFilterVo.getTimespanStart()).isEqualTo(TIMESPAN_START);
        assertThat(taskSearchFilterVo.getTimespanEnd()).isEqualTo(TIMESPAN_END);
        assertThat(taskSearchFilterVo.getSort()).isEqualTo(FilterSort.IDATE_ASC);
        assertThat(taskSearchFilterVo.getTaskboardIds()).containsExactly("board-1");
        assertThat(taskSearchFilterVo.getProjectMemberMap()).isSameAs(projectMemberMap);
        assertThat(taskSearchFilterVo.getTaskTags()).containsExactly(taskTagVo);
    }

    @Test
    void should_keep_default_page_size_and_sort_when_request_does_not_set_them() {
        List<ProjectMemberDto> memberships = List.of();
        TaskFilterRequest taskFilterRequest = new TaskFilterRequest();
        taskFilterRequest.setPage(null);
        taskFilterRequest.setSize(null);
        when(projectMembershipProjectVisibilityTypeMapConverter.convert(memberships)).thenReturn(Map.of());

        TaskSearchFilterVo taskSearchFilterVo = taskFilterRequestConverter.convert(taskFilterRequest, memberships);

        assertThat(taskSearchFilterVo.getPage()).isZero();
        assertThat(taskSearchFilterVo.getSize()).isEqualTo(250);
        assertThat(taskSearchFilterVo.getSort()).isEqualTo(FilterSort.IDATE_DESC);
    }
}

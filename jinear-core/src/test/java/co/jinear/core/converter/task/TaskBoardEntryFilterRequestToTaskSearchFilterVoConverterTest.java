package co.jinear.core.converter.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.project.ProjectMembershipProjectVisibilityTypeMapConverter;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
import co.jinear.core.model.request.task.TaskBoardEntryFilterRequest;
import co.jinear.core.model.vo.task.TaskSearchFilterVo;
import co.jinear.core.model.enumtype.FilterSort;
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

class TaskBoardEntryFilterRequestToTaskSearchFilterVoConverterTest extends BaseTest {

    @Mock
    private ProjectMembershipProjectVisibilityTypeMapConverter projectMembershipProjectVisibilityTypeMapConverter;

    private TaskBoardEntryFilterRequestToTaskSearchFilterVoConverter converter;

    @BeforeEach
    void setUp() {
        converter = Mappers.getMapper(TaskBoardEntryFilterRequestToTaskSearchFilterVoConverter.class);
        ReflectionTestUtils.setField(converter, "projectMembershipProjectVisibilityTypeMapConverter", projectMembershipProjectVisibilityTypeMapConverter);
    }

    @Test
    void should_map_every_filter_field_and_force_board_scope_and_board_order_sort() {
        ZonedDateTime start = ZonedDateTime.parse("2026-05-01T00:00:00Z");
        ZonedDateTime end = ZonedDateTime.parse("2026-05-31T00:00:00Z");
        TaskBoardEntryFilterRequest request = new TaskBoardEntryFilterRequest();
        request.setTopicIds(List.of("topic-1"));
        request.setOwnerIds(List.of("owner-1"));
        request.setAssigneeIds(List.of("assignee-1"));
        request.setCollaboratorIds(List.of("collaborator-1"));
        request.setWorkflowStatusIdList(List.of("status-1"));
        request.setWorkflowStateGroups(List.of(ProjectWorkflowStateGroup.STARTED));
        request.setTimespanStart(start);
        request.setTimespanEnd(end);
        List<ProjectMemberDto> memberships = List.of(new ProjectMemberDto());
        Map<ProjectTaskVisibilityType, List<ProjectMemberDto>> projectMemberMap = Map.of(ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS, memberships);
        when(projectMembershipProjectVisibilityTypeMapConverter.convert(memberships)).thenReturn(projectMemberMap);

        TaskSearchFilterVo result = converter.convert("board-1", request, 3, memberships);

        assertThat(result.getTopicIds()).containsExactly("topic-1");
        assertThat(result.getOwnerIds()).containsExactly("owner-1");
        assertThat(result.getAssigneeIds()).containsExactly("assignee-1");
        assertThat(result.getCollaboratorIds()).containsExactly("collaborator-1");
        assertThat(result.getWorkflowStatusIdList()).containsExactly("status-1");
        assertThat(result.getWorkflowStateGroups()).containsExactly(ProjectWorkflowStateGroup.STARTED);
        assertThat(result.getTimespanStart()).isEqualTo(start);
        assertThat(result.getTimespanEnd()).isEqualTo(end);
        assertThat(result.getPage()).isEqualTo(3);
        assertThat(result.getProjectMemberMap()).isSameAs(projectMemberMap);
        assertThat(result.getTaskboardIds()).containsExactly("board-1");
        assertThat(result.getSort()).isEqualTo(FilterSort.TASK_BOARD_ORDER);
    }

    @Test
    void should_keep_default_page_when_page_is_null() {
        TaskBoardEntryFilterRequest request = new TaskBoardEntryFilterRequest();
        List<ProjectMemberDto> memberships = List.of();
        when(projectMembershipProjectVisibilityTypeMapConverter.convert(memberships)).thenReturn(Map.of());

        TaskSearchFilterVo result = converter.convert("board-1", request, null, memberships);

        assertThat(result.getPage()).isZero();
        assertThat(result.getTopicIds()).isNull();
    }
}

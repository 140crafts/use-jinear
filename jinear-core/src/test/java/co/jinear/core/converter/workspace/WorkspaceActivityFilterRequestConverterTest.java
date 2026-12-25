package co.jinear.core.converter.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.project.ProjectMembershipProjectVisibilityTypeMapConverter;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
import co.jinear.core.model.request.workspace.WorkspaceActivityFilterRequest;
import co.jinear.core.model.vo.workspace.WorkspaceActivityFilterVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class WorkspaceActivityFilterRequestConverterTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";
    private static final int PAGE = 3;
    private static final int SIZE = 10;

    @Mock
    private ProjectMembershipProjectVisibilityTypeMapConverter projectMembershipProjectVisibilityTypeMapConverter;

    private WorkspaceActivityFilterRequestConverter converter;

    @BeforeEach
    void setUp() {
        converter = new WorkspaceActivityFilterRequestConverterImpl();
        ReflectionTestUtils.setField(converter, "projectMembershipProjectVisibilityTypeMapConverter", projectMembershipProjectVisibilityTypeMapConverter);
    }

    @Test
    void should_map_request_fields_and_membership_map() {
        WorkspaceActivityFilterRequest request = new WorkspaceActivityFilterRequest();
        request.setPage(PAGE);
        request.setSize(SIZE);
        request.setWorkspaceId(WORKSPACE_ID);
        request.setTaskIds(List.of("task-1", "task-2"));
        List<ProjectMemberDto> memberships = List.of(new ProjectMemberDto());
        Map<ProjectTaskVisibilityType, List<ProjectMemberDto>> membershipMap = Map.of(ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS, memberships);
        when(projectMembershipProjectVisibilityTypeMapConverter.convert(memberships)).thenReturn(membershipMap);

        WorkspaceActivityFilterVo result = converter.convert(request, memberships);

        assertThat(result.getPage()).isEqualTo(PAGE);
        assertThat(result.getSize()).isEqualTo(SIZE);
        assertThat(result.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(result.getTaskIds()).containsExactly("task-1", "task-2");
        assertThat(result.getProjectMemberMap()).isSameAs(membershipMap);
    }

    @Test
    void should_keep_default_page_and_size_when_request_has_none() {
        WorkspaceActivityFilterRequest request = new WorkspaceActivityFilterRequest();
        request.setPage(null);
        request.setSize(null);
        request.setWorkspaceId(WORKSPACE_ID);
        List<ProjectMemberDto> memberships = List.of();

        WorkspaceActivityFilterVo result = converter.convert(request, memberships);

        assertThat(result.getPage()).isZero();
        assertThat(result.getSize()).isEqualTo(25);
        assertThat(result.getTaskIds()).isNull();
    }
}

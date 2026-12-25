package co.jinear.core.converter.project;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.project.workflow.ProjectWorkflowStatusDto;
import co.jinear.core.model.entity.project.ProjectWorkflowStatus;
import co.jinear.core.model.enumtype.icon.AppIconEnumType;
import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
import co.jinear.core.model.vo.project.workflow.InitializeProjectWorkflowStatusVo;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class ProjectWorkflowStatusConverterTest extends BaseTest {

    private static final String STATUS_ID = "status-1";
    private static final String PROJECT_ID = "project-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String NAME = "In review";
    private static final int ORDER = 4;
    private static final String ICON_COLOR = "2863d9";

    private final ProjectWorkflowStatusConverter converter = Mappers.getMapper(ProjectWorkflowStatusConverter.class);

    @Test
    void should_map_entity_to_dto() {
        ProjectWorkflowStatus projectWorkflowStatus = new ProjectWorkflowStatus();
        projectWorkflowStatus.setProjectWorkflowStatusId(STATUS_ID);
        projectWorkflowStatus.setProjectId(PROJECT_ID);
        projectWorkflowStatus.setWorkspaceId(WORKSPACE_ID);
        projectWorkflowStatus.setWorkflowStateGroup(ProjectWorkflowStateGroup.STARTED);
        projectWorkflowStatus.setName(NAME);
        projectWorkflowStatus.setOrder(ORDER);
        projectWorkflowStatus.setIcon(AppIconEnumType.ROCKET);
        projectWorkflowStatus.setIconColor(ICON_COLOR);

        ProjectWorkflowStatusDto result = converter.map(projectWorkflowStatus);

        assertThat(result.getProjectWorkflowStatusId()).isEqualTo(STATUS_ID);
        assertThat(result.getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(result.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(result.getWorkflowStateGroup()).isEqualTo(ProjectWorkflowStateGroup.STARTED);
        assertThat(result.getName()).isEqualTo(NAME);
        assertThat(result.getOrder()).isEqualTo(ORDER);
        assertThat(result.getIcon()).isEqualTo(AppIconEnumType.ROCKET);
        assertThat(result.getIconColor()).isEqualTo(ICON_COLOR);
    }

    @Test
    void should_map_null_entity_to_null_dto() {
        ProjectWorkflowStatus projectWorkflowStatus = null;

        ProjectWorkflowStatusDto result = converter.map(projectWorkflowStatus);

        assertThat(result).isNull();
    }

    @Test
    void should_map_initialize_vo_to_entity() {
        InitializeProjectWorkflowStatusVo vo = new InitializeProjectWorkflowStatusVo(PROJECT_ID, WORKSPACE_ID, ProjectWorkflowStateGroup.COMPLETED, NAME);

        ProjectWorkflowStatus result = converter.map(vo);

        assertThat(result.getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(result.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(result.getWorkflowStateGroup()).isEqualTo(ProjectWorkflowStateGroup.COMPLETED);
        assertThat(result.getName()).isEqualTo(NAME);
        assertThat(result.getProjectWorkflowStatusId()).isNull();
        assertThat(result.getOrder()).isNull();
        assertThat(result.getIcon()).isNull();
        assertThat(result.getIconColor()).isNull();
    }

    @Test
    void should_map_null_initialize_vo_to_null_entity() {
        InitializeProjectWorkflowStatusVo vo = null;

        ProjectWorkflowStatus result = converter.map(vo);

        assertThat(result).isNull();
    }
}

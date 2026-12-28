package co.jinear.core.converter.project;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.project.workflow.ProjectWorkflowStatusDto;
import co.jinear.core.model.entity.project.Project;
import co.jinear.core.model.entity.project.ProjectWorkflowStatus;
import co.jinear.core.model.enumtype.project.ProjectJoinMethodType;
import co.jinear.core.model.enumtype.project.ProjectStateType;
import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
import co.jinear.core.model.enumtype.project.ProjectVisibilityType;
import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.util.Date;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class ProjectDtoConverterTest extends BaseTest {

    private static final String PROJECT_ID = "project-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String NAME = "Engineering";
    private static final String USERNAME = "engineering";
    private static final String TAG = "eng";
    private static final String STATUS_ID = "status-1";
    private static final String STATUS_NAME = "Backlog";
    private static final int STATUS_ORDER = 7;

    private final ProjectDtoConverter converter = Mappers.getMapper(ProjectDtoConverter.class);

    @Test
    void should_map() {
        Date createdDate = new Date(1_000L);
        ProjectWorkflowStatus status = new ProjectWorkflowStatus();
        status.setProjectWorkflowStatusId(STATUS_ID);
        status.setProjectId(PROJECT_ID);
        status.setWorkspaceId(WORKSPACE_ID);
        status.setWorkflowStateGroup(ProjectWorkflowStateGroup.BACKLOG);
        status.setName(STATUS_NAME);
        status.setOrder(STATUS_ORDER);
        Project project = new Project();
        project.setProjectId(PROJECT_ID);
        project.setWorkspaceId(WORKSPACE_ID);
        project.setName(NAME);
        project.setUsername(USERNAME);
        project.setTag(TAG);
        project.setVisibility(ProjectVisibilityType.HIDDEN);
        project.setJoinMethod(ProjectJoinMethodType.ON_DEMAND);
        project.setTaskVisibility(ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
        project.setProjectState(ProjectStateType.ARCHIVED);
        project.setCreatedDate(createdDate);
        project.setWorkflowStatuses(Set.of(status));

        ProjectDto result = converter.map(project);

        assertThat(result.getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(result.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(result.getName()).isEqualTo(NAME);
        assertThat(result.getUsername()).isEqualTo(USERNAME);
        assertThat(result.getTag()).isEqualTo(TAG);
        assertThat(result.getVisibility()).isEqualTo(ProjectVisibilityType.HIDDEN);
        assertThat(result.getJoinMethod()).isEqualTo(ProjectJoinMethodType.ON_DEMAND);
        assertThat(result.getTaskVisibility()).isEqualTo(ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
        assertThat(result.getProjectState()).isEqualTo(ProjectStateType.ARCHIVED);
        assertThat(result.getCreatedDate()).isEqualTo(createdDate);
        assertThat(result.getWorkflowStatuses()).hasSize(1);
        ProjectWorkflowStatusDto statusDto = result.getWorkflowStatuses().iterator().next();
        assertThat(statusDto.getProjectWorkflowStatusId()).isEqualTo(STATUS_ID);
        assertThat(statusDto.getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(statusDto.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(statusDto.getWorkflowStateGroup()).isEqualTo(ProjectWorkflowStateGroup.BACKLOG);
        assertThat(statusDto.getName()).isEqualTo(STATUS_NAME);
        assertThat(statusDto.getOrder()).isEqualTo(STATUS_ORDER);
    }

    @Test
    void should_map_project_without_workflow_statuses() {
        Project project = new Project();
        project.setProjectId(PROJECT_ID);

        ProjectDto result = converter.map(project);

        assertThat(result.getWorkflowStatuses()).isNull();
    }

    @Test
    void should_map_to_null_when_project_is_null() {
        ProjectDto result = converter.map(null);

        assertThat(result).isNull();
    }
}

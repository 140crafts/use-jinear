package co.jinear.core.converter.project;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.entity.project.Project;
import co.jinear.core.model.enumtype.project.ProjectJoinMethodType;
import co.jinear.core.model.enumtype.project.ProjectStateType;
import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
import co.jinear.core.model.enumtype.project.ProjectVisibilityType;
import co.jinear.core.model.vo.project.ProjectInitializeVo;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class ProjectConverterTest extends BaseTest {

    private static final String INITIALIZED_BY = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String NAME = "Engineering";
    private static final String USERNAME = "engineering";
    private static final String TAG = "eng";

    private final ProjectConverter converter = Mappers.getMapper(ProjectConverter.class);

    @Test
    void should_map() {
        ProjectInitializeVo projectInitializeVo = new ProjectInitializeVo();
        projectInitializeVo.setInitializedBy(INITIALIZED_BY);
        projectInitializeVo.setWorkspaceId(WORKSPACE_ID);
        projectInitializeVo.setName(NAME);
        projectInitializeVo.setUsername(USERNAME);
        projectInitializeVo.setTag(TAG);
        projectInitializeVo.setVisibility(ProjectVisibilityType.HIDDEN);
        projectInitializeVo.setJoinMethod(ProjectJoinMethodType.ON_DEMAND);
        projectInitializeVo.setTaskVisibility(ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
        projectInitializeVo.setProjectState(ProjectStateType.ARCHIVED);

        Project result = converter.map(projectInitializeVo);

        assertThat(result.getInitializedBy()).isEqualTo(INITIALIZED_BY);
        assertThat(result.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(result.getName()).isEqualTo(NAME);
        assertThat(result.getUsername()).isEqualTo(USERNAME);
        assertThat(result.getTag()).isEqualTo(TAG);
        assertThat(result.getVisibility()).isEqualTo(ProjectVisibilityType.HIDDEN);
        assertThat(result.getJoinMethod()).isEqualTo(ProjectJoinMethodType.ON_DEMAND);
        assertThat(result.getTaskVisibility()).isEqualTo(ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
        assertThat(result.getProjectState()).isEqualTo(ProjectStateType.ARCHIVED);
        assertThat(result.getProjectId()).isNull();
    }

    @Test
    void should_map_project_state_active_by_default() {
        ProjectInitializeVo projectInitializeVo = new ProjectInitializeVo();

        Project result = converter.map(projectInitializeVo);

        assertThat(result.getProjectState()).isEqualTo(ProjectStateType.ACTIVE);
    }

    @Test
    void should_map_to_null_when_vo_is_null() {
        Project result = converter.map(null);

        assertThat(result).isNull();
    }
}

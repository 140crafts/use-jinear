package co.jinear.core.converter.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.project.ProjectDtoConverter;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.workspace.WorkspaceDisplayPreferenceDto;
import co.jinear.core.model.entity.project.Project;
import co.jinear.core.model.entity.username.Username;
import co.jinear.core.model.entity.workspace.Workspace;
import co.jinear.core.model.entity.workspace.WorkspaceDisplayPreference;
import co.jinear.core.model.entity.workspace.WorkspaceSetting;
import co.jinear.core.model.enumtype.workspace.WorkspaceJoinType;
import co.jinear.core.model.enumtype.workspace.WorkspaceTier;
import co.jinear.core.model.enumtype.workspace.WorkspaceVisibilityType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class WorkspaceDisplayPreferenceConverterTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PROJECT_ID = "project-1";
    private static final String WORKSPACE_TITLE = "Jinear";
    private static final String WORKSPACE_USERNAME = "jinear";

    @Mock
    private ProjectDtoConverter projectDtoConverter;

    private WorkspaceDisplayPreferenceConverter converter;

    @BeforeEach
    void setUp() {
        converter = new WorkspaceDisplayPreferenceConverterImpl(projectDtoConverter);
    }

    @Test
    void should_map() {
        Username username = new Username();
        username.setUsername(WORKSPACE_USERNAME);
        WorkspaceSetting workspaceSetting = new WorkspaceSetting();
        workspaceSetting.setVisibility(WorkspaceVisibilityType.HIDDEN_LISTED);
        workspaceSetting.setJoinType(WorkspaceJoinType.WITH_REQUEST);
        Workspace workspace = new Workspace();
        workspace.setWorkspaceId(WORKSPACE_ID);
        workspace.setTitle(WORKSPACE_TITLE);
        workspace.setTier(WorkspaceTier.PRO);
        workspace.setUsername(username);
        workspace.setSettings(workspaceSetting);
        Project project = new Project();
        project.setProjectId(PROJECT_ID);
        ProjectDto projectDto = new ProjectDto();
        WorkspaceDisplayPreference workspaceDisplayPreference = new WorkspaceDisplayPreference();
        workspaceDisplayPreference.setAccountId(ACCOUNT_ID);
        workspaceDisplayPreference.setPreferredWorkspaceId(WORKSPACE_ID);
        workspaceDisplayPreference.setPreferredProjectId(PROJECT_ID);
        workspaceDisplayPreference.setWorkspace(workspace);
        workspaceDisplayPreference.setProject(project);
        when(projectDtoConverter.map(project)).thenReturn(projectDto);

        WorkspaceDisplayPreferenceDto result = converter.map(workspaceDisplayPreference);

        assertThat(result.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(result.getPreferredWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(result.getPreferredProjectId()).isEqualTo(PROJECT_ID);
        assertThat(result.getWorkspace().getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(result.getWorkspace().getTitle()).isEqualTo(WORKSPACE_TITLE);
        assertThat(result.getWorkspace().getTier()).isEqualTo(WorkspaceTier.PRO);
        assertThat(result.getWorkspace().getUsername()).isEqualTo(WORKSPACE_USERNAME);
        assertThat(result.getWorkspace().getSettings().getVisibility()).isEqualTo(WorkspaceVisibilityType.HIDDEN_LISTED);
        assertThat(result.getWorkspace().getSettings().getJoinType()).isEqualTo(WorkspaceJoinType.WITH_REQUEST);
        assertThat(result.getProject()).isSameAs(projectDto);
    }

    @Test
    void should_map_to_null_when_preference_is_null() {
        WorkspaceDisplayPreferenceDto result = converter.map(null);

        assertThat(result).isNull();
    }

    @Test
    void should_map_preference_without_workspace_and_project() {
        WorkspaceDisplayPreference workspaceDisplayPreference = new WorkspaceDisplayPreference();
        workspaceDisplayPreference.setAccountId(ACCOUNT_ID);

        WorkspaceDisplayPreferenceDto result = converter.map(workspaceDisplayPreference);

        assertThat(result.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(result.getWorkspace()).isNull();
        assertThat(result.getProject()).isNull();
    }
}

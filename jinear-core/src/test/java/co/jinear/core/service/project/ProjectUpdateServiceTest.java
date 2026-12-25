package co.jinear.core.service.project;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.project.ProjectDtoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.entity.project.Project;
import co.jinear.core.model.enumtype.icon.AppIconEnumType;
import co.jinear.core.model.enumtype.project.ProjectStateType;
import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
import co.jinear.core.repository.ProjectRepository;
import co.jinear.core.service.task.TaskFtsRefreshService;
import co.jinear.core.validator.project.ProjectValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ProjectUpdateServiceTest extends BaseTest {

    private static final String PROJECT_ID = "project-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String CURRENT_NAME = "Core";
    private static final String NEW_NAME = "Platform";

    @Mock
    private ProjectRetrieveService projectRetrieveService;
    @Mock
    private ProjectRepository projectRepository;
    @Mock
    private TaskFtsRefreshService taskFtsRefreshService;
    @Mock
    private ProjectValidator projectValidator;
    @Mock
    private ProjectDtoConverter projectDtoConverter;

    private ProjectUpdateService projectUpdateService;

    private Project project;

    @BeforeEach
    void setUp() {
        projectUpdateService = new ProjectUpdateService(projectRetrieveService, projectRepository, taskFtsRefreshService, projectValidator, projectDtoConverter);
        project = new Project();
        project.setProjectId(PROJECT_ID);
        project.setWorkspaceId(WORKSPACE_ID);
        project.setName(CURRENT_NAME);
        project.setTaskVisibility(ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS);
        project.setProjectState(ProjectStateType.ACTIVE);
    }

    @Test
    void should_save_task_visibility_and_mark_search_index_dirty() {
        when(projectRetrieveService.retrieveEntity(PROJECT_ID)).thenReturn(project);

        projectUpdateService.updateProjectTaskVisibilityType(PROJECT_ID, ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);

        assertThat(project.getTaskVisibility()).isEqualTo(ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
        InOrder inOrder = Mockito.inOrder(projectRepository, taskFtsRefreshService);
        inOrder.verify(projectRepository).save(project);
        inOrder.verify(taskFtsRefreshService).markDirty();
    }

    @Test
    void should_validate_and_save_new_name_and_mark_search_index_dirty() {
        when(projectRetrieveService.retrieveEntity(PROJECT_ID)).thenReturn(project);

        projectUpdateService.updateProjectName(PROJECT_ID, NEW_NAME);

        assertThat(project.getName()).isEqualTo(NEW_NAME);
        InOrder inOrder = Mockito.inOrder(projectValidator, projectRepository, taskFtsRefreshService);
        inOrder.verify(projectValidator).validateProjectNameIsNotUsedInWorkspace(NEW_NAME, WORKSPACE_ID);
        inOrder.verify(projectRepository).save(project);
        inOrder.verify(taskFtsRefreshService).markDirty();
    }

    @Test
    void should_do_nothing_when_name_is_not_changed() {
        when(projectRetrieveService.retrieveEntity(PROJECT_ID)).thenReturn(project);

        projectUpdateService.updateProjectName(PROJECT_ID, CURRENT_NAME);

        verifyNoInteractions(projectValidator, projectRepository, taskFtsRefreshService);
    }

    @Test
    void should_keep_old_name_when_new_name_is_taken() {
        when(projectRetrieveService.retrieveEntity(PROJECT_ID)).thenReturn(project);
        doThrow(new BusinessException("workspace.project.project-name-is-taken")).when(projectValidator).validateProjectNameIsNotUsedInWorkspace(NEW_NAME, WORKSPACE_ID);

        assertThatThrownBy(() -> projectUpdateService.updateProjectName(PROJECT_ID, NEW_NAME))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.project.project-name-is-taken");

        assertThat(project.getName()).isEqualTo(CURRENT_NAME);
        verify(projectRepository, never()).save(any(Project.class));
        verifyNoInteractions(taskFtsRefreshService);
    }

    @Test
    void should_save_icon_and_icon_color() {
        ProjectDto projectDto = new ProjectDto();
        AppIconEnumType icon = AppIconEnumType.values()[0];
        when(projectRetrieveService.retrieveEntity(PROJECT_ID)).thenReturn(project);
        when(projectRepository.save(project)).thenReturn(project);
        when(projectDtoConverter.map(project)).thenReturn(projectDto);

        ProjectDto result = projectUpdateService.changeProjectIconAndIconColor(PROJECT_ID, icon, "ff8800");

        assertThat(result).isSameAs(projectDto);
        assertThat(project.getIcon()).isEqualTo(icon);
        assertThat(project.getIconColor()).isEqualTo("ff8800");
    }

    @Test
    void should_clear_icon_and_store_null_when_icon_color_is_empty() {
        project.setIcon(AppIconEnumType.values()[0]);
        project.setIconColor("ff8800");
        when(projectRetrieveService.retrieveEntity(PROJECT_ID)).thenReturn(project);

        projectUpdateService.changeProjectIconAndIconColor(PROJECT_ID, null, "");

        assertThat(project.getIcon()).isNull();
        assertThat(project.getIconColor()).isNull();
        verify(projectRepository).save(project);
    }

    @Test
    void should_save_project_state_without_marking_search_index_dirty() {
        when(projectRetrieveService.retrieveEntity(PROJECT_ID)).thenReturn(project);

        projectUpdateService.updateProjectState(PROJECT_ID, ProjectStateType.ARCHIVED);

        assertThat(project.getProjectState()).isEqualTo(ProjectStateType.ARCHIVED);
        verify(projectRepository).save(project);
        verifyNoInteractions(taskFtsRefreshService);
    }
}

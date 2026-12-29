package co.jinear.core.validator.project;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.service.project.ProjectRetrieveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

class ProjectValidatorTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PROJECT_NAME = "Jinear IT";
    private static final String PROJECT_TAG = "jit";
    private static final String PROJECT_USERNAME = "jit";
    private static final List<String> PROJECT_IDS = List.of("project-1", "project-2");

    @Mock
    private ProjectRetrieveService projectRetrieveService;

    private ProjectValidator projectValidator;

    @BeforeEach
    void setUp() {
        projectValidator = new ProjectValidator(projectRetrieveService);
    }

    @Test
    void should_pass_when_project_name_is_free() {
        when(projectRetrieveService.retrieveProjectIncludingPassivesByNameOptional(PROJECT_NAME, WORKSPACE_ID)).thenReturn(Optional.empty());

        projectValidator.validateProjectNameIsNotUsedInWorkspace(PROJECT_NAME, WORKSPACE_ID);
    }

    @Test
    void should_throw_exception_when_project_name_is_taken() {
        when(projectRetrieveService.retrieveProjectIncludingPassivesByNameOptional(PROJECT_NAME, WORKSPACE_ID)).thenReturn(Optional.of(new ProjectDto()));

        assertThatThrownBy(() -> projectValidator.validateProjectNameIsNotUsedInWorkspace(PROJECT_NAME, WORKSPACE_ID))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.project.project-name-is-taken");
    }

    @Test
    void should_pass_when_project_tag_is_free() {
        when(projectRetrieveService.retrieveProjectByTagOptional(PROJECT_TAG, WORKSPACE_ID)).thenReturn(Optional.empty());

        projectValidator.validateProjectTagIsNotUsedInWorkspace(PROJECT_TAG, WORKSPACE_ID);
    }

    @Test
    void should_throw_exception_when_project_tag_is_taken() {
        when(projectRetrieveService.retrieveProjectByTagOptional(PROJECT_TAG, WORKSPACE_ID)).thenReturn(Optional.of(new ProjectDto()));

        assertThatThrownBy(() -> projectValidator.validateProjectTagIsNotUsedInWorkspace(PROJECT_TAG, WORKSPACE_ID))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.project.project-tag-is-taken");
    }

    @Test
    void should_pass_when_project_username_is_free() {
        when(projectRetrieveService.retrieveProjectByUsernameOptional(PROJECT_USERNAME, WORKSPACE_ID)).thenReturn(Optional.empty());

        projectValidator.validateProjectUsernameIsNotUsedInWorkspace(PROJECT_USERNAME, WORKSPACE_ID);
    }

    @Test
    void should_throw_exception_when_project_username_is_taken() {
        when(projectRetrieveService.retrieveProjectByUsernameOptional(PROJECT_USERNAME, WORKSPACE_ID)).thenReturn(Optional.of(new ProjectDto()));

        assertThatThrownBy(() -> projectValidator.validateProjectUsernameIsNotUsedInWorkspace(PROJECT_USERNAME, WORKSPACE_ID))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.project.project-username-is-taken");
    }

    @Test
    void should_pass_when_all_projects_exist_and_are_active_in_workspace() {
        when(projectRetrieveService.checkAllExistsAndActiveWithinSameWorkspace(WORKSPACE_ID, PROJECT_IDS)).thenReturn(true);

        projectValidator.validateAllExistsAndActiveWithinSameWorkspace(WORKSPACE_ID, PROJECT_IDS);
    }

    @Test
    void should_throw_exception_when_any_project_is_missing_or_not_active() {
        when(projectRetrieveService.checkAllExistsAndActiveWithinSameWorkspace(WORKSPACE_ID, PROJECT_IDS)).thenReturn(false);

        assertThatThrownBy(() -> projectValidator.validateAllExistsAndActiveWithinSameWorkspace(WORKSPACE_ID, PROJECT_IDS))
                .isInstanceOf(NotFoundException.class);
    }
}

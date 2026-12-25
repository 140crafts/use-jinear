package co.jinear.core.validator.project;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.team.TeamDto;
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
    private static final String TEAM_NAME = "Jinear IT";
    private static final String TEAM_TAG = "jit";
    private static final String TEAM_USERNAME = "jit";
    private static final List<String> TEAM_IDS = List.of("team-1", "team-2");

    @Mock
    private ProjectRetrieveService projectRetrieveService;

    private ProjectValidator projectValidator;

    @BeforeEach
    void setUp() {
        projectValidator = new ProjectValidator(projectRetrieveService);
    }

    @Test
    void should_pass_when_team_name_is_free() {
        when(projectRetrieveService.retrieveProjectIncludingPassivesByNameOptional(TEAM_NAME, WORKSPACE_ID)).thenReturn(Optional.empty());

        projectValidator.validateProjectNameIsNotUsedInWorkspace(TEAM_NAME, WORKSPACE_ID);
    }

    @Test
    void should_throw_exception_when_team_name_is_taken() {
        when(projectRetrieveService.retrieveProjectIncludingPassivesByNameOptional(TEAM_NAME, WORKSPACE_ID)).thenReturn(Optional.of(new TeamDto()));

        assertThatThrownBy(() -> projectValidator.validateProjectNameIsNotUsedInWorkspace(TEAM_NAME, WORKSPACE_ID))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.team.team-name-is-taken");
    }

    @Test
    void should_pass_when_team_tag_is_free() {
        when(projectRetrieveService.retrieveProjectByTagOptional(TEAM_TAG, WORKSPACE_ID)).thenReturn(Optional.empty());

        projectValidator.validateProjectTagIsNotUsedInWorkspace(TEAM_TAG, WORKSPACE_ID);
    }

    @Test
    void should_throw_exception_when_team_tag_is_taken() {
        when(projectRetrieveService.retrieveProjectByTagOptional(TEAM_TAG, WORKSPACE_ID)).thenReturn(Optional.of(new TeamDto()));

        assertThatThrownBy(() -> projectValidator.validateProjectTagIsNotUsedInWorkspace(TEAM_TAG, WORKSPACE_ID))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.team.team-tag-is-taken");
    }

    @Test
    void should_pass_when_team_username_is_free() {
        when(projectRetrieveService.retrieveProjectByUsernameOptional(TEAM_USERNAME, WORKSPACE_ID)).thenReturn(Optional.empty());

        projectValidator.validateProjectUsernameIsNotUsedInWorkspace(TEAM_USERNAME, WORKSPACE_ID);
    }

    @Test
    void should_throw_exception_when_team_username_is_taken() {
        when(projectRetrieveService.retrieveProjectByUsernameOptional(TEAM_USERNAME, WORKSPACE_ID)).thenReturn(Optional.of(new TeamDto()));

        assertThatThrownBy(() -> projectValidator.validateProjectUsernameIsNotUsedInWorkspace(TEAM_USERNAME, WORKSPACE_ID))
                .isInstanceOf(BusinessException.class)
                .hasMessage("workspace.team.team-username-is-taken");
    }

    @Test
    void should_pass_when_all_teams_exist_and_are_active_in_workspace() {
        when(projectRetrieveService.checkAllExistsAndActiveWithinSameWorkspace(WORKSPACE_ID, TEAM_IDS)).thenReturn(true);

        projectValidator.validateAllExistsAndActiveWithinSameWorkspace(WORKSPACE_ID, TEAM_IDS);
    }

    @Test
    void should_throw_exception_when_any_team_is_missing_or_not_active() {
        when(projectRetrieveService.checkAllExistsAndActiveWithinSameWorkspace(WORKSPACE_ID, TEAM_IDS)).thenReturn(false);

        assertThatThrownBy(() -> projectValidator.validateAllExistsAndActiveWithinSameWorkspace(WORKSPACE_ID, TEAM_IDS))
                .isInstanceOf(NotFoundException.class);
    }
}

package co.jinear.core.validator.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.task.TaskBoardDto;
import co.jinear.core.service.task.board.TaskBoardRetrieveService;
import co.jinear.core.validator.project.ProjectAccessValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TaskBoardAccessValidatorTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PROJECT_ID = "project-1";
    private static final String BOARD_ID = "board-1";

    @Mock
    private TaskBoardRetrieveService taskBoardRetrieveService;
    @Mock
    private ProjectAccessValidator projectAccessValidator;

    private TaskBoardAccessValidator taskBoardAccessValidator;

    @BeforeEach
    void setUp() {
        taskBoardAccessValidator = new TaskBoardAccessValidator(taskBoardRetrieveService, projectAccessValidator);
    }

    @Test
    void should_validate_project_access_of_board_when_board_id_is_given() {
        TaskBoardDto taskBoardDto = board();
        when(taskBoardRetrieveService.retrieve(BOARD_ID)).thenReturn(taskBoardDto);

        taskBoardAccessValidator.validateHasTaskBoardAccess(BOARD_ID, ACCOUNT_ID);

        InOrder inOrder = Mockito.inOrder(taskBoardRetrieveService, projectAccessValidator);
        inOrder.verify(taskBoardRetrieveService).retrieve(BOARD_ID);
        inOrder.verify(projectAccessValidator).validateProjectAccess(ACCOUNT_ID, PROJECT_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_throw_exception_when_board_is_not_found() {
        when(taskBoardRetrieveService.retrieve(BOARD_ID)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> taskBoardAccessValidator.validateHasTaskBoardAccess(BOARD_ID, ACCOUNT_ID))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(projectAccessValidator);
    }

    @Test
    void should_validate_project_access_when_board_dto_is_given() {
        TaskBoardDto taskBoardDto = board();

        taskBoardAccessValidator.validateHasTaskBoardAccess(taskBoardDto, ACCOUNT_ID);

        Mockito.verify(projectAccessValidator).validateProjectAccess(ACCOUNT_ID, PROJECT_ID);
        verifyNoInteractions(taskBoardRetrieveService);
    }

    @Test
    void should_throw_exception_when_account_has_no_project_access_of_board() {
        TaskBoardDto taskBoardDto = board();
        doThrow(new NoAccessException()).when(projectAccessValidator).validateProjectAccess(ACCOUNT_ID, PROJECT_ID);

        assertThatThrownBy(() -> taskBoardAccessValidator.validateHasTaskBoardAccess(taskBoardDto, ACCOUNT_ID))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_validate_admin_access_when_board_dto_is_given_for_admin_check() {
        TaskBoardDto taskBoardDto = board();

        taskBoardAccessValidator.validateHasTaskBoardProjectAdminOrTaskBoardWorkspaceAdmin(taskBoardDto, ACCOUNT_ID);

        Mockito.verify(projectAccessValidator).validateProjectAdminOrWorkspaceAdminOrWorkspaceOwner(ACCOUNT_ID, WORKSPACE_ID, PROJECT_ID);
        verifyNoInteractions(taskBoardRetrieveService);
    }

    @Test
    void should_throw_exception_when_account_is_not_admin_for_board_dto_admin_check() {
        TaskBoardDto taskBoardDto = board();
        doThrow(new NoAccessException()).when(projectAccessValidator).validateProjectAdminOrWorkspaceAdminOrWorkspaceOwner(ACCOUNT_ID, WORKSPACE_ID, PROJECT_ID);

        assertThatThrownBy(() -> taskBoardAccessValidator.validateHasTaskBoardProjectAdminOrTaskBoardWorkspaceAdmin(taskBoardDto, ACCOUNT_ID))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_validate_admin_access_when_board_id_is_given_for_admin_check() {
        TaskBoardDto taskBoardDto = board();
        when(taskBoardRetrieveService.retrieve(BOARD_ID)).thenReturn(taskBoardDto);

        taskBoardAccessValidator.validateHasTaskBoardProjectAdminOrTaskBoardWorkspaceAdmin(BOARD_ID, ACCOUNT_ID);

        Mockito.verify(projectAccessValidator).validateProjectAdminOrWorkspaceAdminOrWorkspaceOwner(ACCOUNT_ID, WORKSPACE_ID, PROJECT_ID);
    }

    @Test
    void should_throw_exception_when_board_is_not_found_for_admin_check_by_id() {
        when(taskBoardRetrieveService.retrieve(BOARD_ID)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> taskBoardAccessValidator.validateHasTaskBoardProjectAdminOrTaskBoardWorkspaceAdmin(BOARD_ID, ACCOUNT_ID))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(projectAccessValidator);
    }

    private TaskBoardDto board() {
        TaskBoardDto taskBoardDto = new TaskBoardDto();
        taskBoardDto.setTaskBoardId(BOARD_ID);
        taskBoardDto.setWorkspaceId(WORKSPACE_ID);
        taskBoardDto.setProjectId(PROJECT_ID);
        return taskBoardDto;
    }
}

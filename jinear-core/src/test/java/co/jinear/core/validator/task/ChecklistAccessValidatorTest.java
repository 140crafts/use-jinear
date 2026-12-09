package co.jinear.core.validator.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.task.ChecklistDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.service.task.TaskRetrieveService;
import co.jinear.core.service.task.checklist.ChecklistRetrieveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ChecklistAccessValidatorTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String CHECKLIST_ID = "checklist-1";
    private static final String TASK_ID = "task-1";

    @Mock
    private ChecklistRetrieveService checklistRetrieveService;
    @Mock
    private TaskAccessValidator taskAccessValidator;
    @Mock
    private TaskRetrieveService taskRetrieveService;

    private ChecklistAccessValidator checklistAccessValidator;

    @BeforeEach
    void setUp() {
        checklistAccessValidator = new ChecklistAccessValidator(checklistRetrieveService, taskAccessValidator, taskRetrieveService);
    }

    @Test
    void should_return_task_after_task_access_of_checklist_is_validated() {
        ChecklistDto checklistDto = new ChecklistDto();
        checklistDto.setTaskId(TASK_ID);
        TaskDto taskDto = new TaskDto();
        when(checklistRetrieveService.retrieve(CHECKLIST_ID)).thenReturn(checklistDto);
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(taskDto);

        TaskDto result = checklistAccessValidator.validateHasChecklistAccess(ACCOUNT_ID, CHECKLIST_ID);

        assertThat(result).isSameAs(taskDto);
        InOrder inOrder = Mockito.inOrder(checklistRetrieveService, taskRetrieveService, taskAccessValidator);
        inOrder.verify(checklistRetrieveService).retrieve(CHECKLIST_ID);
        inOrder.verify(taskRetrieveService).retrievePlain(TASK_ID);
        inOrder.verify(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, taskDto);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_throw_exception_when_account_has_no_task_access() {
        ChecklistDto checklistDto = new ChecklistDto();
        checklistDto.setTaskId(TASK_ID);
        TaskDto taskDto = new TaskDto();
        when(checklistRetrieveService.retrieve(CHECKLIST_ID)).thenReturn(checklistDto);
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(taskDto);
        doThrow(new NoAccessException()).when(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, taskDto);

        assertThatThrownBy(() -> checklistAccessValidator.validateHasChecklistAccess(ACCOUNT_ID, CHECKLIST_ID))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_throw_exception_when_checklist_is_not_found() {
        when(checklistRetrieveService.retrieve(CHECKLIST_ID)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> checklistAccessValidator.validateHasChecklistAccess(ACCOUNT_ID, CHECKLIST_ID))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(taskRetrieveService, taskAccessValidator);
    }
}

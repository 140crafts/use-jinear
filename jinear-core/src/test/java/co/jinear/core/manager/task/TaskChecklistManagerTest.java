package co.jinear.core.manager.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.InitializeChecklistVoConverter;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.task.ChecklistDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.request.task.InitializeChecklistRequest;
import co.jinear.core.model.request.task.UpdateChecklistTitleRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.task.RetrieveChecklistResponse;
import co.jinear.core.model.vo.task.InitializeChecklistVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.passive.PassiveService;
import co.jinear.core.service.task.TaskActivityService;
import co.jinear.core.service.task.TaskRetrieveService;
import co.jinear.core.service.task.checklist.ChecklistRetrieveService;
import co.jinear.core.service.task.checklist.ChecklistService;
import co.jinear.core.validator.task.ChecklistAccessValidator;
import co.jinear.core.validator.task.TaskAccessValidator;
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

class TaskChecklistManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String SESSION_ID = "session-1";
    private static final String TASK_ID = "task-1";
    private static final String CHECKLIST_ID = "checklist-1";

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private TaskAccessValidator taskAccessValidator;
    @Mock
    private ChecklistService checklistService;
    @Mock
    private ChecklistRetrieveService checklistRetrieveService;
    @Mock
    private InitializeChecklistVoConverter initializeChecklistVoConverter;
    @Mock
    private PassiveService passiveService;
    @Mock
    private ChecklistAccessValidator checklistAccessValidator;
    @Mock
    private TaskActivityService taskActivityService;
    @Mock
    private TaskRetrieveService taskRetrieveService;

    private TaskChecklistManager taskChecklistManager;

    @BeforeEach
    void setUp() {
        taskChecklistManager = new TaskChecklistManager(
                sessionInfoService,
                taskAccessValidator,
                checklistService,
                checklistRetrieveService,
                initializeChecklistVoConverter,
                passiveService,
                checklistAccessValidator,
                taskActivityService,
                taskRetrieveService
        );
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
    }

    @Test
    void should_initialize_checklist_and_write_activity() {
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        InitializeChecklistRequest request = new InitializeChecklistRequest();
        request.setTaskId(TASK_ID);
        request.setTitle("Release");
        TaskDto taskDto = new TaskDto();
        InitializeChecklistVo initializeChecklistVo = new InitializeChecklistVo();
        ChecklistDto checklistDto = new ChecklistDto();
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(taskDto);
        when(initializeChecklistVoConverter.convert(ACCOUNT_ID, request)).thenReturn(initializeChecklistVo);
        when(checklistService.initializeChecklist(initializeChecklistVo)).thenReturn(checklistDto);

        RetrieveChecklistResponse response = taskChecklistManager.initializeChecklist(request);

        assertThat(response.getChecklistDto()).isSameAs(checklistDto);
        InOrder inOrder = Mockito.inOrder(taskRetrieveService, taskAccessValidator, initializeChecklistVoConverter, checklistService, taskActivityService);
        inOrder.verify(taskRetrieveService).retrievePlain(TASK_ID);
        inOrder.verify(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, taskDto);
        inOrder.verify(initializeChecklistVoConverter).convert(ACCOUNT_ID, request);
        inOrder.verify(checklistService).initializeChecklist(initializeChecklistVo);
        inOrder.verify(taskActivityService).initializeChecklistCreateActivity(ACCOUNT_ID, SESSION_ID, taskDto, checklistDto);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_throw_exception_when_initializing_checklist_without_task_access() {
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        InitializeChecklistRequest request = new InitializeChecklistRequest();
        request.setTaskId(TASK_ID);
        TaskDto taskDto = new TaskDto();
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(taskDto);
        doThrow(new NoAccessException()).when(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, taskDto);

        assertThatThrownBy(() -> taskChecklistManager.initializeChecklist(request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(checklistService, taskActivityService);
    }

    @Test
    void should_retrieve_checklist_after_access_is_validated() {
        ChecklistDto checklistDto = new ChecklistDto();
        when(checklistRetrieveService.retrieve(CHECKLIST_ID)).thenReturn(checklistDto);

        RetrieveChecklistResponse response = taskChecklistManager.retrieve(CHECKLIST_ID);

        assertThat(response.getChecklistDto()).isSameAs(checklistDto);
        InOrder inOrder = Mockito.inOrder(checklistAccessValidator, checklistRetrieveService);
        inOrder.verify(checklistAccessValidator).validateHasChecklistAccess(ACCOUNT_ID, CHECKLIST_ID);
        inOrder.verify(checklistRetrieveService).retrieve(CHECKLIST_ID);
    }

    @Test
    void should_throw_exception_when_retrieving_checklist_without_access() {
        doThrow(new NoAccessException()).when(checklistAccessValidator).validateHasChecklistAccess(ACCOUNT_ID, CHECKLIST_ID);

        assertThatThrownBy(() -> taskChecklistManager.retrieve(CHECKLIST_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(checklistRetrieveService);
    }

    @Test
    void should_passivize_checklist_assign_ownership_and_write_activity() {
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        ChecklistDto checklistDto = checklistOfTask();
        TaskDto taskDto = new TaskDto();
        when(checklistRetrieveService.retrieve(CHECKLIST_ID)).thenReturn(checklistDto);
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(taskDto);
        when(checklistService.passivizeChecklist(CHECKLIST_ID)).thenReturn("passive-1");

        BaseResponse response = taskChecklistManager.passivizeChecklist(CHECKLIST_ID);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(taskAccessValidator, checklistService, passiveService, taskActivityService);
        inOrder.verify(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, taskDto);
        inOrder.verify(checklistService).passivizeChecklist(CHECKLIST_ID);
        inOrder.verify(passiveService).assignOwnership("passive-1", ACCOUNT_ID);
        inOrder.verify(taskActivityService).initializeChecklistRemovedActivity(ACCOUNT_ID, SESSION_ID, taskDto, checklistDto);
    }

    @Test
    void should_throw_exception_when_passivizing_checklist_without_task_access() {
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        TaskDto taskDto = new TaskDto();
        when(checklistRetrieveService.retrieve(CHECKLIST_ID)).thenReturn(checklistOfTask());
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(taskDto);
        doThrow(new NoAccessException()).when(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, taskDto);

        assertThatThrownBy(() -> taskChecklistManager.passivizeChecklist(CHECKLIST_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(checklistService, passiveService, taskActivityService);
    }

    @Test
    void should_update_checklist_title_and_write_activity_with_old_and_new_checklist() {
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        UpdateChecklistTitleRequest request = new UpdateChecklistTitleRequest();
        request.setTitle("Renamed");
        ChecklistDto oldChecklist = checklistOfTask();
        ChecklistDto updatedChecklist = checklistOfTask();
        TaskDto taskDto = new TaskDto();
        when(checklistRetrieveService.retrieve(CHECKLIST_ID)).thenReturn(oldChecklist);
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(taskDto);
        when(checklistService.updateChecklistTitle(CHECKLIST_ID, "Renamed")).thenReturn(updatedChecklist);

        BaseResponse response = taskChecklistManager.updateChecklistLabel(CHECKLIST_ID, request);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(taskAccessValidator, checklistService, taskActivityService);
        inOrder.verify(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, taskDto);
        inOrder.verify(checklistService).updateChecklistTitle(CHECKLIST_ID, "Renamed");
        inOrder.verify(taskActivityService).initializeChecklistTitleChangedActivity(ACCOUNT_ID, SESSION_ID, taskDto, oldChecklist, updatedChecklist);
    }

    @Test
    void should_throw_exception_when_updating_checklist_title_without_task_access() {
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        UpdateChecklistTitleRequest request = new UpdateChecklistTitleRequest();
        request.setTitle("Renamed");
        TaskDto taskDto = new TaskDto();
        when(checklistRetrieveService.retrieve(CHECKLIST_ID)).thenReturn(checklistOfTask());
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(taskDto);
        doThrow(new NoAccessException()).when(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, taskDto);

        assertThatThrownBy(() -> taskChecklistManager.updateChecklistLabel(CHECKLIST_ID, request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(checklistService, taskActivityService);
    }

    private ChecklistDto checklistOfTask() {
        ChecklistDto checklistDto = new ChecklistDto();
        checklistDto.setChecklistId(CHECKLIST_ID);
        checklistDto.setTaskId(TASK_ID);
        return checklistDto;
    }
}

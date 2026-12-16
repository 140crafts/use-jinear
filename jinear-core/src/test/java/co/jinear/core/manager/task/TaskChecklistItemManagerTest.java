package co.jinear.core.manager.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.task.ChecklistDto;
import co.jinear.core.model.dto.task.ChecklistItemDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.entity.task.ChecklistItem;
import co.jinear.core.model.request.task.ChecklistItemLabelRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.task.ChecklistItemResponse;
import co.jinear.core.model.vo.task.InitializeChecklistItemVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.passive.PassiveService;
import co.jinear.core.service.task.TaskActivityService;
import co.jinear.core.service.task.TaskRetrieveService;
import co.jinear.core.service.task.checklist.ChecklistItemService;
import co.jinear.core.service.task.checklist.ChecklistRetrieveService;
import co.jinear.core.validator.task.ChecklistAccessValidator;
import co.jinear.core.validator.task.TaskAccessValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TaskChecklistItemManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String SESSION_ID = "session-1";
    private static final String TASK_ID = "task-1";
    private static final String CHECKLIST_ID = "checklist-1";
    private static final String ITEM_ID = "item-1";

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private ChecklistItemService checklistItemService;
    @Mock
    private ChecklistRetrieveService checklistRetrieveService;
    @Mock
    private PassiveService passiveService;
    @Mock
    private ChecklistAccessValidator checklistAccessValidator;
    @Mock
    private TaskActivityService taskActivityService;
    @Mock
    private TaskRetrieveService taskRetrieveService;
    @Mock
    private TaskAccessValidator taskAccessValidator;

    private TaskChecklistItemManager taskChecklistItemManager;

    @BeforeEach
    void setUp() {
        taskChecklistItemManager = new TaskChecklistItemManager(
                sessionInfoService,
                checklistItemService,
                checklistRetrieveService,
                passiveService,
                checklistAccessValidator,
                taskActivityService,
                taskRetrieveService,
                taskAccessValidator
        );
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
    }

    @Test
    void should_initialize_item_in_checklist_of_task_and_write_activity() {
        ChecklistItemLabelRequest request = labelRequest("Write notes");
        TaskDto taskDto = new TaskDto();
        ChecklistItemDto checklistItemDto = new ChecklistItemDto();
        checklistItemDto.setChecklistItemId(ITEM_ID);
        when(checklistRetrieveService.retrieve(CHECKLIST_ID)).thenReturn(checklistOfTask());
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(taskDto);
        when(checklistItemService.initialize(Mockito.any(InitializeChecklistItemVo.class))).thenReturn(checklistItemDto);

        ChecklistItemResponse response = taskChecklistItemManager.initializeChecklistItem(request);

        assertThat(response.getChecklistItemDto()).isSameAs(checklistItemDto);
        ArgumentCaptor<InitializeChecklistItemVo> captor = ArgumentCaptor.forClass(InitializeChecklistItemVo.class);
        InOrder inOrder = Mockito.inOrder(taskAccessValidator, checklistItemService, taskActivityService);
        inOrder.verify(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, taskDto);
        inOrder.verify(checklistItemService).initialize(captor.capture());
        inOrder.verify(taskActivityService).initializeChecklistItemInitializedActivity(ACCOUNT_ID, SESSION_ID, taskDto, ITEM_ID);
        assertThat(captor.getValue().getChecklistId()).isEqualTo(CHECKLIST_ID);
        assertThat(captor.getValue().getLabel()).isEqualTo("Write notes");
    }

    @Test
    void should_throw_exception_when_initializing_item_without_task_access() {
        ChecklistItemLabelRequest request = labelRequest("Write notes");
        TaskDto taskDto = new TaskDto();
        when(checklistRetrieveService.retrieve(CHECKLIST_ID)).thenReturn(checklistOfTask());
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(taskDto);
        doThrow(new NoAccessException()).when(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, taskDto);

        assertThatThrownBy(() -> taskChecklistItemManager.initializeChecklistItem(request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(checklistItemService, taskActivityService);
    }

    @Test
    void should_update_checked_status_and_write_activity_with_old_and_new_status() {
        TaskDto taskDto = new TaskDto();
        ChecklistItem checklistItem = itemEntity(false, "Label");
        stubItemChain(checklistItem, taskDto);

        BaseResponse response = taskChecklistItemManager.updateCheckedStatus(ITEM_ID, true);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(taskAccessValidator, checklistItemService, taskActivityService);
        inOrder.verify(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, taskDto);
        inOrder.verify(checklistItemService).updateCheckState(ITEM_ID, true);
        inOrder.verify(taskActivityService).initializeChecklistItemCheckedStatusChangedActivity(ACCOUNT_ID, SESSION_ID, taskDto, ITEM_ID, false, true);
    }

    @Test
    void should_throw_exception_when_updating_checked_status_without_task_access() {
        TaskDto taskDto = new TaskDto();
        stubItemChain(itemEntity(false, "Label"), taskDto);
        doThrow(new NoAccessException()).when(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, taskDto);

        assertThatThrownBy(() -> taskChecklistItemManager.updateCheckedStatus(ITEM_ID, true))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskActivityService);
        Mockito.verify(checklistItemService, Mockito.never()).updateCheckState(Mockito.any(), Mockito.anyBoolean());
    }

    @Test
    void should_update_label_and_write_activity_with_old_and_new_label() {
        TaskDto taskDto = new TaskDto();
        stubItemChain(itemEntity(false, "Old label"), taskDto);

        BaseResponse response = taskChecklistItemManager.updateLabel(ITEM_ID, labelRequest("New label"));

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(taskAccessValidator, checklistItemService, taskActivityService);
        inOrder.verify(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, taskDto);
        inOrder.verify(checklistItemService).updateLabel(ITEM_ID, "New label");
        inOrder.verify(taskActivityService).initializeChecklistItemLabelChangedActivity(ACCOUNT_ID, SESSION_ID, taskDto, ITEM_ID, "Old label", "New label");
    }

    @Test
    void should_throw_exception_when_updating_label_without_task_access() {
        TaskDto taskDto = new TaskDto();
        stubItemChain(itemEntity(false, "Old label"), taskDto);
        doThrow(new NoAccessException()).when(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, taskDto);

        assertThatThrownBy(() -> taskChecklistItemManager.updateLabel(ITEM_ID, labelRequest("New label")))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskActivityService);
        Mockito.verify(checklistItemService, Mockito.never()).updateLabel(Mockito.any(), Mockito.any());
    }

    @Test
    void should_passivize_item_assign_ownership_and_write_activity() {
        TaskDto taskDto = new TaskDto();
        stubItemChain(itemEntity(false, "Label"), taskDto);
        when(checklistItemService.passivizeChecklistItem(ITEM_ID)).thenReturn("passive-1");

        BaseResponse response = taskChecklistItemManager.passivizeChecklistItem(ITEM_ID);

        assertThat(response).isNotNull();
        InOrder inOrder = Mockito.inOrder(taskAccessValidator, checklistItemService, passiveService, taskActivityService);
        inOrder.verify(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, taskDto);
        inOrder.verify(checklistItemService).passivizeChecklistItem(ITEM_ID);
        inOrder.verify(passiveService).assignOwnership("passive-1", ACCOUNT_ID);
        inOrder.verify(taskActivityService).initializeChecklistItemRemovedActivity(ACCOUNT_ID, SESSION_ID, taskDto, ITEM_ID);
    }

    @Test
    void should_throw_exception_when_passivizing_item_without_task_access() {
        TaskDto taskDto = new TaskDto();
        stubItemChain(itemEntity(false, "Label"), taskDto);
        doThrow(new NoAccessException()).when(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, taskDto);

        assertThatThrownBy(() -> taskChecklistItemManager.passivizeChecklistItem(ITEM_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(passiveService, taskActivityService);
    }

    private void stubItemChain(ChecklistItem checklistItem, TaskDto taskDto) {
        when(checklistItemService.retrieveEntity(ITEM_ID)).thenReturn(checklistItem);
        when(checklistRetrieveService.retrieve(CHECKLIST_ID)).thenReturn(checklistOfTask());
        when(taskRetrieveService.retrievePlain(TASK_ID)).thenReturn(taskDto);
    }

    private ChecklistItem itemEntity(boolean checked, String label) {
        ChecklistItem checklistItem = new ChecklistItem();
        checklistItem.setChecklistItemId(ITEM_ID);
        checklistItem.setChecklistId(CHECKLIST_ID);
        checklistItem.setIsChecked(checked);
        checklistItem.setLabel(label);
        return checklistItem;
    }

    private ChecklistDto checklistOfTask() {
        ChecklistDto checklistDto = new ChecklistDto();
        checklistDto.setChecklistId(CHECKLIST_ID);
        checklistDto.setTaskId(TASK_ID);
        return checklistDto;
    }

    private ChecklistItemLabelRequest labelRequest(String label) {
        ChecklistItemLabelRequest request = new ChecklistItemLabelRequest();
        request.setChecklistId(CHECKLIST_ID);
        request.setLabel(label);
        return request;
    }
}

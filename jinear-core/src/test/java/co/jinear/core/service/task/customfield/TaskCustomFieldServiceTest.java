package co.jinear.core.service.task.customfield;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldDto;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldInitializeVo;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldUpdateVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

class TaskCustomFieldServiceTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";
    private static final String FIELD_ID = "field-1";
    private static final String ACCOUNT_ID = "account-1";

    @Mock
    private TaskCustomFieldOperationService taskCustomFieldOperationService;
    @Mock
    private TaskCustomFieldRetrieveService taskCustomFieldRetrieveService;
    @Mock
    private TaskCustomFieldLockService taskCustomFieldLockService;

    private TaskCustomFieldService taskCustomFieldService;

    @BeforeEach
    void setUp() {
        taskCustomFieldService = new TaskCustomFieldService(
                taskCustomFieldOperationService,
                taskCustomFieldRetrieveService,
                taskCustomFieldLockService
        );
    }

    @Test
    void should_initialize_field_inside_workspace_lock() {
        TaskCustomFieldInitializeVo vo = new TaskCustomFieldInitializeVo();
        vo.setWorkspaceId(WORKSPACE_ID);
        TaskCustomFieldDto created = new TaskCustomFieldDto();
        when(taskCustomFieldOperationService.initializeFieldWithOptions(vo)).thenReturn(created);

        TaskCustomFieldDto result = taskCustomFieldService.initializeFieldWithOptions(vo);

        assertThat(result).isSameAs(created);
        InOrder inOrder = Mockito.inOrder(taskCustomFieldLockService, taskCustomFieldOperationService);
        inOrder.verify(taskCustomFieldLockService).lockFieldDefinitionsOfWorkspace(WORKSPACE_ID);
        inOrder.verify(taskCustomFieldOperationService).initializeFieldWithOptions(vo);
        inOrder.verify(taskCustomFieldLockService).unlockFieldDefinitionsOfWorkspace(WORKSPACE_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_unlock_workspace_when_initializing_field_fails() {
        TaskCustomFieldInitializeVo vo = new TaskCustomFieldInitializeVo();
        vo.setWorkspaceId(WORKSPACE_ID);
        when(taskCustomFieldOperationService.initializeFieldWithOptions(vo)).thenThrow(new BusinessException("task.custom-field.name-taken"));

        assertThatThrownBy(() -> taskCustomFieldService.initializeFieldWithOptions(vo)).isInstanceOf(BusinessException.class);

        Mockito.verify(taskCustomFieldLockService).unlockFieldDefinitionsOfWorkspace(WORKSPACE_ID);
    }

    @Test
    void should_not_call_operation_or_unlock_when_workspace_lock_is_not_taken() {
        TaskCustomFieldInitializeVo vo = new TaskCustomFieldInitializeVo();
        vo.setWorkspaceId(WORKSPACE_ID);
        doThrow(new RuntimeException("locked")).when(taskCustomFieldLockService).lockFieldDefinitionsOfWorkspace(WORKSPACE_ID);

        assertThatThrownBy(() -> taskCustomFieldService.initializeFieldWithOptions(vo)).isInstanceOf(RuntimeException.class);

        Mockito.verifyNoInteractions(taskCustomFieldOperationService);
        Mockito.verify(taskCustomFieldLockService, Mockito.never()).unlockFieldDefinitionsOfWorkspace(WORKSPACE_ID);
    }

    @Test
    void should_update_field_inside_lock_of_the_workspace_of_the_field() {
        TaskCustomFieldUpdateVo vo = new TaskCustomFieldUpdateVo();
        vo.setTaskCustomFieldId(FIELD_ID);
        TaskCustomFieldDto existing = fieldOfWorkspace();
        TaskCustomFieldDto updated = fieldOfWorkspace();
        when(taskCustomFieldRetrieveService.retrieveActiveKnownTypeFieldWithActiveOptions(FIELD_ID)).thenReturn(existing);
        when(taskCustomFieldOperationService.updateNameAndSettings(vo)).thenReturn(updated);

        TaskCustomFieldDto result = taskCustomFieldService.updateNameAndSettings(vo);

        assertThat(result).isSameAs(updated);
        InOrder inOrder = Mockito.inOrder(taskCustomFieldRetrieveService, taskCustomFieldLockService, taskCustomFieldOperationService);
        inOrder.verify(taskCustomFieldRetrieveService).retrieveActiveKnownTypeFieldWithActiveOptions(FIELD_ID);
        inOrder.verify(taskCustomFieldLockService).lockFieldDefinitionsOfWorkspace(WORKSPACE_ID);
        inOrder.verify(taskCustomFieldOperationService).updateNameAndSettings(vo);
        inOrder.verify(taskCustomFieldLockService).unlockFieldDefinitionsOfWorkspace(WORKSPACE_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_unlock_workspace_when_updating_field_fails() {
        TaskCustomFieldUpdateVo vo = new TaskCustomFieldUpdateVo();
        vo.setTaskCustomFieldId(FIELD_ID);
        when(taskCustomFieldRetrieveService.retrieveActiveKnownTypeFieldWithActiveOptions(FIELD_ID)).thenReturn(fieldOfWorkspace());
        when(taskCustomFieldOperationService.updateNameAndSettings(vo)).thenThrow(new BusinessException("task.custom-field.name-taken"));

        assertThatThrownBy(() -> taskCustomFieldService.updateNameAndSettings(vo)).isInstanceOf(BusinessException.class);

        Mockito.verify(taskCustomFieldLockService).unlockFieldDefinitionsOfWorkspace(WORKSPACE_ID);
    }

    @Test
    void should_not_lock_when_updating_unknown_field() {
        TaskCustomFieldUpdateVo vo = new TaskCustomFieldUpdateVo();
        vo.setTaskCustomFieldId(FIELD_ID);
        when(taskCustomFieldRetrieveService.retrieveActiveKnownTypeFieldWithActiveOptions(FIELD_ID)).thenThrow(new co.jinear.core.exception.NotFoundException());

        assertThatThrownBy(() -> taskCustomFieldService.updateNameAndSettings(vo)).isInstanceOf(co.jinear.core.exception.NotFoundException.class);

        Mockito.verifyNoInteractions(taskCustomFieldLockService, taskCustomFieldOperationService);
    }

    @Test
    void should_remove_field_inside_lock_of_the_workspace_of_the_field() {
        when(taskCustomFieldRetrieveService.retrieveActiveKnownTypeFieldWithActiveOptions(FIELD_ID)).thenReturn(fieldOfWorkspace());

        taskCustomFieldService.removeFieldAndItsValues(FIELD_ID, ACCOUNT_ID);

        InOrder inOrder = Mockito.inOrder(taskCustomFieldRetrieveService, taskCustomFieldLockService, taskCustomFieldOperationService);
        inOrder.verify(taskCustomFieldRetrieveService).retrieveActiveKnownTypeFieldWithActiveOptions(FIELD_ID);
        inOrder.verify(taskCustomFieldLockService).lockFieldDefinitionsOfWorkspace(WORKSPACE_ID);
        inOrder.verify(taskCustomFieldOperationService).removeFieldAndItsValues(FIELD_ID, ACCOUNT_ID);
        inOrder.verify(taskCustomFieldLockService).unlockFieldDefinitionsOfWorkspace(WORKSPACE_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_unlock_workspace_when_removing_field_fails() {
        when(taskCustomFieldRetrieveService.retrieveActiveKnownTypeFieldWithActiveOptions(FIELD_ID)).thenReturn(fieldOfWorkspace());
        doThrow(new RuntimeException("failed")).when(taskCustomFieldOperationService).removeFieldAndItsValues(FIELD_ID, ACCOUNT_ID);

        assertThatThrownBy(() -> taskCustomFieldService.removeFieldAndItsValues(FIELD_ID, ACCOUNT_ID)).isInstanceOf(RuntimeException.class);

        Mockito.verify(taskCustomFieldLockService).unlockFieldDefinitionsOfWorkspace(WORKSPACE_ID);
    }

    @Test
    void should_reorder_fields_inside_workspace_lock() {
        List<String> orderedIds = List.of("b", "a");

        taskCustomFieldService.reorderFieldsOfWorkspaceOrProjectScope(WORKSPACE_ID, "project-1", orderedIds);

        InOrder inOrder = Mockito.inOrder(taskCustomFieldLockService, taskCustomFieldOperationService);
        inOrder.verify(taskCustomFieldLockService).lockFieldDefinitionsOfWorkspace(WORKSPACE_ID);
        inOrder.verify(taskCustomFieldOperationService).reorderFieldsOfWorkspaceOrProjectScope(WORKSPACE_ID, "project-1", orderedIds);
        inOrder.verify(taskCustomFieldLockService).unlockFieldDefinitionsOfWorkspace(WORKSPACE_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_unlock_workspace_when_reordering_fields_fails() {
        List<String> orderedIds = List.of("a");
        doThrow(new BusinessException("task.custom-field.reorder-list-mismatch")).when(taskCustomFieldOperationService).reorderFieldsOfWorkspaceOrProjectScope(WORKSPACE_ID, null, orderedIds);

        assertThatThrownBy(() -> taskCustomFieldService.reorderFieldsOfWorkspaceOrProjectScope(WORKSPACE_ID, null, orderedIds)).isInstanceOf(BusinessException.class);

        Mockito.verify(taskCustomFieldLockService).unlockFieldDefinitionsOfWorkspace(WORKSPACE_ID);
    }

    private TaskCustomFieldDto fieldOfWorkspace() {
        TaskCustomFieldDto dto = new TaskCustomFieldDto();
        dto.setTaskCustomFieldId(FIELD_ID);
        dto.setWorkspaceId(WORKSPACE_ID);
        return dto;
    }
}

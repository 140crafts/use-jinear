package co.jinear.core.service.task.customfield;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldOptionDto;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldOptionVo;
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

class TaskCustomFieldOptionServiceTest extends BaseTest {

    private static final String FIELD_ID = "field-1";
    private static final String OPTION_ID = "option-1";
    private static final String ACCOUNT_ID = "account-1";

    @Mock
    private TaskCustomFieldOptionOperationService taskCustomFieldOptionOperationService;
    @Mock
    private TaskCustomFieldOptionRetrieveService taskCustomFieldOptionRetrieveService;
    @Mock
    private TaskCustomFieldLockService taskCustomFieldLockService;

    private TaskCustomFieldOptionService taskCustomFieldOptionService;

    @BeforeEach
    void setUp() {
        taskCustomFieldOptionService = new TaskCustomFieldOptionService(
                taskCustomFieldOptionOperationService,
                taskCustomFieldOptionRetrieveService,
                taskCustomFieldLockService
        );
    }

    @Test
    void should_initialize_option_inside_lock_of_field_options() {
        TaskCustomFieldOptionVo vo = new TaskCustomFieldOptionVo();
        TaskCustomFieldOptionDto created = new TaskCustomFieldOptionDto();
        when(taskCustomFieldOptionOperationService.initializeOption(FIELD_ID, vo)).thenReturn(created);

        TaskCustomFieldOptionDto result = taskCustomFieldOptionService.initializeOption(FIELD_ID, vo);

        assertThat(result).isSameAs(created);
        InOrder inOrder = Mockito.inOrder(taskCustomFieldLockService, taskCustomFieldOptionOperationService);
        inOrder.verify(taskCustomFieldLockService).lockOptionsOfField(FIELD_ID);
        inOrder.verify(taskCustomFieldOptionOperationService).initializeOption(FIELD_ID, vo);
        inOrder.verify(taskCustomFieldLockService).unlockOptionsOfField(FIELD_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_unlock_field_options_when_initializing_option_fails() {
        TaskCustomFieldOptionVo vo = new TaskCustomFieldOptionVo();
        when(taskCustomFieldOptionOperationService.initializeOption(FIELD_ID, vo)).thenThrow(new BusinessException("task.custom-field.option.label-taken"));

        assertThatThrownBy(() -> taskCustomFieldOptionService.initializeOption(FIELD_ID, vo)).isInstanceOf(BusinessException.class);

        Mockito.verify(taskCustomFieldLockService).unlockOptionsOfField(FIELD_ID);
    }

    @Test
    void should_update_option_inside_lock_of_the_field_of_the_option() {
        TaskCustomFieldOptionVo vo = new TaskCustomFieldOptionVo();
        TaskCustomFieldOptionDto existing = optionOfField();
        TaskCustomFieldOptionDto updated = optionOfField();
        when(taskCustomFieldOptionRetrieveService.retrieveActiveOption(OPTION_ID)).thenReturn(existing);
        when(taskCustomFieldOptionOperationService.updateLabelAndColor(OPTION_ID, vo)).thenReturn(updated);

        TaskCustomFieldOptionDto result = taskCustomFieldOptionService.updateLabelAndColor(OPTION_ID, vo);

        assertThat(result).isSameAs(updated);
        InOrder inOrder = Mockito.inOrder(taskCustomFieldOptionRetrieveService, taskCustomFieldLockService, taskCustomFieldOptionOperationService);
        inOrder.verify(taskCustomFieldOptionRetrieveService).retrieveActiveOption(OPTION_ID);
        inOrder.verify(taskCustomFieldLockService).lockOptionsOfField(FIELD_ID);
        inOrder.verify(taskCustomFieldOptionOperationService).updateLabelAndColor(OPTION_ID, vo);
        inOrder.verify(taskCustomFieldLockService).unlockOptionsOfField(FIELD_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_unlock_field_options_when_updating_option_fails() {
        TaskCustomFieldOptionVo vo = new TaskCustomFieldOptionVo();
        when(taskCustomFieldOptionRetrieveService.retrieveActiveOption(OPTION_ID)).thenReturn(optionOfField());
        when(taskCustomFieldOptionOperationService.updateLabelAndColor(OPTION_ID, vo)).thenThrow(new BusinessException("task.custom-field.option.label-taken"));

        assertThatThrownBy(() -> taskCustomFieldOptionService.updateLabelAndColor(OPTION_ID, vo)).isInstanceOf(BusinessException.class);

        Mockito.verify(taskCustomFieldLockService).unlockOptionsOfField(FIELD_ID);
    }

    @Test
    void should_not_lock_when_updating_unknown_option() {
        when(taskCustomFieldOptionRetrieveService.retrieveActiveOption(OPTION_ID)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> taskCustomFieldOptionService.updateLabelAndColor(OPTION_ID, new TaskCustomFieldOptionVo())).isInstanceOf(NotFoundException.class);

        Mockito.verifyNoInteractions(taskCustomFieldLockService, taskCustomFieldOptionOperationService);
    }

    @Test
    void should_remove_option_inside_lock_of_the_field_of_the_option() {
        when(taskCustomFieldOptionRetrieveService.retrieveActiveOption(OPTION_ID)).thenReturn(optionOfField());

        taskCustomFieldOptionService.removeOptionKeepingTaskValues(OPTION_ID, ACCOUNT_ID);

        InOrder inOrder = Mockito.inOrder(taskCustomFieldOptionRetrieveService, taskCustomFieldLockService, taskCustomFieldOptionOperationService);
        inOrder.verify(taskCustomFieldOptionRetrieveService).retrieveActiveOption(OPTION_ID);
        inOrder.verify(taskCustomFieldLockService).lockOptionsOfField(FIELD_ID);
        inOrder.verify(taskCustomFieldOptionOperationService).removeOptionKeepingTaskValues(OPTION_ID, ACCOUNT_ID);
        inOrder.verify(taskCustomFieldLockService).unlockOptionsOfField(FIELD_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_unlock_field_options_when_removing_option_fails() {
        when(taskCustomFieldOptionRetrieveService.retrieveActiveOption(OPTION_ID)).thenReturn(optionOfField());
        doThrow(new RuntimeException("failed")).when(taskCustomFieldOptionOperationService).removeOptionKeepingTaskValues(OPTION_ID, ACCOUNT_ID);

        assertThatThrownBy(() -> taskCustomFieldOptionService.removeOptionKeepingTaskValues(OPTION_ID, ACCOUNT_ID)).isInstanceOf(RuntimeException.class);

        Mockito.verify(taskCustomFieldLockService).unlockOptionsOfField(FIELD_ID);
    }

    @Test
    void should_reorder_options_inside_lock_of_field_options() {
        List<String> orderedIds = List.of("b", "a");

        taskCustomFieldOptionService.reorderOptionsOfField(FIELD_ID, orderedIds);

        InOrder inOrder = Mockito.inOrder(taskCustomFieldLockService, taskCustomFieldOptionOperationService);
        inOrder.verify(taskCustomFieldLockService).lockOptionsOfField(FIELD_ID);
        inOrder.verify(taskCustomFieldOptionOperationService).reorderOptionsOfField(FIELD_ID, orderedIds);
        inOrder.verify(taskCustomFieldLockService).unlockOptionsOfField(FIELD_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_unlock_field_options_when_reordering_options_fails() {
        List<String> orderedIds = List.of("a");
        doThrow(new BusinessException("task.custom-field.option.reorder-list-mismatch")).when(taskCustomFieldOptionOperationService).reorderOptionsOfField(FIELD_ID, orderedIds);

        assertThatThrownBy(() -> taskCustomFieldOptionService.reorderOptionsOfField(FIELD_ID, orderedIds)).isInstanceOf(BusinessException.class);

        Mockito.verify(taskCustomFieldLockService).unlockOptionsOfField(FIELD_ID);
    }

    private TaskCustomFieldOptionDto optionOfField() {
        TaskCustomFieldOptionDto dto = new TaskCustomFieldOptionDto();
        dto.setTaskCustomFieldOptionId(OPTION_ID);
        dto.setTaskCustomFieldId(FIELD_ID);
        return dto;
    }
}

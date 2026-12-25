package co.jinear.core.manager.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.customfield.TaskCustomFieldActivityStateConverter;
import co.jinear.core.converter.task.customfield.TaskCustomFieldVoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldOptionDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldValueDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldWithValuesDto;
import co.jinear.core.model.enumtype.task.TaskCustomFieldType;
import co.jinear.core.model.request.task.customfield.TaskCustomFieldValueRequest;
import co.jinear.core.model.response.task.TaskResponse;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldValueVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.project.member.ProjectMemberRetrieveService;
import co.jinear.core.service.task.TaskActivityService;
import co.jinear.core.service.task.TaskProjectVisibilityMaskService;
import co.jinear.core.service.task.TaskRetrieveService;
import co.jinear.core.service.task.customfield.TaskCustomFieldRetrieveService;
import co.jinear.core.service.task.customfield.TaskCustomFieldValueService;
import co.jinear.core.validator.task.TaskAccessValidator;
import co.jinear.core.validator.task.TaskCustomFieldValueValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.Mockito;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

class TaskCustomFieldValueManagerTest extends BaseTest {

    private static final String CALLER = "caller";
    private static final String SESSION = "session-1";
    private static final String TASK_ID = "task-1";
    private static final String FIELD_ID = "size";

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private TaskRetrieveService taskRetrieveService;
    @Mock
    private TaskAccessValidator taskAccessValidator;
    @Mock
    private TaskCustomFieldRetrieveService taskCustomFieldRetrieveService;
    @Mock
    private TaskCustomFieldValueService taskCustomFieldValueService;
    @Mock
    private TaskActivityService taskActivityService;
    @Mock
    private TaskProjectVisibilityMaskService taskProjectVisibilityMaskService;
    @Mock
    private ProjectMemberRetrieveService projectMemberRetrieveService;

    private TaskCustomFieldValueManager manager;

    private TaskCustomFieldDto size;

    @BeforeEach
    void setUp() {
        manager = new TaskCustomFieldValueManager(
                sessionInfoService,
                taskRetrieveService,
                taskAccessValidator,
                taskCustomFieldRetrieveService,
                new TaskCustomFieldValueValidator(projectMemberRetrieveService),
                taskCustomFieldValueService,
                Mappers.getMapper(TaskCustomFieldVoConverter.class),
                new TaskCustomFieldActivityStateConverter(JsonMapper.builder().build()),
                taskActivityService,
                taskProjectVisibilityMaskService
        );
        size = size();
    }

    @Test
    void should_write_one_activity_with_labels_of_both_states_when_value_changes() {
        stubSession();
        stubField();
        when(taskRetrieveService.retrieve(TASK_ID)).thenReturn(task(), task(selected("size-m", "M")));

        manager.replaceFieldValuesOfTask(TASK_ID, FIELD_ID, pick("size-m"));

        ArgumentCaptor<TaskCustomFieldValueVo> written = ArgumentCaptor.forClass(TaskCustomFieldValueVo.class);
        Mockito.verify(taskCustomFieldValueService).replaceValuesOfTaskField(Mockito.eq(TASK_ID), written.capture(), Mockito.eq(CALLER));
        assertThat(written.getValue().getTaskCustomFieldId()).isEqualTo(FIELD_ID);
        assertThat(written.getValue().getOptionIds()).containsExactly("size-m");
        Mockito.verify(taskActivityService).initializeCustomFieldUpdateActivity(
                Mockito.eq(CALLER),
                Mockito.eq(SESSION),
                any(TaskDto.class),
                Mockito.eq(FIELD_ID),
                Mockito.eq("Size"),
                Mockito.eq("{\"fieldName\":\"Size\",\"fieldType\":\"SELECT\",\"values\":[]}"),
                Mockito.eq("{\"fieldName\":\"Size\",\"fieldType\":\"SELECT\",\"values\":[{\"optionIdOrAccountId\":\"size-m\",\"label\":\"M\"}]}"));
    }

    @Test
    void should_write_no_activity_when_same_value_is_replaced_again() {
        stubSession();
        stubField();
        when(taskRetrieveService.retrieve(TASK_ID)).thenReturn(task(selected("size-m", "M")), task(selected("size-m", "M")));

        manager.replaceFieldValuesOfTask(TASK_ID, FIELD_ID, pick("size-m"));

        Mockito.verifyNoInteractions(taskActivityService);
    }

    @Test
    void should_refuse_option_of_another_field_before_any_write() {
        stubSession();
        stubField();
        when(taskRetrieveService.retrieve(TASK_ID)).thenReturn(task());

        assertThatThrownBy(() -> manager.replaceFieldValuesOfTask(TASK_ID, FIELD_ID, pick("other-field-option")))
                .isInstanceOf(BusinessException.class)
                .hasMessage("task.custom-field.value.option-not-active-in-field");
        Mockito.verifyNoInteractions(taskCustomFieldValueService, taskActivityService);
    }

    @Test
    void should_refuse_clearing_required_field() {
        stubSession();
        stubField();
        size.setRequired(true);
        when(taskRetrieveService.retrieve(TASK_ID)).thenReturn(task(selected("size-m", "M")));

        assertThatThrownBy(() -> manager.clearFieldValuesOfTask(TASK_ID, FIELD_ID))
                .isInstanceOf(BusinessException.class)
                .hasMessage("task.custom-field.value.required-cannot-clear");
        Mockito.verifyNoInteractions(taskCustomFieldValueService);
    }

    @Test
    void should_refuse_account_without_task_access_changing_a_value() {
        stubSession();
        TaskDto task = task();
        when(taskRetrieveService.retrieve(TASK_ID)).thenReturn(task);
        Mockito.doThrow(new NoAccessException()).when(taskAccessValidator).validateTaskAccess(CALLER, task);

        assertThatThrownBy(() -> manager.replaceFieldValuesOfTask(TASK_ID, FIELD_ID, pick("size-m"))).isInstanceOf(NoAccessException.class);
        Mockito.verify(taskCustomFieldValueService, Mockito.never()).replaceValuesOfTaskField(anyString(), any(), anyString());
    }

    @Test
    void should_refuse_field_of_another_project_on_the_task() {
        stubSession();
        stubField();
        size.setProjectId("project-2");
        when(taskRetrieveService.retrieve(TASK_ID)).thenReturn(task());

        assertThatThrownBy(() -> manager.replaceFieldValuesOfTask(TASK_ID, FIELD_ID, pick("size-m")))
                .isInstanceOf(BusinessException.class)
                .hasMessage("task.custom-field.not-available-in-task-project");
        Mockito.verifyNoInteractions(taskCustomFieldValueService);
    }

    @Test
    void should_return_task_with_relations_hidden_from_caller_masked_after_replace() {
        stubSession();
        stubField();
        TaskDto taskAfterUpdate = task(selected("size-m", "M"));
        when(taskRetrieveService.retrieve(TASK_ID)).thenReturn(task(), taskAfterUpdate);
        TaskDto taskWithHiddenRelationsMasked = task(selected("size-m", "M"));
        when(taskProjectVisibilityMaskService.maskRelationsHiddenFromAccount(CALLER, taskAfterUpdate)).thenReturn(taskWithHiddenRelationsMasked);

        TaskResponse response = manager.replaceFieldValuesOfTask(TASK_ID, FIELD_ID, pick("size-m"));

        assertThat(response.getTaskDto()).isSameAs(taskWithHiddenRelationsMasked);
    }

    @Test
    void should_clear_values_write_activity_and_mask_response_when_value_was_set() {
        stubSession();
        stubField();
        TaskDto taskAfterUpdate = task();
        when(taskRetrieveService.retrieve(TASK_ID)).thenReturn(task(selected("size-m", "M")), taskAfterUpdate);
        TaskDto masked = task();
        when(taskProjectVisibilityMaskService.maskRelationsHiddenFromAccount(CALLER, taskAfterUpdate)).thenReturn(masked);

        TaskResponse response = manager.clearFieldValuesOfTask(TASK_ID, FIELD_ID);

        assertThat(response.getTaskDto()).isSameAs(masked);
        Mockito.verify(taskCustomFieldValueService).clearValuesOfTaskField(TASK_ID, FIELD_ID, CALLER);
        Mockito.verify(taskActivityService).initializeCustomFieldUpdateActivity(
                Mockito.eq(CALLER),
                Mockito.eq(SESSION),
                any(TaskDto.class),
                Mockito.eq(FIELD_ID),
                Mockito.eq("Size"),
                Mockito.eq("{\"fieldName\":\"Size\",\"fieldType\":\"SELECT\",\"values\":[{\"optionIdOrAccountId\":\"size-m\",\"label\":\"M\"}]}"),
                Mockito.eq("{\"fieldName\":\"Size\",\"fieldType\":\"SELECT\",\"values\":[]}"));
    }

    @Test
    void should_write_no_activity_when_clearing_field_without_value() {
        stubSession();
        stubField();
        TaskDto taskAfterUpdate = task();
        when(taskRetrieveService.retrieve(TASK_ID)).thenReturn(task(), taskAfterUpdate);
        when(taskProjectVisibilityMaskService.maskRelationsHiddenFromAccount(CALLER, taskAfterUpdate)).thenReturn(taskAfterUpdate);

        manager.clearFieldValuesOfTask(TASK_ID, FIELD_ID);

        Mockito.verifyNoInteractions(taskActivityService);
    }

    @Test
    void should_refuse_clearing_value_without_task_access() {
        stubSession();
        TaskDto task = task();
        when(taskRetrieveService.retrieve(TASK_ID)).thenReturn(task);
        Mockito.doThrow(new NoAccessException()).when(taskAccessValidator).validateTaskAccess(CALLER, task);

        assertThatThrownBy(() -> manager.clearFieldValuesOfTask(TASK_ID, FIELD_ID)).isInstanceOf(NoAccessException.class);
        Mockito.verifyNoInteractions(taskCustomFieldValueService);
    }

    private void stubSession() {
        when(sessionInfoService.currentAccountId()).thenReturn(CALLER);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION);
    }

    private void stubField() {
        when(taskCustomFieldRetrieveService.retrieveActiveKnownTypeFieldWithActiveOptions(FIELD_ID)).thenReturn(size);
    }

    private TaskCustomFieldDto size() {
        TaskCustomFieldDto field = new TaskCustomFieldDto();
        field.setTaskCustomFieldId(FIELD_ID);
        field.setWorkspaceId("workspace-1");
        field.setName("Size");
        field.setFieldType(TaskCustomFieldType.SELECT);
        field.setAllowMultipleValues(false);
        field.setRequired(false);
        field.setActiveOptions(List.of(option("size-s", "S"), option("size-m", "M")));
        return field;
    }

    private TaskCustomFieldOptionDto option(String optionId, String label) {
        TaskCustomFieldOptionDto option = new TaskCustomFieldOptionDto();
        option.setTaskCustomFieldOptionId(optionId);
        option.setTaskCustomFieldId(FIELD_ID);
        option.setLabel(label);
        return option;
    }

    private TaskDto task(TaskCustomFieldValueDto... valuesOfSize) {
        TaskCustomFieldWithValuesDto sizeWithValues = new TaskCustomFieldWithValuesDto();
        sizeWithValues.setTaskCustomField(size);
        sizeWithValues.setValues(List.of(valuesOfSize));
        TaskDto task = new TaskDto();
        task.setTaskId(TASK_ID);
        task.setWorkspaceId("workspace-1");
        task.setProjectId("project-1");
        task.setCustomFieldsWithValues(List.of(sizeWithValues));
        return task;
    }

    private TaskCustomFieldValueDto selected(String optionId, String label) {
        TaskCustomFieldValueDto value = new TaskCustomFieldValueDto();
        value.setOptionId(optionId);
        value.setOption(option(optionId, label));
        return value;
    }

    private TaskCustomFieldValueRequest pick(String optionId) {
        TaskCustomFieldValueRequest request = new TaskCustomFieldValueRequest();
        request.setOptionIds(List.of(optionId));
        return request;
    }
}

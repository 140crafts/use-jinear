package co.jinear.core.task.customfield;

import co.jinear.core.converter.task.customfield.TaskCustomFieldActivityStateConverter;
import co.jinear.core.converter.task.customfield.TaskCustomFieldVoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.manager.task.TaskCustomFieldValueManager;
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
import co.jinear.core.service.task.TaskActivityService;
import co.jinear.core.service.task.TaskRetrieveService;
import co.jinear.core.service.task.TaskTeamVisibilityMaskService;
import co.jinear.core.service.task.customfield.TaskCustomFieldRetrieveService;
import co.jinear.core.service.task.customfield.TaskCustomFieldValueService;
import co.jinear.core.service.team.member.TeamMemberRetrieveService;
import co.jinear.core.validator.task.TaskAccessValidator;
import co.jinear.core.validator.task.TaskCustomFieldValueValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;

class TaskCustomFieldValueManagerTest {

    private static final String CALLER = "caller";
    private static final String SESSION = "session-1";
    private static final String TASK_ID = "task-1";
    private static final String FIELD_ID = "size";

    private final SessionInfoService sessionInfoService = Mockito.mock(SessionInfoService.class);
    private final TaskRetrieveService taskRetrieveService = Mockito.mock(TaskRetrieveService.class);
    private final TaskAccessValidator taskAccessValidator = Mockito.mock(TaskAccessValidator.class);
    private final TaskCustomFieldRetrieveService taskCustomFieldRetrieveService = Mockito.mock(TaskCustomFieldRetrieveService.class);
    private final TaskCustomFieldValueService taskCustomFieldValueService = Mockito.mock(TaskCustomFieldValueService.class);
    private final TaskActivityService taskActivityService = Mockito.mock(TaskActivityService.class);
    private final TaskTeamVisibilityMaskService taskTeamVisibilityMaskService = Mockito.mock(TaskTeamVisibilityMaskService.class);
    private final TaskCustomFieldValueManager manager = new TaskCustomFieldValueManager(
            sessionInfoService,
            taskRetrieveService,
            taskAccessValidator,
            taskCustomFieldRetrieveService,
            new TaskCustomFieldValueValidator(Mockito.mock(TeamMemberRetrieveService.class)),
            taskCustomFieldValueService,
            Mappers.getMapper(TaskCustomFieldVoConverter.class),
            new TaskCustomFieldActivityStateConverter(JsonMapper.builder().build()),
            taskActivityService,
            taskTeamVisibilityMaskService);

    private final TaskCustomFieldDto size = size();

    @BeforeEach
    void setUp() {
        Mockito.when(sessionInfoService.currentAccountId()).thenReturn(CALLER);
        Mockito.when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION);
        Mockito.when(taskCustomFieldRetrieveService.retrieveActiveKnownTypeFieldWithActiveOptions(FIELD_ID)).thenReturn(size);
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
        task.setTeamId("team-1");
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

    @Test
    void aChangedValueWritesOneActivityWithTheLabelsOfBothStates() {
        Mockito.when(taskRetrieveService.retrieve(TASK_ID)).thenReturn(task(), task(selected("size-m", "M")));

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
    void theSameValueAgainWritesNoActivity() {
        Mockito.when(taskRetrieveService.retrieve(TASK_ID)).thenReturn(task(selected("size-m", "M")), task(selected("size-m", "M")));

        manager.replaceFieldValuesOfTask(TASK_ID, FIELD_ID, pick("size-m"));

        Mockito.verifyNoInteractions(taskActivityService);
    }

    @Test
    void anOptionOfAnotherFieldIsRefusedBeforeAnyWrite() {
        Mockito.when(taskRetrieveService.retrieve(TASK_ID)).thenReturn(task());

        assertThatThrownBy(() -> manager.replaceFieldValuesOfTask(TASK_ID, FIELD_ID, pick("other-field-option")))
                .isInstanceOf(BusinessException.class)
                .hasMessage("task.custom-field.value.option-not-active-in-field");
        Mockito.verifyNoInteractions(taskCustomFieldValueService, taskActivityService);
    }

    @Test
    void aRequiredFieldCannotBeCleared() {
        size.setRequired(true);
        Mockito.when(taskRetrieveService.retrieve(TASK_ID)).thenReturn(task(selected("size-m", "M")));

        assertThatThrownBy(() -> manager.clearFieldValuesOfTask(TASK_ID, FIELD_ID))
                .isInstanceOf(BusinessException.class)
                .hasMessage("task.custom-field.value.required-cannot-clear");
        Mockito.verifyNoInteractions(taskCustomFieldValueService);
    }

    @Test
    void anAccountWithoutTaskAccessCannotChangeAValue() {
        TaskDto task = task();
        Mockito.when(taskRetrieveService.retrieve(TASK_ID)).thenReturn(task);
        Mockito.doThrow(new NoAccessException()).when(taskAccessValidator).validateTaskAccess(CALLER, task);

        assertThatThrownBy(() -> manager.replaceFieldValuesOfTask(TASK_ID, FIELD_ID, pick("size-m"))).isInstanceOf(NoAccessException.class);
        Mockito.verify(taskCustomFieldValueService, Mockito.never()).replaceValuesOfTaskField(anyString(), any(), anyString());
    }

    @Test
    void aFieldOfAnotherTeamCannotBeSetOnTheTask() {
        size.setTeamId("team-2");
        Mockito.when(taskRetrieveService.retrieve(TASK_ID)).thenReturn(task());

        assertThatThrownBy(() -> manager.replaceFieldValuesOfTask(TASK_ID, FIELD_ID, pick("size-m")))
                .isInstanceOf(BusinessException.class)
                .hasMessage("task.custom-field.not-available-in-task-team");
        Mockito.verifyNoInteractions(taskCustomFieldValueService);
    }

    @Test
    void theResponseHasTheRelationsHiddenFromTheCallerMasked() {
        TaskDto taskAfterUpdate = task(selected("size-m", "M"));
        Mockito.when(taskRetrieveService.retrieve(TASK_ID)).thenReturn(task(), taskAfterUpdate);
        TaskDto taskWithHiddenRelationsMasked = task(selected("size-m", "M"));
        Mockito.when(taskTeamVisibilityMaskService.maskRelationsHiddenFromAccount(CALLER, taskAfterUpdate)).thenReturn(taskWithHiddenRelationsMasked);

        TaskResponse response = manager.replaceFieldValuesOfTask(TASK_ID, FIELD_ID, pick("size-m"));

        assertThat(response.getTaskDto()).isSameAs(taskWithHiddenRelationsMasked);
    }
}

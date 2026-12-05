package co.jinear.core.mcp;

import co.jinear.core.converter.mcp.McpViewConverter;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.task.CreateTaskTool;
import co.jinear.core.manager.mcp.tool.task.UpdateTaskTool;
import co.jinear.core.manager.task.TaskCustomFieldValueManager;
import co.jinear.core.manager.task.TaskInitializeManager;
import co.jinear.core.manager.task.TaskUpdateManager;
import co.jinear.core.model.dto.account.PlainAccountProfileDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldOptionDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldValueDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldWithValuesDto;
import co.jinear.core.model.enumtype.task.TaskCustomFieldType;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.input.McpUpdateTaskInput;
import co.jinear.core.model.mcp.schema.McpSchemaGenerator;
import co.jinear.core.model.mcp.schema.McpSchemaNode;
import co.jinear.core.model.mcp.view.McpTaskCustomFieldView;
import co.jinear.core.model.mcp.view.McpTaskDetailView;
import co.jinear.core.model.request.task.TaskInitializeRequest;
import co.jinear.core.model.request.task.customfield.TaskCustomFieldValueRequest;
import co.jinear.core.model.request.task.customfield.TaskInitializeCustomFieldValueRequest;
import co.jinear.core.model.response.task.TaskResponse;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;

class McpCustomFieldToolsTest {

    private static final ObjectMapper OBJECT_MAPPER = JsonMapper.builderWithJackson2Defaults().build();
    private static final Validator VALIDATOR = Validation.buildDefaultValidatorFactory().getValidator();

    private final McpViewConverter viewConverter = new McpViewConverter();
    private final TaskUpdateManager taskUpdateManager = Mockito.mock(TaskUpdateManager.class);
    private final TaskCustomFieldValueManager taskCustomFieldValueManager = Mockito.mock(TaskCustomFieldValueManager.class);

    private McpToolArguments args(String json) throws Exception {
        return McpToolArguments.of(OBJECT_MAPPER.readTree(json), OBJECT_MAPPER, VALIDATOR);
    }

    private McpToolContext context() {
        return McpToolContext.builder().accountId("account-1").scopes(Set.of()).build();
    }

    @Test
    void updateTaskSetsEachCustomFieldAndClearsAnEntryWithoutAValue() throws Exception {
        UpdateTaskTool tool = new UpdateTaskTool(taskUpdateManager, taskCustomFieldValueManager);

        McpToolResult result = tool.call(context(), args("""
                {"taskId":"task-1","customFieldValues":[
                    {"fieldId":"points","number":5.5},
                    {"fieldId":"deadline","date":"2026-12-01"},
                    {"fieldId":"size"}
                ]}
                """));

        assertThat(result.isError()).isFalse();
        ArgumentCaptor<TaskCustomFieldValueRequest> points = ArgumentCaptor.forClass(TaskCustomFieldValueRequest.class);
        Mockito.verify(taskCustomFieldValueManager).replaceFieldValuesOfTask(Mockito.eq("task-1"), Mockito.eq("points"), points.capture());
        assertThat(points.getValue().getNumberValue()).isEqualByComparingTo("5.5");
        ArgumentCaptor<TaskCustomFieldValueRequest> deadline = ArgumentCaptor.forClass(TaskCustomFieldValueRequest.class);
        Mockito.verify(taskCustomFieldValueManager).replaceFieldValuesOfTask(Mockito.eq("task-1"), Mockito.eq("deadline"), deadline.capture());
        assertThat(deadline.getValue().getDateValue()).isEqualTo(LocalDate.of(2026, 12, 1));
        Mockito.verify(taskCustomFieldValueManager).clearFieldValuesOfTask("task-1", "size");
        Mockito.verifyNoInteractions(taskUpdateManager);
    }

    @Test
    void updateTaskClearsAFieldWithAnEmptyTextOrAnEmptyIdList() throws Exception {
        UpdateTaskTool tool = new UpdateTaskTool(taskUpdateManager, taskCustomFieldValueManager);

        McpToolResult result = tool.call(context(), args("""
                {"taskId":"task-1","customFieldValues":[
                    {"fieldId":"note","text":"  "},
                    {"fieldId":"size","optionIds":[]}
                ]}
                """));

        assertThat(result.isError()).isFalse();
        Mockito.verify(taskCustomFieldValueManager).clearFieldValuesOfTask("task-1", "note");
        Mockito.verify(taskCustomFieldValueManager).clearFieldValuesOfTask("task-1", "size");
        Mockito.verify(taskCustomFieldValueManager, Mockito.never()).replaceFieldValuesOfTask(any(), any(), any());
    }

    @Test
    void updateTaskWithAnEmptyCustomFieldListHasNothingToUpdate() throws Exception {
        UpdateTaskTool tool = new UpdateTaskTool(taskUpdateManager, taskCustomFieldValueManager);

        McpToolResult result = tool.call(context(), args("""
                {"taskId":"task-1","customFieldValues":[]}
                """));

        assertThat(result.isError()).isTrue();
        Mockito.verifyNoInteractions(taskCustomFieldValueManager);
    }

    @Test
    void createTaskPassesTheCustomFieldValues() throws Exception {
        TaskInitializeManager manager = Mockito.mock(TaskInitializeManager.class);
        TaskResponse response = new TaskResponse();
        response.setTaskDto(new TaskDto());
        Mockito.when(manager.initializeTask(any(TaskInitializeRequest.class))).thenReturn(response);
        CreateTaskTool tool = new CreateTaskTool(manager, viewConverter);

        tool.call(context(), args("""
                {"workspaceId":"w","teamId":"t","title":"New","customFieldValues":[
                    {"fieldId":"size","optionIds":["size-m"]},
                    {"fieldId":"approved","checked":false}
                ]}
                """));

        ArgumentCaptor<TaskInitializeRequest> captor = ArgumentCaptor.forClass(TaskInitializeRequest.class);
        Mockito.verify(manager).initializeTask(captor.capture());
        assertThat(captor.getValue().getCustomFieldValues())
                .extracting(TaskInitializeCustomFieldValueRequest::getTaskCustomFieldId, TaskInitializeCustomFieldValueRequest::getOptionIds, TaskInitializeCustomFieldValueRequest::getBooleanValue)
                .containsExactly(tuple("size", List.of("size-m"), null), tuple("approved", null, false));
    }

    @Test
    void aCustomFieldEntryWithoutAFieldIdIsRefused() throws Exception {
        UpdateTaskTool tool = new UpdateTaskTool(taskUpdateManager, taskCustomFieldValueManager);

        McpToolArguments args = args("""
                {"taskId":"task-1","customFieldValues":[{"text":"no field"}]}
                """);

        assertThatThrownBy(() -> tool.call(context(), args))
                .isInstanceOf(McpToolException.class)
                .hasMessage("mcp.error.argument.constraint");
        Mockito.verifyNoInteractions(taskCustomFieldValueManager);
    }

    @Test
    void theInputSchemaDescribesEachCustomFieldEntry() {
        McpSchemaNode schema = McpSchemaGenerator.forInput(McpUpdateTaskInput.class);

        McpSchemaNode entry = schema.getProperties().get("customFieldValues").getItems();
        assertThat(entry.getType()).isEqualTo(McpSchemaNode.TYPE_OBJECT);
        assertThat(entry.getRequired()).containsExactly("fieldId");
        assertThat(entry.getProperties().get("number").getType()).isEqualTo(McpSchemaNode.TYPE_NUMBER);
        assertThat(entry.getProperties().get("date").getFormat()).isEqualTo(McpSchemaNode.FORMAT_DATE);
        assertThat(entry.getProperties().get("optionIds").getItems().getType()).isEqualTo(McpSchemaNode.TYPE_STRING);
    }

    @Test
    void taskDetailShowsTheFieldsThatHaveAValueWithLabels() {
        TaskDto task = new TaskDto();
        task.setCustomFieldsWithValues(List.of(
                fieldWithValues("size", TaskCustomFieldType.SELECT, optionValue("size-m", "M", "passive-1")),
                fieldWithValues("points", TaskCustomFieldType.NUMBER, numberValue("8.500000")),
                fieldWithValues("people", TaskCustomFieldType.MEMBER, memberValue("account-1", "ali"))));

        McpTaskDetailView view = viewConverter.taskDetail(task);

        assertThat(view.getCustomFieldsWithValues()).extracting(McpTaskCustomFieldView::getFieldId, McpTaskCustomFieldView::getName, McpTaskCustomFieldView::getType)
                .containsExactly(tuple("size", "size", "SELECT"), tuple("points", "points", "NUMBER"), tuple("people", "people", "MEMBER"));
        assertThat(view.getCustomFieldsWithValues().get(0).getValues()).extracting("optionIdOrAccountId", "label", "optionDeleted").containsExactly(tuple("size-m", "M", true));
        assertThat(view.getCustomFieldsWithValues().get(1).getValues()).extracting("optionIdOrAccountId", "label", "optionDeleted").containsExactly(tuple(null, "8.5", false));
        assertThat(view.getCustomFieldsWithValues().get(2).getValues()).extracting("optionIdOrAccountId", "label").containsExactly(tuple("account-1", "ali"));
    }

    private TaskCustomFieldWithValuesDto fieldWithValues(String fieldId, TaskCustomFieldType type, TaskCustomFieldValueDto... values) {
        TaskCustomFieldDto field = new TaskCustomFieldDto();
        field.setTaskCustomFieldId(fieldId);
        field.setName(fieldId);
        field.setFieldType(type);
        TaskCustomFieldWithValuesDto fieldWithValues = new TaskCustomFieldWithValuesDto();
        fieldWithValues.setTaskCustomField(field);
        fieldWithValues.setValues(List.of(values));
        return fieldWithValues;
    }

    private TaskCustomFieldValueDto optionValue(String optionId, String label, String passiveId) {
        TaskCustomFieldOptionDto option = new TaskCustomFieldOptionDto();
        option.setTaskCustomFieldOptionId(optionId);
        option.setLabel(label);
        option.setPassiveId(passiveId);
        TaskCustomFieldValueDto value = new TaskCustomFieldValueDto();
        value.setOptionId(optionId);
        value.setOption(option);
        return value;
    }

    private TaskCustomFieldValueDto numberValue(String number) {
        TaskCustomFieldValueDto value = new TaskCustomFieldValueDto();
        value.setNumberValue(new BigDecimal(number));
        return value;
    }

    private TaskCustomFieldValueDto memberValue(String accountId, String username) {
        PlainAccountProfileDto account = new PlainAccountProfileDto();
        account.setAccountId(accountId);
        account.setUsername(username);
        TaskCustomFieldValueDto value = new TaskCustomFieldValueDto();
        value.setAccountId(accountId);
        value.setAccount(account);
        return value;
    }
}

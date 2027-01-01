package co.jinear.core.converter.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.request.task.TaskInitializeChecklistRequest;
import co.jinear.core.model.request.task.TaskInitializeRequest;
import co.jinear.core.model.request.task.customfield.TaskInitializeCustomFieldValueRequest;
import co.jinear.core.model.vo.task.InitializeChecklistOfNewTaskVo;
import co.jinear.core.model.vo.task.TaskInitializeVo;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldValueVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

class TaskInitializeVoConverterTest extends BaseTest {

    private static final ZonedDateTime ASSIGNED_DATE = ZonedDateTime.parse("2026-12-08T09:00:00Z");
    private static final ZonedDateTime DUE_DATE = ZonedDateTime.parse("2026-12-10T17:00:00Z");
    private static final LocalDate DATE_VALUE = LocalDate.parse("2026-12-24");
    private static final BigDecimal NUMBER_VALUE = new BigDecimal("12.50");

    private TaskInitializeVoConverter taskInitializeVoConverter;

    @BeforeEach
    void setUp() {
        taskInitializeVoConverter = Mappers.getMapper(TaskInitializeVoConverter.class);
    }

    @Test
    void should_map() {
        TaskInitializeCustomFieldValueRequest customFieldValueRequest = new TaskInitializeCustomFieldValueRequest();
        customFieldValueRequest.setTaskCustomFieldId("custom-field-1");
        customFieldValueRequest.setTextValue("text");
        customFieldValueRequest.setNumberValue(NUMBER_VALUE);
        customFieldValueRequest.setDateValue(DATE_VALUE);
        customFieldValueRequest.setBooleanValue(true);
        customFieldValueRequest.setOptionIds(List.of("option-1"));
        customFieldValueRequest.setAccountIds(List.of("account-1"));
        TaskInitializeRequest taskInitializeRequest = new TaskInitializeRequest();
        taskInitializeRequest.setWorkspaceId("workspace-1");
        taskInitializeRequest.setProjectId("project-1");
        taskInitializeRequest.setTopicId("topic-1");
        taskInitializeRequest.setAssignedTo("account-member");
        taskInitializeRequest.setAssignedDate(ASSIGNED_DATE);
        taskInitializeRequest.setDueDate(DUE_DATE);
        taskInitializeRequest.setHasPreciseAssignedDate(true);
        taskInitializeRequest.setHasPreciseDueDate(false);
        taskInitializeRequest.setTitle("Write release notes");
        taskInitializeRequest.setDescription("<p>Changes</p>");
        taskInitializeRequest.setSubTaskOf("task-parent");
        taskInitializeRequest.setBoardId("board-1");
        taskInitializeRequest.setFeedId("feed-1");
        taskInitializeRequest.setFeedItemId("feed-item-1");
        taskInitializeRequest.setCollaboratorIds(List.of("account-collaborator"));
        taskInitializeRequest.setCustomFieldValues(List.of(customFieldValueRequest));
        TaskInitializeChecklistRequest checklistRequest = new TaskInitializeChecklistRequest();
        checklistRequest.setTitle("Before release");
        checklistRequest.setItemLabels(List.of("Write docs", "Run tests"));
        taskInitializeRequest.setChecklists(List.of(checklistRequest));

        TaskInitializeVo taskInitializeVo = taskInitializeVoConverter.map(taskInitializeRequest);

        assertThat(taskInitializeVo.getWorkspaceId()).isEqualTo("workspace-1");
        assertThat(taskInitializeVo.getProjectId()).isEqualTo("project-1");
        assertThat(taskInitializeVo.getTopicId()).isEqualTo("topic-1");
        assertThat(taskInitializeVo.getOwnerId()).isNull();
        assertThat(taskInitializeVo.getAssignedTo()).isEqualTo("account-member");
        assertThat(taskInitializeVo.getAssignedDate()).isEqualTo(ASSIGNED_DATE);
        assertThat(taskInitializeVo.getDueDate()).isEqualTo(DUE_DATE);
        assertThat(taskInitializeVo.getHasPreciseAssignedDate()).isTrue();
        assertThat(taskInitializeVo.getHasPreciseDueDate()).isFalse();
        assertThat(taskInitializeVo.getTitle()).isEqualTo("Write release notes");
        assertThat(taskInitializeVo.getDescription()).isEqualTo("<p>Changes</p>");
        assertThat(taskInitializeVo.getSubTaskOf()).isEqualTo("task-parent");
        assertThat(taskInitializeVo.getBoardId()).isEqualTo("board-1");
        assertThat(taskInitializeVo.getFeedId()).isEqualTo("feed-1");
        assertThat(taskInitializeVo.getFeedItemId()).isEqualTo("feed-item-1");
        assertThat(taskInitializeVo.getCollaboratorIds()).containsExactly("account-collaborator");
        assertThat(taskInitializeVo.getDuplicatedFromTaskId()).isNull();
        assertThat(taskInitializeVo.getChecklists())
                .extracting(InitializeChecklistOfNewTaskVo::getTitle, InitializeChecklistOfNewTaskVo::getItemLabels)
                .containsExactly(tuple("Before release", List.of("Write docs", "Run tests")));
        assertThat(taskInitializeVo.getCustomFieldValues()).hasSize(1);
        TaskCustomFieldValueVo taskCustomFieldValueVo = taskInitializeVo.getCustomFieldValues().getFirst();
        assertThat(taskCustomFieldValueVo.getTaskCustomFieldId()).isEqualTo("custom-field-1");
        assertThat(taskCustomFieldValueVo.getTextValue()).isEqualTo("text");
        assertThat(taskCustomFieldValueVo.getNumberValue()).isEqualTo(NUMBER_VALUE);
        assertThat(taskCustomFieldValueVo.getDateValue()).isEqualTo(DATE_VALUE);
        assertThat(taskCustomFieldValueVo.getBooleanValue()).isTrue();
        assertThat(taskCustomFieldValueVo.getOptionIds()).containsExactly("option-1");
        assertThat(taskCustomFieldValueVo.getAccountIds()).containsExactly("account-1");
    }
}

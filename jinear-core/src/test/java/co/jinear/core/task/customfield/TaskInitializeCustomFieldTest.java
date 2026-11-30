package co.jinear.core.task.customfield;

import co.jinear.core.config.properties.FeProperties;
import co.jinear.core.converter.reminder.ReminderConverter;
import co.jinear.core.converter.task.TaskInitializeVoConverter;
import co.jinear.core.converter.task.TaskUrlConverter;
import co.jinear.core.converter.task.customfield.TaskCustomFieldVoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.manager.task.TaskInitializeManager;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldDto;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.dto.workspace.WorkspaceDto;
import co.jinear.core.model.enumtype.task.TaskCustomFieldType;
import co.jinear.core.model.enumtype.team.TeamStateType;
import co.jinear.core.model.request.task.TaskInitializeRequest;
import co.jinear.core.model.request.task.customfield.TaskInitializeCustomFieldValueRequest;
import co.jinear.core.model.vo.task.TaskInitializeVo;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldValueVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.task.TaskActivityService;
import co.jinear.core.service.task.TaskInitializeService;
import co.jinear.core.service.task.TaskRetrieveService;
import co.jinear.core.service.task.customfield.TaskCustomFieldRetrieveService;
import co.jinear.core.service.task.reminder.TaskReminderOperationService;
import co.jinear.core.service.team.TeamRetrieveService;
import co.jinear.core.service.team.member.TeamMemberRetrieveService;
import co.jinear.core.service.topic.TopicRetrieveService;
import co.jinear.core.service.workspace.WorkspaceRetrieveService;
import co.jinear.core.validator.project.MilestoneValidator;
import co.jinear.core.validator.project.ProjectAccessValidator;
import co.jinear.core.validator.task.TaskBoardAccessValidator;
import co.jinear.core.validator.task.TaskCustomFieldValueValidator;
import co.jinear.core.validator.team.TeamAccessValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;

class TaskInitializeCustomFieldTest {

    private final TaskInitializeService taskInitializeService = Mockito.mock(TaskInitializeService.class);
    private final TeamRetrieveService teamRetrieveService = Mockito.mock(TeamRetrieveService.class);
    private final WorkspaceRetrieveService workspaceRetrieveService = Mockito.mock(WorkspaceRetrieveService.class);
    private final SessionInfoService sessionInfoService = Mockito.mock(SessionInfoService.class);
    private final TaskCustomFieldRetrieveService taskCustomFieldRetrieveService = Mockito.mock(TaskCustomFieldRetrieveService.class);
    private final TaskInitializeManager manager = manager();

    @BeforeEach
    void setUp() {
        Mockito.when(sessionInfoService.currentAccountId()).thenReturn("account-1");
        Mockito.when(teamRetrieveService.checkTeamExistenceWithState("ws-1", "team-1", TeamStateType.ACTIVE)).thenReturn(true);
        Mockito.when(taskInitializeService.initializeTask(any(TaskInitializeVo.class))).thenReturn(task());
        Mockito.when(teamRetrieveService.retrieveTeam("team-1")).thenReturn(new TeamDto());
        Mockito.when(workspaceRetrieveService.retrieveWorkspaceWithId("ws-1")).thenReturn(new WorkspaceDto());
        Mockito.when(taskCustomFieldRetrieveService.retrieveCustomFieldsWorkspaceAndTeamFieldsCombined("ws-1", "team-1")).thenReturn(List.of(
                field("client", "Client", true),
                field("notes", "Notes", false)));
    }

    @Test
    void aTaskWithoutTheValueOfARequiredFieldIsNotCreated() {
        TaskInitializeRequest request = request(text("notes", "later"));

        assertThatThrownBy(() -> manager.initializeTask(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("task.custom-field.value.required-missing");
        Mockito.verifyNoInteractions(taskInitializeService);
    }

    @Test
    void theValuesGoToTheNewTask() {
        manager.initializeTask(request(text("client", "Acme"), text("notes", "later")));

        ArgumentCaptor<TaskInitializeVo> captor = ArgumentCaptor.forClass(TaskInitializeVo.class);
        Mockito.verify(taskInitializeService).initializeTask(captor.capture());
        assertThat(captor.getValue().getCustomFieldValues())
                .extracting(TaskCustomFieldValueVo::getTaskCustomFieldId, TaskCustomFieldValueVo::getTextValue)
                .containsExactly(
                        tuple("client", "Acme"),
                        tuple("notes", "later"));
    }

    private TaskCustomFieldDto field(String fieldId, String name, boolean required) {
        TaskCustomFieldDto field = new TaskCustomFieldDto();
        field.setTaskCustomFieldId(fieldId);
        field.setWorkspaceId("ws-1");
        field.setName(name);
        field.setFieldType(TaskCustomFieldType.TEXT);
        field.setRequired(required);
        field.setActiveOptions(List.of());
        return field;
    }

    private TaskInitializeCustomFieldValueRequest text(String fieldId, String text) {
        TaskInitializeCustomFieldValueRequest value = new TaskInitializeCustomFieldValueRequest();
        value.setTaskCustomFieldId(fieldId);
        value.setTextValue(text);
        return value;
    }

    private TaskInitializeRequest request(TaskInitializeCustomFieldValueRequest... values) {
        TaskInitializeRequest request = new TaskInitializeRequest();
        request.setWorkspaceId("ws-1");
        request.setTeamId("team-1");
        request.setTitle("Release");
        request.setCustomFieldValues(List.of(values));
        return request;
    }

    private TaskDto task() {
        TaskDto task = new TaskDto();
        task.setTaskId("task-1");
        task.setWorkspaceId("ws-1");
        task.setTeamId("team-1");
        return task;
    }

    private TaskInitializeManager manager() {
        FeProperties feProperties = new FeProperties();
        feProperties.setTaskUrl("https://app.jinear.co/{workspaceName}/task/{taskTag}");
        return new TaskInitializeManager(
                taskInitializeService,
                teamRetrieveService,
                workspaceRetrieveService,
                sessionInfoService,
                Mockito.mock(WorkspaceValidator.class),
                Mockito.mock(TeamAccessValidator.class),
                Mappers.getMapper(TaskInitializeVoConverter.class),
                new TaskUrlConverter(feProperties),
                Mockito.mock(TaskActivityService.class),
                Mockito.mock(TaskBoardAccessValidator.class),
                Mockito.mock(TaskRetrieveService.class),
                Mockito.mock(TopicRetrieveService.class),
                Mockito.mock(ProjectAccessValidator.class),
                Mockito.mock(MilestoneValidator.class),
                Mockito.mock(TaskReminderOperationService.class),
                Mappers.getMapper(ReminderConverter.class),
                taskCustomFieldRetrieveService,
                new TaskCustomFieldValueValidator(Mockito.mock(TeamMemberRetrieveService.class)),
                Mappers.getMapper(TaskCustomFieldVoConverter.class));
    }
}

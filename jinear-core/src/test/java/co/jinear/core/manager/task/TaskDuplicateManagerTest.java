package co.jinear.core.manager.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.task.TaskDuplicateVoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.task.TaskCollaboratorDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.task.TaskRelationDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldValueDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldWithValuesDto;
import co.jinear.core.model.dto.topic.TopicDto;
import co.jinear.core.model.enumtype.project.ProjectStateType;
import co.jinear.core.model.enumtype.task.TaskRelationType;
import co.jinear.core.model.response.task.TaskResponse;
import co.jinear.core.model.vo.task.TaskDuplicateVo;
import co.jinear.core.model.vo.task.TaskInitializeVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.project.ProjectRetrieveService;
import co.jinear.core.service.task.TaskActivityService;
import co.jinear.core.service.task.TaskInitializeService;
import co.jinear.core.service.task.TaskProjectVisibilityMaskService;
import co.jinear.core.service.task.TaskRetrieveService;
import co.jinear.core.service.task.customfield.TaskCustomFieldRetrieveService;
import co.jinear.core.service.topic.TopicRetrieveService;
import co.jinear.core.validator.project.ProjectAccessValidator;
import co.jinear.core.validator.task.TaskAccessValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TaskDuplicateManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String SESSION_ID = "session-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PROJECT_ID = "project-1";
    private static final String SOURCE_TASK_ID = "task-source";
    private static final String DUPLICATED_TASK_ID = "task-duplicated";
    private static final String TOPIC_ID = "topic-1";
    private static final String PARENT_TASK_ID = "task-parent";

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private TaskRetrieveService taskRetrieveService;
    @Mock
    private TaskAccessValidator taskAccessValidator;
    @Mock
    private ProjectRetrieveService projectRetrieveService;
    @Mock
    private TopicRetrieveService topicRetrieveService;
    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private ProjectAccessValidator projectAccessValidator;
    @Mock
    private TaskCustomFieldRetrieveService taskCustomFieldRetrieveService;
    @Mock
    private TaskProjectVisibilityMaskService taskProjectVisibilityMaskService;
    @Mock
    private TaskDuplicateVoConverter taskDuplicateVoConverter;
    @Mock
    private TaskInitializeService taskInitializeService;
    @Mock
    private TaskActivityService taskActivityService;

    @InjectMocks
    private TaskDuplicateManager taskDuplicateManager;

    private TaskDto sourceTask;

    @BeforeEach
    void setUp() {
        sourceTask = new TaskDto();
        sourceTask.setTaskId(SOURCE_TASK_ID);
        sourceTask.setWorkspaceId(WORKSPACE_ID);
        sourceTask.setProjectId(PROJECT_ID);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(taskRetrieveService.retrieve(SOURCE_TASK_ID)).thenReturn(sourceTask);
    }

    @Test
    void should_initialize_duplicated_task_and_create_its_activity() {
        TaskInitializeVo taskInitializeVo = new TaskInitializeVo();
        TaskDto duplicatedTask = stubSuccessfulDuplication(taskInitializeVo);

        TaskResponse taskResponse = taskDuplicateManager.duplicateTask(SOURCE_TASK_ID);

        assertThat(taskResponse.getTaskDto()).isSameAs(duplicatedTask);
        verify(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, sourceTask);
        verify(taskActivityService).initializeNewTaskActivity(ACCOUNT_ID, SESSION_ID, duplicatedTask);
    }

    @Test
    void should_pass_active_topic_visible_parent_and_active_fields() {
        TopicDto topicDto = new TopicDto();
        topicDto.setTopicId(TOPIC_ID);
        TaskCustomFieldDto activeField = new TaskCustomFieldDto();
        sourceTask.setTopicId(TOPIC_ID);
        sourceTask.setRelations(Set.of(buildSubtaskRelation(PARENT_TASK_ID)));
        stubSuccessfulDuplication(new TaskInitializeVo());
        when(topicRetrieveService.retrieveOptional(TOPIC_ID)).thenReturn(Optional.of(topicDto));
        when(taskCustomFieldRetrieveService.retrieveCustomFieldsWorkspaceAndProjectFieldsCombined(WORKSPACE_ID, PROJECT_ID)).thenReturn(List.of(activeField));

        taskDuplicateManager.duplicateTask(SOURCE_TASK_ID);

        TaskDuplicateVo taskDuplicateVo = captureTaskDuplicateVo();
        assertThat(taskDuplicateVo.getPerformedBy()).isEqualTo(ACCOUNT_ID);
        assertThat(taskDuplicateVo.getPerformedBySessionId()).isEqualTo(SESSION_ID);
        assertThat(taskDuplicateVo.getActiveTopicId()).isEqualTo(TOPIC_ID);
        assertThat(taskDuplicateVo.getVisibleParentTaskId()).isEqualTo(PARENT_TASK_ID);
        assertThat(taskDuplicateVo.getActiveCustomFields()).containsExactly(activeField);
    }

    @Test
    void should_leave_out_deleted_topic_and_parent_hidden_from_account() {
        sourceTask.setTopicId(TOPIC_ID);
        sourceTask.setRelations(Set.of(buildSubtaskRelation(null)));
        stubSuccessfulDuplication(new TaskInitializeVo());
        when(topicRetrieveService.retrieveOptional(TOPIC_ID)).thenReturn(Optional.empty());

        taskDuplicateManager.duplicateTask(SOURCE_TASK_ID);

        TaskDuplicateVo taskDuplicateVo = captureTaskDuplicateVo();
        assertThat(taskDuplicateVo.getActiveTopicId()).isNull();
        assertThat(taskDuplicateVo.getVisibleParentTaskId()).isNull();
    }

    @Test
    void should_keep_only_accounts_that_are_in_workspace_and_project() {
        sourceTask.setAssignedTo("assignee");
        sourceTask.setTaskCollaborators(Set.of(buildCollaborator("left-workspace")));
        sourceTask.setCustomFieldsWithValues(List.of(buildMemberField("left-project")));
        stubSuccessfulDuplication(new TaskInitializeVo());
        when(workspaceValidator.isAccountWorkspaceMember("assignee", WORKSPACE_ID)).thenReturn(true);
        when(workspaceValidator.isAccountWorkspaceMember("left-workspace", WORKSPACE_ID)).thenReturn(false);
        when(workspaceValidator.isAccountWorkspaceMember("left-project", WORKSPACE_ID)).thenReturn(true);
        when(projectAccessValidator.isAccountProjectMember("assignee", PROJECT_ID)).thenReturn(true);
        when(projectAccessValidator.isAccountProjectMember("left-project", PROJECT_ID)).thenReturn(false);

        taskDuplicateManager.duplicateTask(SOURCE_TASK_ID);

        assertThat(captureTaskDuplicateVo().getAccountIdsWithProjectAccess()).containsExactly("assignee");
    }

    @Test
    void should_not_initialize_task_when_account_has_no_task_access() {
        doThrow(new NoAccessException()).when(taskAccessValidator).validateTaskAccess(ACCOUNT_ID, sourceTask);

        assertThatThrownBy(() -> taskDuplicateManager.duplicateTask(SOURCE_TASK_ID)).isInstanceOf(NoAccessException.class);

        verifyNoInteractions(taskInitializeService, taskActivityService);
    }

    @Test
    void should_not_initialize_task_when_project_is_not_active() {
        when(projectRetrieveService.checkProjectExistenceWithState(WORKSPACE_ID, PROJECT_ID, ProjectStateType.ACTIVE)).thenReturn(false);

        assertThatThrownBy(() -> taskDuplicateManager.duplicateTask(SOURCE_TASK_ID)).isInstanceOf(BusinessException.class);

        verifyNoInteractions(taskInitializeService, taskActivityService);
    }

    private TaskDto stubSuccessfulDuplication(TaskInitializeVo taskInitializeVo) {
        TaskDto duplicatedTask = new TaskDto();
        duplicatedTask.setTaskId(DUPLICATED_TASK_ID);
        when(projectRetrieveService.checkProjectExistenceWithState(WORKSPACE_ID, PROJECT_ID, ProjectStateType.ACTIVE)).thenReturn(true);
        when(taskDuplicateVoConverter.map(any(TaskDuplicateVo.class))).thenReturn(taskInitializeVo);
        when(taskInitializeService.initializeTaskAndReturnTaskId(taskInitializeVo)).thenReturn(DUPLICATED_TASK_ID);
        when(taskRetrieveService.retrieve(DUPLICATED_TASK_ID)).thenReturn(duplicatedTask);
        when(taskProjectVisibilityMaskService.maskRelationsHiddenFromAccount(ACCOUNT_ID, sourceTask)).thenReturn(sourceTask);
        when(taskProjectVisibilityMaskService.maskRelationsHiddenFromAccount(ACCOUNT_ID, duplicatedTask)).thenReturn(duplicatedTask);
        return duplicatedTask;
    }

    private TaskDuplicateVo captureTaskDuplicateVo() {
        ArgumentCaptor<TaskDuplicateVo> captor = ArgumentCaptor.forClass(TaskDuplicateVo.class);
        verify(taskDuplicateVoConverter).map(captor.capture());
        return captor.getValue();
    }

    private TaskRelationDto buildSubtaskRelation(String relatedTaskId) {
        TaskRelationDto taskRelationDto = new TaskRelationDto();
        taskRelationDto.setRelationType(TaskRelationType.SUBTASK);
        taskRelationDto.setRelatedTaskId(relatedTaskId);
        return taskRelationDto;
    }

    private TaskCollaboratorDto buildCollaborator(String accountId) {
        TaskCollaboratorDto taskCollaboratorDto = new TaskCollaboratorDto();
        taskCollaboratorDto.setAccountId(accountId);
        return taskCollaboratorDto;
    }

    private TaskCustomFieldWithValuesDto buildMemberField(String accountId) {
        TaskCustomFieldValueDto value = new TaskCustomFieldValueDto();
        value.setAccountId(accountId);
        TaskCustomFieldWithValuesDto fieldWithValues = new TaskCustomFieldWithValuesDto();
        fieldWithValues.setValues(List.of(value));
        return fieldWithValues;
    }
}

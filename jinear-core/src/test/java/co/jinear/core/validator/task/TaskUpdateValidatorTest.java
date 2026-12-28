package co.jinear.core.validator.task;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.project.workflow.ProjectWorkflowStatusDto;
import co.jinear.core.model.dto.topic.TopicDto;
import co.jinear.core.service.project.workflow.ProjectWorkflowStatusRetrieveService;
import co.jinear.core.service.topic.TopicRetrieveService;
import co.jinear.core.validator.project.ProjectAccessValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TaskUpdateValidatorTest extends BaseTest {

    private static final String PROJECT_ID = "project-1";
    private static final String OTHER_PROJECT_ID = "project-2";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String STATUS_ID = "status-1";
    private static final String TOPIC_ID = "topic-1";
    private static final String ASSIGNEE_ID = "assignee-1";

    @Mock
    private ProjectWorkflowStatusRetrieveService projectWorkflowStatusRetrieveService;
    @Mock
    private TopicRetrieveService topicRetrieveService;
    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private ProjectAccessValidator projectAccessValidator;

    private TaskUpdateValidator taskUpdateValidator;

    @BeforeEach
    void setUp() {
        taskUpdateValidator = new TaskUpdateValidator(
                projectWorkflowStatusRetrieveService,
                topicRetrieveService,
                workspaceValidator,
                projectAccessValidator
        );
    }

    @Test
    void should_refuse_workflow_status_when_one_task_is_in_another_project() {
        ProjectWorkflowStatusDto workflowStatus = new ProjectWorkflowStatusDto();
        workflowStatus.setProjectId(PROJECT_ID);
        when(projectWorkflowStatusRetrieveService.retrieve(STATUS_ID)).thenReturn(workflowStatus);

        assertThatCode(() -> taskUpdateValidator.validateWorkflowStatusIsInEachTaskProject(STATUS_ID, List.of(PROJECT_ID))).doesNotThrowAnyException();
        assertThatThrownBy(() -> taskUpdateValidator.validateWorkflowStatusIsInEachTaskProject(STATUS_ID, List.of(PROJECT_ID, OTHER_PROJECT_ID)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("task.workflow-status.not-in-task-project");
    }

    @Test
    void should_refuse_topic_when_one_task_is_in_another_project() {
        TopicDto topicDto = new TopicDto();
        topicDto.setProjectId(PROJECT_ID);
        when(topicRetrieveService.retrieveOptional(TOPIC_ID)).thenReturn(Optional.of(topicDto));

        assertThatCode(() -> taskUpdateValidator.validateTopicIsInEachTaskProject(TOPIC_ID, List.of(PROJECT_ID))).doesNotThrowAnyException();
        assertThatThrownBy(() -> taskUpdateValidator.validateTopicIsInEachTaskProject(TOPIC_ID, List.of(PROJECT_ID, OTHER_PROJECT_ID)))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_refuse_assignee_who_is_not_member_of_one_task_project() {
        lenient().doThrow(new NoAccessException()).when(projectAccessValidator).validateProjectMember(ASSIGNEE_ID, OTHER_PROJECT_ID);

        assertThatThrownBy(() -> taskUpdateValidator.validateAssigneeIsWorkspaceMemberAndMemberOfEachTaskProject(ASSIGNEE_ID, WORKSPACE_ID, List.of(PROJECT_ID, OTHER_PROJECT_ID)))
                .isInstanceOf(NoAccessException.class);

        verify(workspaceValidator).validateHasAccess(ASSIGNEE_ID, WORKSPACE_ID);
        verify(projectAccessValidator).validateProjectMember(ASSIGNEE_ID, PROJECT_ID);
    }
}

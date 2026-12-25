package co.jinear.core.service.topic;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.topic.TopicDto;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import co.jinear.core.model.vo.workspace.WorkspaceActivityCreateVo;
import co.jinear.core.service.workspace.activity.WorkspaceActivityService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class TopicActivityServiceTest extends BaseTest {

    private static final String PERFORMED_BY = "account-1";
    private static final String SESSION_ID = "session-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PROJECT_ID = "project-1";
    private static final String TOPIC_ID = "topic-1";

    @Mock
    private WorkspaceActivityService workspaceActivityService;
    @Captor
    private ArgumentCaptor<WorkspaceActivityCreateVo> workspaceActivityCreateVoCaptor;

    private TopicActivityService topicActivityService;

    @BeforeEach
    void setUp() {
        topicActivityService = new TopicActivityService(workspaceActivityService);
    }

    @Test
    void should_create_topic_initialized_activity_with_name_as_new_state() {
        TopicDto topicDto = buildTopic("Backend", "be", "1C7ED6");

        topicActivityService.initializeTopicInitializedActivity(PERFORMED_BY, SESSION_ID, topicDto);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertTopicActivity(workspaceActivityCreateVo, WorkspaceActivityType.TOPIC_INITIALIZED, null, "Backend");
    }

    @Test
    void should_create_topic_name_changed_activity_when_only_name_is_different() {
        TopicDto topicDtoBeforeUpdate = buildTopic("Backend", "be", "1C7ED6");
        TopicDto topicDtoAfterUpdate = buildTopic("Platform", "be", "1C7ED6");

        topicActivityService.initializeTopicNameTagAndColorChangedActivities(PERFORMED_BY, SESSION_ID, topicDtoBeforeUpdate, topicDtoAfterUpdate);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertTopicActivity(workspaceActivityCreateVo, WorkspaceActivityType.TOPIC_NAME_CHANGED, "Backend", "Platform");
    }

    @Test
    void should_create_topic_tag_changed_activity_when_only_tag_is_different() {
        TopicDto topicDtoBeforeUpdate = buildTopic("Backend", "be", "1C7ED6");
        TopicDto topicDtoAfterUpdate = buildTopic("Backend", "api", "1C7ED6");

        topicActivityService.initializeTopicNameTagAndColorChangedActivities(PERFORMED_BY, SESSION_ID, topicDtoBeforeUpdate, topicDtoAfterUpdate);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertTopicActivity(workspaceActivityCreateVo, WorkspaceActivityType.TOPIC_TAG_CHANGED, "be", "api");
    }

    @Test
    void should_create_topic_color_changed_activity_when_only_color_is_different() {
        TopicDto topicDtoBeforeUpdate = buildTopic("Backend", "be", "1C7ED6");
        TopicDto topicDtoAfterUpdate = buildTopic("Backend", "be", "37B24D");

        topicActivityService.initializeTopicNameTagAndColorChangedActivities(PERFORMED_BY, SESSION_ID, topicDtoBeforeUpdate, topicDtoAfterUpdate);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertTopicActivity(workspaceActivityCreateVo, WorkspaceActivityType.TOPIC_COLOR_CHANGED, "1C7ED6", "37B24D");
    }

    @Test
    void should_create_one_activity_for_each_of_name_tag_and_color_when_all_are_different() {
        TopicDto topicDtoBeforeUpdate = buildTopic("Backend", "be", "1C7ED6");
        TopicDto topicDtoAfterUpdate = buildTopic("Platform", "api", "37B24D");

        topicActivityService.initializeTopicNameTagAndColorChangedActivities(PERFORMED_BY, SESSION_ID, topicDtoBeforeUpdate, topicDtoAfterUpdate);

        verify(workspaceActivityService, times(3)).createWorkspaceActivity(workspaceActivityCreateVoCaptor.capture());
        List<WorkspaceActivityCreateVo> workspaceActivityCreateVos = workspaceActivityCreateVoCaptor.getAllValues();
        assertThat(workspaceActivityCreateVos)
                .extracting(WorkspaceActivityCreateVo::getType)
                .containsExactly(WorkspaceActivityType.TOPIC_NAME_CHANGED, WorkspaceActivityType.TOPIC_TAG_CHANGED, WorkspaceActivityType.TOPIC_COLOR_CHANGED);
    }

    @Test
    void should_not_create_activity_when_name_tag_and_color_are_the_same() {
        TopicDto topicDtoBeforeUpdate = buildTopic("Backend", "be", "1C7ED6");
        TopicDto topicDtoAfterUpdate = buildTopic("Backend", "be", "1C7ED6");

        topicActivityService.initializeTopicNameTagAndColorChangedActivities(PERFORMED_BY, SESSION_ID, topicDtoBeforeUpdate, topicDtoAfterUpdate);

        verifyNoInteractions(workspaceActivityService);
    }

    @Test
    void should_create_topic_deleted_activity_with_name_as_old_state() {
        TopicDto topicDto = buildTopic("Backend", "be", "1C7ED6");

        topicActivityService.initializeTopicDeletedActivity(PERFORMED_BY, SESSION_ID, topicDto);

        WorkspaceActivityCreateVo workspaceActivityCreateVo = captureActivity();
        assertTopicActivity(workspaceActivityCreateVo, WorkspaceActivityType.TOPIC_DELETED, "Backend", null);
    }

    private WorkspaceActivityCreateVo captureActivity() {
        verify(workspaceActivityService).createWorkspaceActivity(workspaceActivityCreateVoCaptor.capture());
        return workspaceActivityCreateVoCaptor.getValue();
    }

    private void assertTopicActivity(WorkspaceActivityCreateVo workspaceActivityCreateVo, WorkspaceActivityType type, String oldState, String newState) {
        assertThat(workspaceActivityCreateVo.getType()).isEqualTo(type);
        assertThat(workspaceActivityCreateVo.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(workspaceActivityCreateVo.getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(workspaceActivityCreateVo.getRelatedObjectId()).isEqualTo(TOPIC_ID);
        assertThat(workspaceActivityCreateVo.getPerformedBy()).isEqualTo(PERFORMED_BY);
        assertThat(workspaceActivityCreateVo.getPerformedBySessionId()).isEqualTo(SESSION_ID);
        assertThat(workspaceActivityCreateVo.getOldState()).isEqualTo(oldState);
        assertThat(workspaceActivityCreateVo.getNewState()).isEqualTo(newState);
        assertThat(workspaceActivityCreateVo.getTaskId()).isNull();
        assertThat(workspaceActivityCreateVo.getBoardId()).isNull();
    }

    private TopicDto buildTopic(String name, String tag, String color) {
        TopicDto topicDto = new TopicDto();
        topicDto.setTopicId(TOPIC_ID);
        topicDto.setWorkspaceId(WORKSPACE_ID);
        topicDto.setProjectId(PROJECT_ID);
        topicDto.setName(name);
        topicDto.setTag(tag);
        topicDto.setColor(color);
        return topicDto;
    }
}

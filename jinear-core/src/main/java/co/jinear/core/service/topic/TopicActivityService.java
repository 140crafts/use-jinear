package co.jinear.core.service.topic;

import co.jinear.core.model.dto.topic.TopicDto;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import co.jinear.core.model.vo.workspace.WorkspaceActivityCreateVo;
import co.jinear.core.service.workspace.activity.WorkspaceActivityService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class TopicActivityService {

    private final WorkspaceActivityService workspaceActivityService;

    public void initializeTopicInitializedActivity(String performedBy, String performedBySessionId, TopicDto topicDto) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, topicDto);
        vo.setType(WorkspaceActivityType.TOPIC_INITIALIZED);
        vo.setNewState(topicDto.getName());
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    public void initializeTopicNameTagAndColorChangedActivities(String performedBy, String performedBySessionId, TopicDto topicDtoBeforeUpdate, TopicDto topicDtoAfterUpdate) {
        initializeTopicNameChangedActivity(performedBy, performedBySessionId, topicDtoBeforeUpdate, topicDtoAfterUpdate);
        initializeTopicTagChangedActivity(performedBy, performedBySessionId, topicDtoBeforeUpdate, topicDtoAfterUpdate);
        initializeTopicColorChangedActivity(performedBy, performedBySessionId, topicDtoBeforeUpdate, topicDtoAfterUpdate);
    }

    public void initializeTopicDeletedActivity(String performedBy, String performedBySessionId, TopicDto topicDtoBeforeDelete) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, topicDtoBeforeDelete);
        vo.setType(WorkspaceActivityType.TOPIC_DELETED);
        vo.setOldState(topicDtoBeforeDelete.getName());
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    private void initializeTopicNameChangedActivity(String performedBy, String performedBySessionId, TopicDto topicDtoBeforeUpdate, TopicDto topicDtoAfterUpdate) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, topicDtoAfterUpdate);
        vo.setType(WorkspaceActivityType.TOPIC_NAME_CHANGED);
        vo.setOldState(topicDtoBeforeUpdate.getName());
        vo.setNewState(topicDtoAfterUpdate.getName());
        createWorkspaceActivityIfStateChanged(vo);
    }

    private void initializeTopicTagChangedActivity(String performedBy, String performedBySessionId, TopicDto topicDtoBeforeUpdate, TopicDto topicDtoAfterUpdate) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, topicDtoAfterUpdate);
        vo.setType(WorkspaceActivityType.TOPIC_TAG_CHANGED);
        vo.setOldState(topicDtoBeforeUpdate.getTag());
        vo.setNewState(topicDtoAfterUpdate.getTag());
        createWorkspaceActivityIfStateChanged(vo);
    }

    private void initializeTopicColorChangedActivity(String performedBy, String performedBySessionId, TopicDto topicDtoBeforeUpdate, TopicDto topicDtoAfterUpdate) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, topicDtoAfterUpdate);
        vo.setType(WorkspaceActivityType.TOPIC_COLOR_CHANGED);
        vo.setOldState(topicDtoBeforeUpdate.getColor());
        vo.setNewState(topicDtoAfterUpdate.getColor());
        createWorkspaceActivityIfStateChanged(vo);
    }

    private void createWorkspaceActivityIfStateChanged(WorkspaceActivityCreateVo vo) {
        if (Objects.equals(vo.getOldState(), vo.getNewState())) {
            return;
        }
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    private WorkspaceActivityCreateVo buildWithCommonValues(String performedBy, String performedBySessionId, TopicDto topicDto) {
        return WorkspaceActivityCreateVo
                .builder()
                .workspaceId(topicDto.getWorkspaceId())
                .projectId(topicDto.getProjectId())
                .performedBy(performedBy)
                .performedBySessionId(performedBySessionId)
                .relatedObjectId(topicDto.getTopicId())
                .build();
    }
}

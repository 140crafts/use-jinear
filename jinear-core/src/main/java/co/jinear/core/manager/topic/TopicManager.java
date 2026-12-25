package co.jinear.core.manager.topic;

import co.jinear.core.converter.topic.TopicInitializeVoConverter;
import co.jinear.core.converter.topic.TopicUpdateVoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.topic.TopicDto;
import co.jinear.core.model.request.topic.TopicInitializeRequest;
import co.jinear.core.model.request.topic.TopicUpdateRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.topic.TopicResponse;
import co.jinear.core.model.vo.topic.TopicDeleteVo;
import co.jinear.core.model.vo.topic.TopicInitializeVo;
import co.jinear.core.model.vo.topic.TopicUpdateVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.topic.TopicActivityService;
import co.jinear.core.service.topic.TopicInitializeService;
import co.jinear.core.service.topic.TopicRetrieveService;
import co.jinear.core.service.topic.TopicUpdateService;
import co.jinear.core.validator.common.ColorValidator;
import co.jinear.core.validator.project.ProjectAccessValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
public class TopicManager {

    private static final Pattern TAG_PATTERN = Pattern.compile("^[A-Za-z0-9]{1,16}$");

    private final TopicInitializeService topicInitializeService;
    private final TopicRetrieveService topicRetrieveService;
    private final TopicUpdateService topicUpdateService;
    private final SessionInfoService sessionInfoService;
    private final WorkspaceValidator workspaceValidator;
    private final ProjectAccessValidator projectAccessValidator;
    private final ColorValidator colorValidator;
    private final TopicInitializeVoConverter topicInitializeVoConverter;
    private final TopicUpdateVoConverter topicUpdateVoConverter;
    private final TopicActivityService topicActivityService;

    public TopicResponse retrieveTopic(String topicId) {
        String currentAccountId = sessionInfoService.currentAccountId();
        retrieveTopicAndValidateAccess(topicId, currentAccountId);
        log.info("Retrieve topic has started. currentAccountId: {}", currentAccountId);
        TopicDto topicDto = topicRetrieveService.retrieve(topicId);
        return mapResponse(topicDto);
    }

    public TopicResponse retrieveTopicByTag(String projectId, String workspaceId, String topicTag) {
        String currentAccountId = sessionInfoService.currentAccountId();
        log.info("Retrieve topic has started. currentAccountId: {}", currentAccountId);
        TopicDto topicDto = topicRetrieveService.retrieveByTag(projectId, workspaceId, topicTag);
        validateAccess(topicDto, currentAccountId);
        return mapResponse(topicDto);
    }

    public TopicResponse initializeTopic(TopicInitializeRequest topicInitializeRequest) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        validateAccess(topicInitializeRequest, currentAccountId);
        validateTag(topicInitializeRequest.getTag());
        colorValidator.validateHexColorIfPresent(topicInitializeRequest.getColor());
        log.info("Initialize topic has started. currentAccountId: {}", currentAccountId);
        TopicInitializeVo topicInitializeVo = topicInitializeVoConverter.map(topicInitializeRequest, currentAccountId);
        TopicDto topicDto = topicInitializeService.initializeTopic(topicInitializeVo);
        topicActivityService.initializeTopicInitializedActivity(currentAccountId, currentAccountSessionId, topicDto);
        return mapResponse(topicDto);
    }

    public TopicResponse updateTopic(TopicUpdateRequest topicUpdateRequest) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        TopicDto topicDtoBeforeUpdate = retrieveTopicAndValidateAccess(topicUpdateRequest.getTopicId(), currentAccountId);
        Optional.of(topicUpdateRequest).map(TopicUpdateRequest::getTag).ifPresent(this::validateTag);
        colorValidator.validateHexColorIfPresent(topicUpdateRequest.getColor());
        log.info("Update topic has started. currentAccountId: {}, topicUpdateRequest: {}", currentAccountId, topicUpdateRequest);
        TopicUpdateVo topicUpdateVo = topicUpdateVoConverter.map(topicUpdateRequest);
        TopicDto topicDto = topicUpdateService.updateTopic(topicUpdateVo);
        topicActivityService.initializeTopicNameTagAndColorChangedActivities(currentAccountId, currentAccountSessionId, topicDtoBeforeUpdate, topicDto);
        return mapResponse(topicDto);
    }

    public BaseResponse deleteTopic(String topicId) {
        String currentAccountId = sessionInfoService.currentAccountId();
        String currentAccountSessionId = sessionInfoService.currentAccountSessionId();
        TopicDto topicDtoBeforeDelete = retrieveTopicAndValidateAccess(topicId, currentAccountId);
        log.info("Delete topic has started. currentAccountId: {}, topicId: {}", currentAccountId, topicId);
        topicUpdateService.deleteTopic(
                TopicDeleteVo.builder()
                        .topicId(topicId)
                        .responsibleAccountId(currentAccountId)
                        .build());
        topicActivityService.initializeTopicDeletedActivity(currentAccountId, currentAccountSessionId, topicDtoBeforeDelete);
        return new BaseResponse();
    }

    private TopicResponse mapResponse(TopicDto topicDto) {
        TopicResponse topicResponse = new TopicResponse();
        topicResponse.setTopicDto(topicDto);
        return topicResponse;
    }

    private void validateTag(String tag) {
        boolean lettersAndDigitsOnly = TAG_PATTERN.matcher(tag).matches();
        if (!lettersAndDigitsOnly) {
            throw new BusinessException("topic.tag-invalid");
        }
    }

    private void validateAccess(TopicInitializeRequest topicInitializeRequest, String currentAccountId) {
        workspaceValidator.validateHasAccess(currentAccountId, topicInitializeRequest.getWorkspaceId());
        projectAccessValidator.validateProjectAccess(currentAccountId, topicInitializeRequest.getProjectId());
    }

    private TopicDto retrieveTopicAndValidateAccess(String topicId, String currentAccountId) {
        TopicDto topicDto = topicRetrieveService.retrieve(topicId);
        validateAccess(topicDto, currentAccountId);
        return topicDto;
    }

    private void validateAccess(TopicDto topicDto, String currentAccountId) {
        workspaceValidator.validateHasAccess(currentAccountId, topicDto.getWorkspaceId());
        projectAccessValidator.validateProjectAccess(currentAccountId, topicDto.getProjectId());
    }
}
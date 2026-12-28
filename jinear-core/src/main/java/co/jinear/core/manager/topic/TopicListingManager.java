package co.jinear.core.manager.topic;

import co.jinear.core.model.dto.PageDto;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.topic.TopicDto;
import co.jinear.core.model.request.topic.RetrieveTopicListRequest;
import co.jinear.core.model.response.topic.TopicListingResponse;
import co.jinear.core.model.response.topic.TopicSearchResponse;
import co.jinear.core.model.response.topic.TopicsGroupedByProjectIdResponse;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.project.ProjectRetrieveService;
import co.jinear.core.service.project.member.ProjectMemberRetrieveService;
import co.jinear.core.service.topic.TopicRetrieveService;
import co.jinear.core.validator.project.ProjectAccessValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Slf4j
@RequiredArgsConstructor
@Service
public class TopicListingManager {

    private final TopicRetrieveService topicRetrieveService;
    private final SessionInfoService sessionInfoService;
    private final ProjectAccessValidator projectAccessValidator;
    private final ProjectRetrieveService projectRetrieveService;
    private final WorkspaceValidator workspaceValidator;
    private final ProjectMemberRetrieveService projectMemberRetrieveService;

    public TopicListingResponse retrieveProjectTopics(String projectId, Integer page) {
        String currentAccountId = sessionInfoService.currentAccountId();
        projectAccessValidator.validateProjectAccess(currentAccountId, projectId);
        log.info("Retrieve project topics has started. accountId: {}", currentAccountId);
        Page<TopicDto> topicDtoPage = topicRetrieveService.retrieveProjectTopics(projectId, page);
        return mapResponse(topicDtoPage);
    }

    public TopicSearchResponse retrieveProjectExactTopics(String projectId, RetrieveTopicListRequest retrieveTopicListRequest) {
        String currentAccountId = sessionInfoService.currentAccountId();
        projectAccessValidator.validateProjectAccess(currentAccountId, projectId);
        log.info("Retrieve exact project topics has started. accountId: {}", currentAccountId);
        List<TopicDto> topicDtoList = topicRetrieveService.retrieveProjectTopics(projectId, retrieveTopicListRequest.getTopicIds());
        return mapResponse(topicDtoList);
    }

    public TopicSearchResponse searchProjectTopics(String projectId, String nameOrTag) {
        String currentAccountId = sessionInfoService.currentAccountId();
        ProjectDto projectDto = projectRetrieveService.retrieveProject(projectId);
        projectAccessValidator.validateProjectAccess(currentAccountId, projectDto);
        log.info("Search project topics has started. accountId: {}", currentAccountId);
        List<TopicDto> topicDtoList = topicRetrieveService.searchProjectTopics(projectDto.getWorkspaceId(), projectId, nameOrTag);
        return mapResponse(topicDtoList);
    }

    public TopicsGroupedByProjectIdResponse retrieveTopicsOfAccountActiveProjectsInWorkspaceGroupedByProjectId(String workspaceId) {
        String currentAccountId = sessionInfoService.currentAccountId();
        workspaceValidator.validateHasAccess(currentAccountId, workspaceId);
        log.info("Retrieve topics of account active projects in workspace grouped by project id has started. accountId: {}, workspaceId: {}", currentAccountId, workspaceId);
        List<String> activeProjectIdsOfAccount = projectMemberRetrieveService.retrieveAllProjectIdsOfAnAccountInActiveProjects(currentAccountId, workspaceId);
        Map<String, List<TopicDto>> topicDtoListGroupedByProjectId = topicRetrieveService.retrieveTopicsOfProjectsGroupedByProjectId(workspaceId, activeProjectIdsOfAccount);
        return mapResponse(topicDtoListGroupedByProjectId);
    }

    public TopicListingResponse mapResponse(Page<TopicDto> topicDtoPage) {
        TopicListingResponse topicListingResponse = new TopicListingResponse();
        topicListingResponse.setTopicDtoPage(new PageDto<>(topicDtoPage));
        return topicListingResponse;
    }

    public TopicSearchResponse mapResponse(List<TopicDto> topicDtoList) {
        TopicSearchResponse response = new TopicSearchResponse();
        response.setTopicDtoList(topicDtoList);
        return response;
    }

    public TopicsGroupedByProjectIdResponse mapResponse(Map<String, List<TopicDto>> topicDtoListGroupedByProjectId) {
        TopicsGroupedByProjectIdResponse response = new TopicsGroupedByProjectIdResponse();
        response.setTopicDtoListGroupedByProjectId(topicDtoListGroupedByProjectId);
        return response;
    }
}

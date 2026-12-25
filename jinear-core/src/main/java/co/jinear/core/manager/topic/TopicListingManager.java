package co.jinear.core.manager.topic;

import co.jinear.core.model.dto.PageDto;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.dto.topic.TopicDto;
import co.jinear.core.model.request.topic.RetrieveTopicListRequest;
import co.jinear.core.model.response.topic.TopicListingResponse;
import co.jinear.core.model.response.topic.TopicSearchResponse;
import co.jinear.core.model.response.topic.TopicsGroupedByTeamIdResponse;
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

    public TopicListingResponse retrieveProjectTopics(String teamId, Integer page) {
        String currentAccountId = sessionInfoService.currentAccountId();
        projectAccessValidator.validateProjectAccess(currentAccountId, teamId);
        log.info("Retrieve project topics has started. accountId: {}", currentAccountId);
        Page<TopicDto> topicDtoPage = topicRetrieveService.retrieveProjectTopics(teamId, page);
        return mapResponse(topicDtoPage);
    }

    public TopicSearchResponse retrieveProjectExactTopics(String teamId, RetrieveTopicListRequest retrieveTopicListRequest) {
        String currentAccountId = sessionInfoService.currentAccountId();
        projectAccessValidator.validateProjectAccess(currentAccountId, teamId);
        log.info("Retrieve exact project topics has started. accountId: {}", currentAccountId);
        List<TopicDto> topicDtoList = topicRetrieveService.retrieveProjectTopics(teamId, retrieveTopicListRequest.getTopicIds());
        return mapResponse(topicDtoList);
    }

    public TopicSearchResponse searchProjectTopics(String teamId, String nameOrTag) {
        String currentAccountId = sessionInfoService.currentAccountId();
        TeamDto teamDto = projectRetrieveService.retrieveProject(teamId);
        projectAccessValidator.validateProjectAccess(currentAccountId, teamDto);
        log.info("Search project topics has started. accountId: {}", currentAccountId);
        List<TopicDto> topicDtoList = topicRetrieveService.searchProjectTopics(teamDto.getWorkspaceId(), teamId, nameOrTag);
        return mapResponse(topicDtoList);
    }

    public TopicsGroupedByTeamIdResponse retrieveTopicsOfAccountActiveProjectsInWorkspaceGroupedByProjectId(String workspaceId) {
        String currentAccountId = sessionInfoService.currentAccountId();
        workspaceValidator.validateHasAccess(currentAccountId, workspaceId);
        log.info("Retrieve topics of account active projects in workspace grouped by project id has started. accountId: {}, workspaceId: {}", currentAccountId, workspaceId);
        List<String> activeTeamIdsOfAccount = projectMemberRetrieveService.retrieveAllProjectIdsOfAnAccountInActiveProjects(currentAccountId, workspaceId);
        Map<String, List<TopicDto>> topicDtoListGroupedByTeamId = topicRetrieveService.retrieveTopicsOfProjectsGroupedByProjectId(workspaceId, activeTeamIdsOfAccount);
        return mapResponse(topicDtoListGroupedByTeamId);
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

    public TopicsGroupedByTeamIdResponse mapResponse(Map<String, List<TopicDto>> topicDtoListGroupedByTeamId) {
        TopicsGroupedByTeamIdResponse response = new TopicsGroupedByTeamIdResponse();
        response.setTopicDtoListGroupedByTeamId(topicDtoListGroupedByTeamId);
        return response;
    }
}

package co.jinear.core.manager.topic;

import co.jinear.core.model.dto.PageDto;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.dto.topic.TopicDto;
import co.jinear.core.model.request.topic.RetrieveTopicListRequest;
import co.jinear.core.model.response.topic.TopicListingResponse;
import co.jinear.core.model.response.topic.TopicSearchResponse;
import co.jinear.core.model.response.topic.TopicsGroupedByTeamIdResponse;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.team.TeamRetrieveService;
import co.jinear.core.service.team.member.TeamMemberRetrieveService;
import co.jinear.core.service.topic.TopicRetrieveService;
import co.jinear.core.validator.team.TeamAccessValidator;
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
    private final TeamAccessValidator teamAccessValidator;
    private final TeamRetrieveService teamRetrieveService;
    private final WorkspaceValidator workspaceValidator;
    private final TeamMemberRetrieveService teamMemberRetrieveService;

    public TopicListingResponse retrieveTeamTopics(String teamId, Integer page) {
        String currentAccountId = sessionInfoService.currentAccountId();
        teamAccessValidator.validateTeamAccess(currentAccountId, teamId);
        log.info("Retrieve team topics has started. accountId: {}", currentAccountId);
        Page<TopicDto> topicDtoPage = topicRetrieveService.retrieveTeamTopics(teamId, page);
        return mapResponse(topicDtoPage);
    }

    public TopicSearchResponse retrieveTeamExactTopics(String teamId, RetrieveTopicListRequest retrieveTopicListRequest) {
        String currentAccountId = sessionInfoService.currentAccountId();
        teamAccessValidator.validateTeamAccess(currentAccountId, teamId);
        log.info("Retrieve exact team topics has started. accountId: {}", currentAccountId);
        List<TopicDto> topicDtoList = topicRetrieveService.retrieveTeamTopics(teamId, retrieveTopicListRequest.getTopicIds());
        return mapResponse(topicDtoList);
    }

    public TopicSearchResponse searchTeamTopics(String teamId, String nameOrTag) {
        String currentAccountId = sessionInfoService.currentAccountId();
        TeamDto teamDto = teamRetrieveService.retrieveTeam(teamId);
        teamAccessValidator.validateTeamAccess(currentAccountId, teamDto);
        log.info("Search team topics has started. accountId: {}", currentAccountId);
        List<TopicDto> topicDtoList = topicRetrieveService.searchTeamTopics(teamDto.getWorkspaceId(), teamId, nameOrTag);
        return mapResponse(topicDtoList);
    }

    public TopicsGroupedByTeamIdResponse retrieveTopicsOfAccountActiveTeamsInWorkspaceGroupedByTeamId(String workspaceId) {
        String currentAccountId = sessionInfoService.currentAccountId();
        workspaceValidator.validateHasAccess(currentAccountId, workspaceId);
        log.info("Retrieve topics of account active teams in workspace grouped by team id has started. accountId: {}, workspaceId: {}", currentAccountId, workspaceId);
        List<String> activeTeamIdsOfAccount = teamMemberRetrieveService.retrieveAllTeamIdsOfAnAccountInActiveTeams(currentAccountId, workspaceId);
        Map<String, List<TopicDto>> topicDtoListGroupedByTeamId = topicRetrieveService.retrieveTopicsOfTeamsGroupedByTeamId(workspaceId, activeTeamIdsOfAccount);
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

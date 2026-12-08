package co.jinear.core.manager.topic;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.team.TeamDto;
import co.jinear.core.model.dto.topic.TopicDto;
import co.jinear.core.model.request.topic.RetrieveTopicListRequest;
import co.jinear.core.model.response.topic.TopicListingResponse;
import co.jinear.core.model.response.topic.TopicSearchResponse;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.team.TeamRetrieveService;
import co.jinear.core.service.topic.TopicRetrieveService;
import co.jinear.core.validator.team.TeamAccessValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TopicListingManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String TEAM_ID = "team-1";

    @Mock
    private TopicRetrieveService topicRetrieveService;
    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private TeamAccessValidator teamAccessValidator;
    @Mock
    private TeamRetrieveService teamRetrieveService;

    private TopicListingManager topicListingManager;

    @BeforeEach
    void setUp() {
        topicListingManager = new TopicListingManager(
                topicRetrieveService,
                sessionInfoService,
                teamAccessValidator,
                teamRetrieveService
        );
    }

    @Test
    void should_retrieve_team_topic_page_after_team_access_is_validated() {
        TopicDto topicDto = new TopicDto();
        topicDto.setTopicId("topic-1");
        Page<TopicDto> topicDtoPage = new PageImpl<>(List.of(topicDto));
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(topicRetrieveService.retrieveTeamTopics(TEAM_ID, 0)).thenReturn(topicDtoPage);

        TopicListingResponse response = topicListingManager.retrieveTeamTopics(TEAM_ID, 0);

        assertThat(response.getTopicDtoPage().getContent()).containsExactly(topicDto);
        InOrder inOrder = Mockito.inOrder(sessionInfoService, teamAccessValidator, topicRetrieveService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(teamAccessValidator).validateTeamAccess(ACCOUNT_ID, TEAM_ID);
        inOrder.verify(topicRetrieveService).retrieveTeamTopics(TEAM_ID, 0);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_throw_exception_when_account_has_no_team_access() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new NoAccessException()).when(teamAccessValidator).validateTeamAccess(ACCOUNT_ID, TEAM_ID);

        assertThatThrownBy(() -> topicListingManager.retrieveTeamTopics(TEAM_ID, 0))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(topicRetrieveService);
    }

    @Test
    void should_retrieve_exact_team_topics_by_given_ids() {
        RetrieveTopicListRequest request = new RetrieveTopicListRequest();
        request.setTopicIds(List.of("topic-1", "topic-2"));
        TopicDto firstTopicDto = new TopicDto();
        TopicDto secondTopicDto = new TopicDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(topicRetrieveService.retrieveTeamTopics(TEAM_ID, List.of("topic-1", "topic-2"))).thenReturn(List.of(firstTopicDto, secondTopicDto));

        TopicSearchResponse response = topicListingManager.retrieveTeamExactTopics(TEAM_ID, request);

        assertThat(response.getTopicDtoList()).containsExactly(firstTopicDto, secondTopicDto);
        InOrder inOrder = Mockito.inOrder(sessionInfoService, teamAccessValidator, topicRetrieveService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(teamAccessValidator).validateTeamAccess(ACCOUNT_ID, TEAM_ID);
        inOrder.verify(topicRetrieveService).retrieveTeamTopics(TEAM_ID, List.of("topic-1", "topic-2"));
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_search_team_topics_within_the_workspace_of_the_team() {
        TeamDto teamDto = new TeamDto();
        teamDto.setTeamId(TEAM_ID);
        teamDto.setWorkspaceId(WORKSPACE_ID);
        TopicDto topicDto = new TopicDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(teamRetrieveService.retrieveTeam(TEAM_ID)).thenReturn(teamDto);
        when(topicRetrieveService.searchTeamTopics(WORKSPACE_ID, TEAM_ID, "back")).thenReturn(List.of(topicDto));

        TopicSearchResponse response = topicListingManager.searchTeamTopics(TEAM_ID, "back");

        assertThat(response.getTopicDtoList()).containsExactly(topicDto);
        InOrder inOrder = Mockito.inOrder(sessionInfoService, teamRetrieveService, teamAccessValidator, topicRetrieveService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(teamRetrieveService).retrieveTeam(TEAM_ID);
        inOrder.verify(teamAccessValidator).validateTeamAccess(ACCOUNT_ID, teamDto);
        inOrder.verify(topicRetrieveService).searchTeamTopics(WORKSPACE_ID, TEAM_ID, "back");
        inOrder.verifyNoMoreInteractions();
    }
}

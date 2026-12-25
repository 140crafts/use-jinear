package co.jinear.core.manager.topic;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TopicListingManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String TEAM_ID = "team-1";
    private static final String OTHER_TEAM_ID = "team-2";

    @Mock
    private TopicRetrieveService topicRetrieveService;
    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private ProjectAccessValidator projectAccessValidator;
    @Mock
    private ProjectRetrieveService projectRetrieveService;
    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private ProjectMemberRetrieveService projectMemberRetrieveService;

    private TopicListingManager topicListingManager;

    @BeforeEach
    void setUp() {
        topicListingManager = new TopicListingManager(
                topicRetrieveService,
                sessionInfoService,
                projectAccessValidator,
                projectRetrieveService,
                workspaceValidator,
                projectMemberRetrieveService
        );
    }

    @Test
    void should_retrieve_team_topic_page_after_team_access_is_validated() {
        TopicDto topicDto = new TopicDto();
        topicDto.setTopicId("topic-1");
        Page<TopicDto> topicDtoPage = new PageImpl<>(List.of(topicDto));
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(topicRetrieveService.retrieveProjectTopics(TEAM_ID, 0)).thenReturn(topicDtoPage);

        TopicListingResponse response = topicListingManager.retrieveProjectTopics(TEAM_ID, 0);

        assertThat(response.getTopicDtoPage().getContent()).containsExactly(topicDto);
        InOrder inOrder = Mockito.inOrder(sessionInfoService, projectAccessValidator, topicRetrieveService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(projectAccessValidator).validateProjectAccess(ACCOUNT_ID, TEAM_ID);
        inOrder.verify(topicRetrieveService).retrieveProjectTopics(TEAM_ID, 0);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_throw_exception_when_account_has_no_team_access() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new NoAccessException()).when(projectAccessValidator).validateProjectAccess(ACCOUNT_ID, TEAM_ID);

        assertThatThrownBy(() -> topicListingManager.retrieveProjectTopics(TEAM_ID, 0))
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
        when(topicRetrieveService.retrieveProjectTopics(TEAM_ID, List.of("topic-1", "topic-2"))).thenReturn(List.of(firstTopicDto, secondTopicDto));

        TopicSearchResponse response = topicListingManager.retrieveProjectExactTopics(TEAM_ID, request);

        assertThat(response.getTopicDtoList()).containsExactly(firstTopicDto, secondTopicDto);
        InOrder inOrder = Mockito.inOrder(sessionInfoService, projectAccessValidator, topicRetrieveService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(projectAccessValidator).validateProjectAccess(ACCOUNT_ID, TEAM_ID);
        inOrder.verify(topicRetrieveService).retrieveProjectTopics(TEAM_ID, List.of("topic-1", "topic-2"));
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_search_team_topics_within_the_workspace_of_the_team() {
        TeamDto teamDto = new TeamDto();
        teamDto.setTeamId(TEAM_ID);
        teamDto.setWorkspaceId(WORKSPACE_ID);
        TopicDto topicDto = new TopicDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(projectRetrieveService.retrieveProject(TEAM_ID)).thenReturn(teamDto);
        when(topicRetrieveService.searchProjectTopics(WORKSPACE_ID, TEAM_ID, "back")).thenReturn(List.of(topicDto));

        TopicSearchResponse response = topicListingManager.searchProjectTopics(TEAM_ID, "back");

        assertThat(response.getTopicDtoList()).containsExactly(topicDto);
        InOrder inOrder = Mockito.inOrder(sessionInfoService, projectRetrieveService, projectAccessValidator, topicRetrieveService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(projectRetrieveService).retrieveProject(TEAM_ID);
        inOrder.verify(projectAccessValidator).validateProjectAccess(ACCOUNT_ID, teamDto);
        inOrder.verify(topicRetrieveService).searchProjectTopics(WORKSPACE_ID, TEAM_ID, "back");
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_retrieve_topics_of_account_active_teams_grouped_by_team_id_after_workspace_access_is_validated() {
        List<String> activeTeamIdsOfAccount = List.of(TEAM_ID, OTHER_TEAM_ID);
        TopicDto topicDtoOfTeam = new TopicDto();
        TopicDto topicDtoOfOtherTeam = new TopicDto();
        Map<String, List<TopicDto>> topicDtoListGroupedByTeamId = Map.of(
                TEAM_ID, List.of(topicDtoOfTeam),
                OTHER_TEAM_ID, List.of(topicDtoOfOtherTeam)
        );
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(projectMemberRetrieveService.retrieveAllProjectIdsOfAnAccountInActiveProjects(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(activeTeamIdsOfAccount);
        when(topicRetrieveService.retrieveTopicsOfProjectsGroupedByProjectId(WORKSPACE_ID, activeTeamIdsOfAccount)).thenReturn(topicDtoListGroupedByTeamId);

        TopicsGroupedByTeamIdResponse response = topicListingManager.retrieveTopicsOfAccountActiveProjectsInWorkspaceGroupedByProjectId(WORKSPACE_ID);

        assertThat(response.getTopicDtoListGroupedByTeamId()).isSameAs(topicDtoListGroupedByTeamId);
        InOrder inOrder = Mockito.inOrder(sessionInfoService, workspaceValidator, projectMemberRetrieveService, topicRetrieveService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(projectMemberRetrieveService).retrieveAllProjectIdsOfAnAccountInActiveProjects(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(topicRetrieveService).retrieveTopicsOfProjectsGroupedByProjectId(WORKSPACE_ID, activeTeamIdsOfAccount);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_throw_exception_when_account_is_not_a_workspace_member_while_retrieving_topics_of_account_active_teams() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new BusinessException("workspace.not-a-member")).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> topicListingManager.retrieveTopicsOfAccountActiveProjectsInWorkspaceGroupedByProjectId(WORKSPACE_ID))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(projectMemberRetrieveService, topicRetrieveService);
    }
}

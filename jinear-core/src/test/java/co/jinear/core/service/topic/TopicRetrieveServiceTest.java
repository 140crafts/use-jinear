package co.jinear.core.service.topic;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.topic.TopicDtoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.topic.TopicDto;
import co.jinear.core.model.entity.topic.Topic;
import co.jinear.core.repository.TopicRepository;
import co.jinear.core.repository.TopicSearchRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

class TopicRetrieveServiceTest extends BaseTest {

    private static final String TOPIC_ID = "topic-1";
    private static final String TEAM_ID = "team-1";
    private static final String OTHER_TEAM_ID = "team-2";
    private static final String WORKSPACE_ID = "workspace-1";

    @Mock
    private TopicRepository topicRepository;
    @Mock
    private TopicDtoConverter topicDtoConverter;
    @Mock
    private TopicSearchRepository topicSearchRepository;

    private TopicRetrieveService topicRetrieveService;

    @BeforeEach
    void setUp() {
        topicRetrieveService = new TopicRetrieveService(
                topicRepository,
                topicDtoConverter,
                topicSearchRepository
        );
    }

    @Test
    void should_retrieve_topic_when_it_is_not_deleted() {
        Topic topic = new Topic();
        TopicDto topicDto = new TopicDto();
        when(topicRepository.findByTopicIdAndPassiveIdIsNull(TOPIC_ID)).thenReturn(Optional.of(topic));
        when(topicDtoConverter.map(topic)).thenReturn(topicDto);

        TopicDto retrieved = topicRetrieveService.retrieve(TOPIC_ID);

        assertThat(retrieved).isSameAs(topicDto);
    }

    @Test
    void should_throw_not_found_when_topic_does_not_exist() {
        when(topicRepository.findByTopicIdAndPassiveIdIsNull(TOPIC_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> topicRetrieveService.retrieve(TOPIC_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_return_empty_optional_when_topic_does_not_exist() {
        when(topicRepository.findByTopicIdAndPassiveIdIsNull(TOPIC_ID)).thenReturn(Optional.empty());

        Optional<TopicDto> retrieved = topicRetrieveService.retrieveOptional(TOPIC_ID);

        assertThat(retrieved).isEmpty();
    }

    @Test
    void should_retrieve_topic_by_tag_within_team_and_workspace() {
        Topic topic = new Topic();
        TopicDto topicDto = new TopicDto();
        when(topicRepository.findByTeamIdAndWorkspaceIdAndTagAndPassiveIdIsNull(TEAM_ID, WORKSPACE_ID, "be")).thenReturn(Optional.of(topic));
        when(topicDtoConverter.map(topic)).thenReturn(topicDto);

        TopicDto retrieved = topicRetrieveService.retrieveByTag(TEAM_ID, WORKSPACE_ID, "be");

        assertThat(retrieved).isSameAs(topicDto);
    }

    @Test
    void should_retrieve_team_topic_page_with_page_size_of_two_hundred_fifty() {
        Topic topic = new Topic();
        TopicDto topicDto = new TopicDto();
        Page<Topic> topicPage = new PageImpl<>(List.of(topic));
        when(topicRepository.findAllByTeamIdAndPassiveIdIsNullOrderByCreatedDateDesc(TEAM_ID, PageRequest.of(2, 250))).thenReturn(topicPage);
        when(topicDtoConverter.map(topic)).thenReturn(topicDto);

        Page<TopicDto> retrieved = topicRetrieveService.retrieveProjectTopics(TEAM_ID, 2);

        assertThat(retrieved.getContent()).containsExactly(topicDto);
    }

    @Test
    void should_retrieve_topics_of_teams_grouped_by_team_id_keeping_newest_first_order() {
        Topic newestTopicOfTeam = new Topic();
        Topic topicOfOtherTeam = new Topic();
        Topic oldestTopicOfTeam = new Topic();
        TopicDto newestTopicDtoOfTeam = buildTopicDtoOfTeam(TEAM_ID);
        TopicDto topicDtoOfOtherTeam = buildTopicDtoOfTeam(OTHER_TEAM_ID);
        TopicDto oldestTopicDtoOfTeam = buildTopicDtoOfTeam(TEAM_ID);
        List<String> teamIds = List.of(TEAM_ID, OTHER_TEAM_ID);
        List<Topic> topicsNewestFirst = List.of(newestTopicOfTeam, topicOfOtherTeam, oldestTopicOfTeam);
        when(topicRepository.findAllByWorkspaceIdAndTeamIdIsInAndPassiveIdIsNullOrderByCreatedDateDesc(WORKSPACE_ID, teamIds)).thenReturn(topicsNewestFirst);
        when(topicDtoConverter.map(newestTopicOfTeam)).thenReturn(newestTopicDtoOfTeam);
        when(topicDtoConverter.map(topicOfOtherTeam)).thenReturn(topicDtoOfOtherTeam);
        when(topicDtoConverter.map(oldestTopicOfTeam)).thenReturn(oldestTopicDtoOfTeam);

        Map<String, List<TopicDto>> topicDtoListGroupedByTeamId = topicRetrieveService.retrieveTopicsOfProjectsGroupedByProjectId(WORKSPACE_ID, teamIds);

        assertThat(topicDtoListGroupedByTeamId).containsOnlyKeys(TEAM_ID, OTHER_TEAM_ID);
        assertThat(topicDtoListGroupedByTeamId.get(TEAM_ID)).containsExactly(newestTopicDtoOfTeam, oldestTopicDtoOfTeam);
        assertThat(topicDtoListGroupedByTeamId.get(OTHER_TEAM_ID)).containsExactly(topicDtoOfOtherTeam);
    }

    @Test
    void should_give_empty_topic_list_to_team_without_topics() {
        Topic topicOfTeam = new Topic();
        TopicDto topicDtoOfTeam = buildTopicDtoOfTeam(TEAM_ID);
        List<String> teamIds = List.of(TEAM_ID, OTHER_TEAM_ID);
        when(topicRepository.findAllByWorkspaceIdAndTeamIdIsInAndPassiveIdIsNullOrderByCreatedDateDesc(WORKSPACE_ID, teamIds)).thenReturn(List.of(topicOfTeam));
        when(topicDtoConverter.map(topicOfTeam)).thenReturn(topicDtoOfTeam);

        Map<String, List<TopicDto>> topicDtoListGroupedByTeamId = topicRetrieveService.retrieveTopicsOfProjectsGroupedByProjectId(WORKSPACE_ID, teamIds);

        assertThat(topicDtoListGroupedByTeamId).containsOnlyKeys(TEAM_ID, OTHER_TEAM_ID);
        assertThat(topicDtoListGroupedByTeamId.get(TEAM_ID)).containsExactly(topicDtoOfTeam);
        assertThat(topicDtoListGroupedByTeamId.get(OTHER_TEAM_ID)).isEmpty();
    }

    @Test
    void should_retrieve_empty_map_when_team_list_is_empty() {
        List<String> teamIds = List.of();
        when(topicRepository.findAllByWorkspaceIdAndTeamIdIsInAndPassiveIdIsNullOrderByCreatedDateDesc(WORKSPACE_ID, teamIds)).thenReturn(List.of());

        Map<String, List<TopicDto>> topicDtoListGroupedByTeamId = topicRetrieveService.retrieveTopicsOfProjectsGroupedByProjectId(WORKSPACE_ID, teamIds);

        assertThat(topicDtoListGroupedByTeamId).isEmpty();
    }

    @Test
    void should_count_active_topics_of_team() {
        when(topicRepository.countAllByTeamIdAndPassiveIdIsNull(TEAM_ID)).thenReturn(3L);

        long activeTopicCount = topicRetrieveService.countActiveTopicsOfProject(TEAM_ID);

        assertThat(activeTopicCount).isEqualTo(3L);
    }

    @Test
    void should_throw_exception_when_tag_exists_in_workspace() {
        when(topicRepository.countAllByWorkspaceIdAndTagIgnoreCaseAndPassiveIdIsNull(WORKSPACE_ID, "be")).thenReturn(1L);

        assertThatThrownBy(() -> topicRetrieveService.validateTagNotExists(WORKSPACE_ID, "be"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("topic.init.tag-exists");
    }

    @Test
    void should_accept_tag_when_it_does_not_exist_in_workspace() {
        when(topicRepository.countAllByWorkspaceIdAndTagIgnoreCaseAndPassiveIdIsNull(WORKSPACE_ID, "be")).thenReturn(0L);

        topicRetrieveService.validateTagNotExists(WORKSPACE_ID, "be");
    }

    private TopicDto buildTopicDtoOfTeam(String teamId) {
        TopicDto topicDto = new TopicDto();
        topicDto.setTeamId(teamId);
        return topicDto;
    }
}

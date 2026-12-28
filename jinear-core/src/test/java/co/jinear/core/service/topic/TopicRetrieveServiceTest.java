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
    private static final String PROJECT_ID = "project-1";
    private static final String OTHER_PROJECT_ID = "project-2";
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
    void should_retrieve_topic_by_tag_within_project_and_workspace() {
        Topic topic = new Topic();
        TopicDto topicDto = new TopicDto();
        when(topicRepository.findByProjectIdAndWorkspaceIdAndTagAndPassiveIdIsNull(PROJECT_ID, WORKSPACE_ID, "be")).thenReturn(Optional.of(topic));
        when(topicDtoConverter.map(topic)).thenReturn(topicDto);

        TopicDto retrieved = topicRetrieveService.retrieveByTag(PROJECT_ID, WORKSPACE_ID, "be");

        assertThat(retrieved).isSameAs(topicDto);
    }

    @Test
    void should_retrieve_project_topic_page_with_page_size_of_two_hundred_fifty() {
        Topic topic = new Topic();
        TopicDto topicDto = new TopicDto();
        Page<Topic> topicPage = new PageImpl<>(List.of(topic));
        when(topicRepository.findAllByProjectIdAndPassiveIdIsNullOrderByCreatedDateDesc(PROJECT_ID, PageRequest.of(2, 250))).thenReturn(topicPage);
        when(topicDtoConverter.map(topic)).thenReturn(topicDto);

        Page<TopicDto> retrieved = topicRetrieveService.retrieveProjectTopics(PROJECT_ID, 2);

        assertThat(retrieved.getContent()).containsExactly(topicDto);
    }

    @Test
    void should_retrieve_topics_of_projects_grouped_by_project_id_keeping_newest_first_order() {
        Topic newestTopicOfProject = new Topic();
        Topic topicOfOtherProject = new Topic();
        Topic oldestTopicOfProject = new Topic();
        TopicDto newestTopicDtoOfProject = buildTopicDtoOfProject(PROJECT_ID);
        TopicDto topicDtoOfOtherProject = buildTopicDtoOfProject(OTHER_PROJECT_ID);
        TopicDto oldestTopicDtoOfProject = buildTopicDtoOfProject(PROJECT_ID);
        List<String> projectIds = List.of(PROJECT_ID, OTHER_PROJECT_ID);
        List<Topic> topicsNewestFirst = List.of(newestTopicOfProject, topicOfOtherProject, oldestTopicOfProject);
        when(topicRepository.findAllByWorkspaceIdAndProjectIdIsInAndPassiveIdIsNullOrderByCreatedDateDesc(WORKSPACE_ID, projectIds)).thenReturn(topicsNewestFirst);
        when(topicDtoConverter.map(newestTopicOfProject)).thenReturn(newestTopicDtoOfProject);
        when(topicDtoConverter.map(topicOfOtherProject)).thenReturn(topicDtoOfOtherProject);
        when(topicDtoConverter.map(oldestTopicOfProject)).thenReturn(oldestTopicDtoOfProject);

        Map<String, List<TopicDto>> topicDtoListGroupedByProjectId = topicRetrieveService.retrieveTopicsOfProjectsGroupedByProjectId(WORKSPACE_ID, projectIds);

        assertThat(topicDtoListGroupedByProjectId).containsOnlyKeys(PROJECT_ID, OTHER_PROJECT_ID);
        assertThat(topicDtoListGroupedByProjectId.get(PROJECT_ID)).containsExactly(newestTopicDtoOfProject, oldestTopicDtoOfProject);
        assertThat(topicDtoListGroupedByProjectId.get(OTHER_PROJECT_ID)).containsExactly(topicDtoOfOtherProject);
    }

    @Test
    void should_give_empty_topic_list_to_project_without_topics() {
        Topic topicOfProject = new Topic();
        TopicDto topicDtoOfProject = buildTopicDtoOfProject(PROJECT_ID);
        List<String> projectIds = List.of(PROJECT_ID, OTHER_PROJECT_ID);
        when(topicRepository.findAllByWorkspaceIdAndProjectIdIsInAndPassiveIdIsNullOrderByCreatedDateDesc(WORKSPACE_ID, projectIds)).thenReturn(List.of(topicOfProject));
        when(topicDtoConverter.map(topicOfProject)).thenReturn(topicDtoOfProject);

        Map<String, List<TopicDto>> topicDtoListGroupedByProjectId = topicRetrieveService.retrieveTopicsOfProjectsGroupedByProjectId(WORKSPACE_ID, projectIds);

        assertThat(topicDtoListGroupedByProjectId).containsOnlyKeys(PROJECT_ID, OTHER_PROJECT_ID);
        assertThat(topicDtoListGroupedByProjectId.get(PROJECT_ID)).containsExactly(topicDtoOfProject);
        assertThat(topicDtoListGroupedByProjectId.get(OTHER_PROJECT_ID)).isEmpty();
    }

    @Test
    void should_retrieve_empty_map_when_project_list_is_empty() {
        List<String> projectIds = List.of();
        when(topicRepository.findAllByWorkspaceIdAndProjectIdIsInAndPassiveIdIsNullOrderByCreatedDateDesc(WORKSPACE_ID, projectIds)).thenReturn(List.of());

        Map<String, List<TopicDto>> topicDtoListGroupedByProjectId = topicRetrieveService.retrieveTopicsOfProjectsGroupedByProjectId(WORKSPACE_ID, projectIds);

        assertThat(topicDtoListGroupedByProjectId).isEmpty();
    }

    @Test
    void should_count_active_topics_of_project() {
        when(topicRepository.countAllByProjectIdAndPassiveIdIsNull(PROJECT_ID)).thenReturn(3L);

        long activeTopicCount = topicRetrieveService.countActiveTopicsOfProject(PROJECT_ID);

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

    private TopicDto buildTopicDtoOfProject(String projectId) {
        TopicDto topicDto = new TopicDto();
        topicDto.setProjectId(projectId);
        return topicDto;
    }
}

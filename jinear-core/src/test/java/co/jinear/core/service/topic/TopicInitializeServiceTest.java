package co.jinear.core.service.topic;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.topic.TopicDtoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.topic.TopicDto;
import co.jinear.core.model.entity.topic.Topic;
import co.jinear.core.model.vo.topic.TopicInitializeVo;
import co.jinear.core.repository.TopicRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TopicInitializeServiceTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PROJECT_ID = "project-1";
    private static final String OWNER_ID = "account-1";

    @Mock
    private TopicRepository topicRepository;
    @Mock
    private TopicRetrieveService topicRetrieveService;
    @Mock
    private TopicDtoConverter topicDtoConverter;

    private TopicInitializeService topicInitializeService;

    @BeforeEach
    void setUp() {
        topicInitializeService = new TopicInitializeService(topicRepository, topicRetrieveService, topicDtoConverter);
    }

    @Test
    void should_validate_upper_case_tag_and_save_strictly_normalized_tag() {
        TopicInitializeVo topicInitializeVo = buildInitializeVo("qa1");
        Topic savedTopic = new Topic();
        TopicDto topicDto = new TopicDto();
        when(topicRepository.save(any(Topic.class))).thenReturn(savedTopic);
        when(topicDtoConverter.map(savedTopic)).thenReturn(topicDto);

        TopicDto result = topicInitializeService.initializeTopic(topicInitializeVo);

        assertThat(result).isSameAs(topicDto);
        verify(topicRetrieveService).validateTagNotExists(WORKSPACE_ID, "QA1");
        ArgumentCaptor<Topic> topicCaptor = ArgumentCaptor.forClass(Topic.class);
        verify(topicRepository).save(topicCaptor.capture());
        Topic topic = topicCaptor.getValue();
        assertThat(topic.getOwnerId()).isEqualTo(OWNER_ID);
        assertThat(topic.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(topic.getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(topic.getColor()).isEqualTo("A1B2C3");
        assertThat(topic.getName()).isEqualTo("Quality");
        assertThat(topic.getTag()).isEqualTo("qa1");
        assertThat(topic.getTopicId()).isNull();
    }

    @Test
    void should_remove_accents_and_lower_case_tag_before_save() {
        TopicInitializeVo topicInitializeVo = buildInitializeVo("Çay");
        when(topicRepository.save(any(Topic.class))).thenReturn(new Topic());

        topicInitializeService.initializeTopic(topicInitializeVo);

        ArgumentCaptor<Topic> topicCaptor = ArgumentCaptor.forClass(Topic.class);
        verify(topicRepository).save(topicCaptor.capture());
        assertThat(topicCaptor.getValue().getTag()).isEqualTo("cay");
    }

    @Test
    void should_save_topic_when_project_has_one_topic_fewer_than_max() {
        TopicInitializeVo topicInitializeVo = buildInitializeVo("qa1");
        Topic savedTopic = new Topic();
        TopicDto topicDto = new TopicDto();
        when(topicRetrieveService.countActiveTopicsOfProject(PROJECT_ID)).thenReturn((long) TopicInitializeService.MAX_TOPIC_COUNT_OF_PROJECT - 1);
        when(topicRepository.save(any(Topic.class))).thenReturn(savedTopic);
        when(topicDtoConverter.map(savedTopic)).thenReturn(topicDto);

        TopicDto result = topicInitializeService.initializeTopic(topicInitializeVo);

        assertThat(result).isSameAs(topicDto);
    }

    @Test
    void should_not_save_when_project_has_max_topics() {
        TopicInitializeVo topicInitializeVo = buildInitializeVo("qa1");
        when(topicRetrieveService.countActiveTopicsOfProject(PROJECT_ID)).thenReturn((long) TopicInitializeService.MAX_TOPIC_COUNT_OF_PROJECT);

        assertThatThrownBy(() -> topicInitializeService.initializeTopic(topicInitializeVo))
                .isInstanceOf(BusinessException.class)
                .hasMessage("topic.init.max-count-exceeded");

        verify(topicRetrieveService, never()).validateTagNotExists(WORKSPACE_ID, "QA1");
        verifyNoInteractions(topicRepository, topicDtoConverter);
    }

    @Test
    void should_not_save_when_tag_exists_in_workspace() {
        TopicInitializeVo topicInitializeVo = buildInitializeVo("qa1");
        doThrow(new BusinessException("topic.init.tag-exists")).when(topicRetrieveService).validateTagNotExists(WORKSPACE_ID, "QA1");

        assertThatThrownBy(() -> topicInitializeService.initializeTopic(topicInitializeVo))
                .isInstanceOf(BusinessException.class)
                .hasMessage("topic.init.tag-exists");

        verifyNoInteractions(topicRepository, topicDtoConverter);
    }

    private TopicInitializeVo buildInitializeVo(String tag) {
        TopicInitializeVo topicInitializeVo = new TopicInitializeVo();
        topicInitializeVo.setOwnerId(OWNER_ID);
        topicInitializeVo.setWorkspaceId(WORKSPACE_ID);
        topicInitializeVo.setProjectId(PROJECT_ID);
        topicInitializeVo.setColor("A1B2C3");
        topicInitializeVo.setName("Quality");
        topicInitializeVo.setTag(tag);
        return topicInitializeVo;
    }
}

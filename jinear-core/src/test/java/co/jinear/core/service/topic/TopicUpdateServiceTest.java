package co.jinear.core.service.topic;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.topic.TopicDtoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.topic.TopicDto;
import co.jinear.core.model.entity.topic.Topic;
import co.jinear.core.model.vo.topic.TopicDeleteVo;
import co.jinear.core.model.vo.topic.TopicUpdateVo;
import co.jinear.core.repository.TopicRepository;
import co.jinear.core.service.passive.PassiveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TopicUpdateServiceTest extends BaseTest {

    private static final String TOPIC_ID = "topic-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String ACCOUNT_ID = "account-1";
    private static final String PASSIVE_ID = "passive-1";

    @Mock
    private TopicRetrieveService topicRetrieveService;
    @Mock
    private PassiveService passiveService;
    @Mock
    private TopicRepository topicRepository;
    @Mock
    private TopicDtoConverter topicDtoConverter;

    private TopicUpdateService topicUpdateService;

    private Topic topic;

    @BeforeEach
    void setUp() {
        topicUpdateService = new TopicUpdateService(topicRetrieveService, passiveService, topicRepository, topicDtoConverter);
        topic = new Topic();
        topic.setTopicId(TOPIC_ID);
        topic.setWorkspaceId(WORKSPACE_ID);
        topic.setColor("000000");
        topic.setName("Quality");
        topic.setTag("qa");
    }

    @Test
    void should_validate_changed_tag_and_save_all_new_values() {
        TopicUpdateVo topicUpdateVo = buildUpdateVo("FFFFFF", "Testing", "test");
        Topic savedTopic = new Topic();
        TopicDto topicDto = new TopicDto();
        when(topicRetrieveService.retrieveEntity(TOPIC_ID)).thenReturn(topic);
        when(topicRepository.save(topic)).thenReturn(savedTopic);
        when(topicDtoConverter.map(savedTopic)).thenReturn(topicDto);

        TopicDto result = topicUpdateService.updateTopic(topicUpdateVo);

        assertThat(result).isSameAs(topicDto);
        verify(topicRetrieveService).validateTagNotExists(WORKSPACE_ID, "test");
        assertThat(topic.getColor()).isEqualTo("FFFFFF");
        assertThat(topic.getName()).isEqualTo("Testing");
        assertThat(topic.getTag()).isEqualTo("test");
    }

    @Test
    void should_skip_tag_validation_when_tag_differs_only_in_case() {
        TopicUpdateVo topicUpdateVo = buildUpdateVo(null, null, "QA");
        when(topicRetrieveService.retrieveEntity(TOPIC_ID)).thenReturn(topic);
        when(topicRepository.save(topic)).thenReturn(topic);

        topicUpdateService.updateTopic(topicUpdateVo);

        verify(topicRetrieveService, never()).validateTagNotExists(anyString(), anyString());
        assertThat(topic.getTag()).isEqualTo("QA");
    }

    @Test
    void should_keep_old_values_for_missing_fields() {
        TopicUpdateVo topicUpdateVo = buildUpdateVo(null, null, null);
        when(topicRetrieveService.retrieveEntity(TOPIC_ID)).thenReturn(topic);
        when(topicRepository.save(topic)).thenReturn(topic);

        topicUpdateService.updateTopic(topicUpdateVo);

        verify(topicRetrieveService, never()).validateTagNotExists(anyString(), anyString());
        assertThat(topic.getColor()).isEqualTo("000000");
        assertThat(topic.getName()).isEqualTo("Quality");
        assertThat(topic.getTag()).isEqualTo("qa");
        verify(topicRepository).save(topic);
    }

    @Test
    void should_not_save_when_new_tag_exists_in_workspace() {
        TopicUpdateVo topicUpdateVo = buildUpdateVo(null, "Testing", "test");
        when(topicRetrieveService.retrieveEntity(TOPIC_ID)).thenReturn(topic);
        doThrow(new BusinessException("topic.init.tag-exists")).when(topicRetrieveService).validateTagNotExists(WORKSPACE_ID, "test");

        assertThatThrownBy(() -> topicUpdateService.updateTopic(topicUpdateVo))
                .isInstanceOf(BusinessException.class)
                .hasMessage("topic.init.tag-exists");

        assertThat(topic.getName()).isEqualTo("Quality");
        assertThat(topic.getTag()).isEqualTo("qa");
        verifyNoInteractions(topicRepository, topicDtoConverter);
    }

    @Test
    void should_passivize_topic_with_passive_of_responsible_account() {
        TopicDeleteVo topicDeleteVo = TopicDeleteVo.builder()
                .topicId(TOPIC_ID)
                .responsibleAccountId(ACCOUNT_ID)
                .build();
        when(topicRetrieveService.retrieveEntity(TOPIC_ID)).thenReturn(topic);
        when(passiveService.createUserActionPassive(ACCOUNT_ID)).thenReturn(PASSIVE_ID);

        topicUpdateService.deleteTopic(topicDeleteVo);

        assertThat(topic.getPassiveId()).isEqualTo(PASSIVE_ID);
        verify(topicRepository).save(topic);
    }

    private TopicUpdateVo buildUpdateVo(String color, String name, String tag) {
        TopicUpdateVo topicUpdateVo = new TopicUpdateVo();
        topicUpdateVo.setTopicId(TOPIC_ID);
        topicUpdateVo.setColor(color);
        topicUpdateVo.setName(name);
        topicUpdateVo.setTag(tag);
        return topicUpdateVo;
    }
}

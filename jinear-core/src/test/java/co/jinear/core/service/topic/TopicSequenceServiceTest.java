package co.jinear.core.service.topic;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.entity.task.TopicSequence;
import co.jinear.core.repository.TopicSequenceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TopicSequenceServiceTest extends BaseTest {

    private static final String TOPIC_ID = "topic-1";

    @Mock
    private TopicSequenceRepository topicSequenceRepository;

    private TopicSequenceService topicSequenceService;

    @BeforeEach
    void setUp() {
        topicSequenceService = new TopicSequenceService(topicSequenceRepository);
    }

    @Test
    void should_increment_existing_sequence_and_save_it() {
        TopicSequence topicSequence = new TopicSequence();
        topicSequence.setTopicId(TOPIC_ID);
        topicSequence.setSeq(7);
        when(topicSequenceRepository.findByTopicId(TOPIC_ID)).thenReturn(Optional.of(topicSequence));

        int nextSeq = topicSequenceService.incrementTopicSequence(TOPIC_ID);

        assertThat(nextSeq).isEqualTo(8);
        assertThat(topicSequence.getSeq()).isEqualTo(8);
        verify(topicSequenceRepository).saveAndFlush(topicSequence);
    }

    @Test
    void should_start_new_sequence_at_one_for_topic_without_sequence() {
        when(topicSequenceRepository.findByTopicId(TOPIC_ID)).thenReturn(Optional.empty());

        int nextSeq = topicSequenceService.incrementTopicSequence(TOPIC_ID);

        assertThat(nextSeq).isEqualTo(1);
        ArgumentCaptor<TopicSequence> sequenceCaptor = ArgumentCaptor.forClass(TopicSequence.class);
        verify(topicSequenceRepository).saveAndFlush(sequenceCaptor.capture());
        TopicSequence savedSequence = sequenceCaptor.getValue();
        assertThat(savedSequence.getTopicId()).isEqualTo(TOPIC_ID);
        assertThat(savedSequence.getSeq()).isEqualTo(1);
        assertThat(savedSequence.getTopicSeqId()).isNull();
    }
}

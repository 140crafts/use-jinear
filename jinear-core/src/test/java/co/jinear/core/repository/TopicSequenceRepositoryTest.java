package co.jinear.core.repository;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.task.TopicSequence;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.jdbc.Sql;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/topic_sequence_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/topic_sequence_repository_revert.sql")
class TopicSequenceRepositoryTest extends BaseJpaTest {

    @Autowired
    private TopicSequenceRepository topicSequenceRepository;

    @Test
    void should_find_sequence_by_topic_id() {
        Optional<TopicSequence> sequence = topicSequenceRepository.findByTopicId("jpa-seq-topic-1");

        assertThat(sequence).map(TopicSequence::getSeq).contains(7);
    }

    @Test
    void should_find_nothing_for_topic_without_sequence() {
        Optional<TopicSequence> sequence = topicSequenceRepository.findByTopicId("jpa-seq-topic-unknown");

        assertThat(sequence).isEmpty();
    }
}

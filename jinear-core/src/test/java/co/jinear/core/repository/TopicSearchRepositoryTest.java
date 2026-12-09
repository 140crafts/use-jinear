package co.jinear.core.repository;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.topic.Topic;
import co.jinear.core.repository.criteriabuilder.TopicSearchCriteriaBuilder;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Import({TopicSearchRepository.class, TopicSearchCriteriaBuilder.class})
@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/topic_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/topic_repository_revert.sql")
class TopicSearchRepositoryTest extends BaseJpaTest {

    private static final String WORKSPACE_ID = "jpa-workspace";
    private static final String TEAM_ID = "jpa-team";
    private static final String OTHER_TEAM_ID = "jpa-other-team";

    @Autowired
    private TopicSearchRepository topicSearchRepository;

    @Test
    void should_return_active_topics_of_the_workspace_newest_first() {
        List<Topic> topics = topicSearchRepository.filterBy(WORKSPACE_ID, null, null);

        assertThat(topics).extracting(Topic::getTopicId).containsExactly("jpa-topic-other-team", "jpa-topic-frontend", "jpa-topic-backend");
    }

    @Test
    void should_filter_by_team() {
        List<Topic> topics = topicSearchRepository.filterBy(WORKSPACE_ID, OTHER_TEAM_ID, null);

        assertThat(topics).extracting(Topic::getTopicId).containsExactly("jpa-topic-other-team");
    }

    @Test
    void should_filter_by_part_of_the_name_ignoring_case() {
        List<Topic> topics = topicSearchRepository.filterBy(WORKSPACE_ID, TEAM_ID, "ACK");

        assertThat(topics).extracting(Topic::getTopicId).containsExactly("jpa-topic-backend");
    }

    @Test
    void should_filter_by_part_of_the_tag_ignoring_case() {
        List<Topic> topics = topicSearchRepository.filterBy(WORKSPACE_ID, TEAM_ID, "FE");

        assertThat(topics).extracting(Topic::getTopicId).containsExactly("jpa-topic-frontend");
    }

    @Test
    void should_return_topic_when_only_the_tag_matches() {
        List<Topic> topics = topicSearchRepository.filterBy(WORKSPACE_ID, null, "ds");

        assertThat(topics).extracting(Topic::getTopicId).containsExactly("jpa-topic-other-team");
    }

    @Test
    void should_leave_out_deleted_topics() {
        List<Topic> topics = topicSearchRepository.filterBy(WORKSPACE_ID, TEAM_ID, "del");

        assertThat(topics).isEmpty();
    }

    @Test
    void should_return_no_topic_for_another_workspace() {
        List<Topic> topics = topicSearchRepository.filterBy("jpa-other-workspace", null, null);

        assertThat(topics).isEmpty();
    }
}

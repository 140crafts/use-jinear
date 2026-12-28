package co.jinear.core.repository;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.topic.Topic;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/topic_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/topic_repository_revert.sql")
class TopicRepositoryTest extends BaseJpaTest {

    @Autowired
    private TopicRepository topicRepository;

    @Test
    void should_count_tag_ignoring_case_and_deleted_topics() {
        Long upperCaseCount = topicRepository.countAllByWorkspaceIdAndTagIgnoreCaseAndPassiveIdIsNull("jpa-workspace", "BE");
        Long deletedCount = topicRepository.countAllByWorkspaceIdAndTagIgnoreCaseAndPassiveIdIsNull("jpa-workspace", "del");

        assertThat(upperCaseCount).isEqualTo(1L);
        assertThat(deletedCount).isZero();
    }

    @Test
    void should_count_active_topics_of_project_without_deleted_topics() {
        long projectTopicCount = topicRepository.countAllByProjectIdAndPassiveIdIsNull("jpa-project");
        long otherProjectTopicCount = topicRepository.countAllByProjectIdAndPassiveIdIsNull("jpa-other-project");

        assertThat(projectTopicCount).isEqualTo(2L);
        assertThat(otherProjectTopicCount).isEqualTo(1L);
    }

    @Test
    void should_not_find_deleted_topic_by_id() {
        Optional<Topic> deleted = topicRepository.findByTopicIdAndPassiveIdIsNull("jpa-topic-deleted");
        Optional<Topic> active = topicRepository.findByTopicIdAndPassiveIdIsNull("jpa-topic-backend");

        assertThat(deleted).isEmpty();
        assertThat(active).isPresent();
        assertThat(testEntityManager.find(Topic.class, "jpa-topic-deleted").getPassiveId()).isEqualTo("jpa-passive");
    }

    @Test
    void should_retrieve_project_topic_page_newest_first_without_deleted_topics() {
        Page<Topic> topicPage = topicRepository.findAllByProjectIdAndPassiveIdIsNullOrderByCreatedDateDesc("jpa-project", PageRequest.of(0, 10));

        assertThat(topicPage.getContent())
                .extracting(Topic::getTopicId)
                .containsExactly("jpa-topic-frontend", "jpa-topic-backend");
    }

    @Test
    void should_retrieve_only_requested_topics_of_the_project() {
        List<Topic> topics = topicRepository.findAllByProjectIdAndTopicIdIsInAndPassiveIdIsNullOrderByCreatedDateDesc(
                "jpa-project", List.of("jpa-topic-backend", "jpa-topic-other-project", "jpa-topic-deleted"));

        assertThat(topics)
                .extracting(Topic::getTopicId)
                .containsExactly("jpa-topic-backend");
    }

    @Test
    void should_retrieve_topics_of_given_projects_newest_first_without_deleted_topics() {
        List<Topic> topics = topicRepository.findAllByWorkspaceIdAndProjectIdIsInAndPassiveIdIsNullOrderByCreatedDateDesc(
                "jpa-workspace", List.of("jpa-project", "jpa-other-project"));

        assertThat(topics)
                .extracting(Topic::getTopicId)
                .containsExactly("jpa-topic-other-project", "jpa-topic-frontend", "jpa-topic-backend");
    }

    @Test
    void should_retrieve_only_topics_of_given_projects() {
        List<Topic> topics = topicRepository.findAllByWorkspaceIdAndProjectIdIsInAndPassiveIdIsNullOrderByCreatedDateDesc(
                "jpa-workspace", List.of("jpa-other-project"));

        assertThat(topics)
                .extracting(Topic::getTopicId)
                .containsExactly("jpa-topic-other-project");
    }

    @Test
    void should_retrieve_no_topics_of_given_projects_from_another_workspace() {
        List<Topic> topics = topicRepository.findAllByWorkspaceIdAndProjectIdIsInAndPassiveIdIsNullOrderByCreatedDateDesc(
                "jpa-another-workspace", List.of("jpa-project", "jpa-other-project"));

        assertThat(topics).isEmpty();
    }

    @Test
    void should_retrieve_no_topics_when_project_list_is_empty() {
        List<Topic> topics = topicRepository.findAllByWorkspaceIdAndProjectIdIsInAndPassiveIdIsNullOrderByCreatedDateDesc(
                "jpa-workspace", List.of());

        assertThat(topics).isEmpty();
    }
}

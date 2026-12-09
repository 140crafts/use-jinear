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
class TopicRepositoryFilterTest extends BaseJpaTest {

    private static final String WORKSPACE_ID = "jpa-workspace";
    private static final String TEAM_ID = "jpa-team";
    private static final String OWNER_ID = "jpa-account";

    @Autowired
    private TopicRepository topicRepository;

    @Test
    void should_find_active_topic_by_team_workspace_and_tag() {
        Optional<Topic> active = topicRepository.findByTeamIdAndWorkspaceIdAndTagAndPassiveIdIsNull(TEAM_ID, WORKSPACE_ID, "be");
        Optional<Topic> deleted = topicRepository.findByTeamIdAndWorkspaceIdAndTagAndPassiveIdIsNull(TEAM_ID, WORKSPACE_ID, "del");
        Optional<Topic> otherTeam = topicRepository.findByTeamIdAndWorkspaceIdAndTagAndPassiveIdIsNull(TEAM_ID, WORKSPACE_ID, "ds");

        assertThat(active).map(Topic::getTopicId).contains("jpa-topic-backend");
        assertThat(deleted).isEmpty();
        assertThat(otherTeam).isEmpty();
    }

    @Test
    void should_search_owner_topics_by_name_part_oldest_first_without_deleted_topics() {
        Page<Topic> page = topicRepository.findAllByNameContainingAndOwnerIdAndPassiveIdIsNullOrderByCreatedDateAsc("end", OWNER_ID, PageRequest.of(0, 10));

        assertThat(page.getContent()).extracting(Topic::getTopicId).containsExactly("jpa-topic-backend", "jpa-topic-frontend");
    }

    @Test
    void should_search_team_topics_by_name_part_oldest_first_without_deleted_topics() {
        Page<Topic> page = topicRepository.findAllByNameContainingAndTeamIdAndPassiveIdIsNullOrderByCreatedDateAsc("e", TEAM_ID, PageRequest.of(0, 10));
        Page<Topic> noMatch = topicRepository.findAllByNameContainingAndTeamIdAndPassiveIdIsNullOrderByCreatedDateAsc("zzz", TEAM_ID, PageRequest.of(0, 10));

        assertThat(page.getContent()).extracting(Topic::getTopicId).containsExactly("jpa-topic-backend", "jpa-topic-frontend");
        assertThat(noMatch.getContent()).isEmpty();
    }

    @Test
    void should_list_active_team_topics_oldest_first() {
        List<Topic> topics = topicRepository.findAllByTeamIdAndPassiveIdIsNullOrderByCreatedDateAsc(TEAM_ID);

        assertThat(topics).extracting(Topic::getTopicId).containsExactly("jpa-topic-backend", "jpa-topic-frontend");
    }
}

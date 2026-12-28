package co.jinear.core.converter.topic;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.topic.TopicDto;
import co.jinear.core.model.entity.topic.Topic;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;

class TopicDtoConverterTest extends BaseTest {

    private static final String TOPIC_ID = "topic-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PROJECT_ID = "project-1";
    private static final String OWNER_ID = "account-1";
    private static final String COLOR = "1C7ED6";
    private static final String NAME = "Backend";
    private static final String TAG = "be";
    private static final String PASSIVE_ID = "passive-1";

    private final TopicDtoConverter converter = Mappers.getMapper(TopicDtoConverter.class);

    @Test
    void should_map() {
        Date createdDate = new Date(1_000L);
        Date lastUpdatedDate = new Date(2_000L);
        Topic topic = new Topic();
        topic.setTopicId(TOPIC_ID);
        topic.setWorkspaceId(WORKSPACE_ID);
        topic.setProjectId(PROJECT_ID);
        topic.setOwnerId(OWNER_ID);
        topic.setColor(COLOR);
        topic.setName(NAME);
        topic.setTag(TAG);
        topic.setCreatedDate(createdDate);
        topic.setLastUpdatedDate(lastUpdatedDate);
        topic.setPassiveId(PASSIVE_ID);

        TopicDto result = converter.map(topic);

        assertThat(result.getTopicId()).isEqualTo(TOPIC_ID);
        assertThat(result.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(result.getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(result.getOwnerId()).isEqualTo(OWNER_ID);
        assertThat(result.getColor()).isEqualTo(COLOR);
        assertThat(result.getName()).isEqualTo(NAME);
        assertThat(result.getTag()).isEqualTo(TAG);
        assertThat(result.getCreatedDate()).isEqualTo(createdDate);
        assertThat(result.getLastUpdatedDate()).isEqualTo(lastUpdatedDate);
        assertThat(result.getPassiveId()).isEqualTo(PASSIVE_ID);
    }

    @Test
    void should_map_to_null_when_topic_is_null() {
        TopicDto result = converter.map(null);

        assertThat(result).isNull();
    }
}

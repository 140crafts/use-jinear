package co.jinear.core.converter.topic;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.request.topic.TopicUpdateRequest;
import co.jinear.core.model.vo.topic.TopicUpdateVo;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class TopicUpdateVoConverterTest extends BaseTest {

    private static final String TOPIC_ID = "topic-1";
    private static final String COLOR = "1C7ED6";
    private static final String NAME = "Renamed";

    private final TopicUpdateVoConverter converter = Mappers.getMapper(TopicUpdateVoConverter.class);

    @Test
    void should_map_and_normalize_tag() {
        TopicUpdateRequest request = new TopicUpdateRequest();
        request.setTopicId(TOPIC_ID);
        request.setColor(COLOR);
        request.setName(NAME);
        request.setTag("QA1");

        TopicUpdateVo result = converter.map(request);

        assertThat(result.getTopicId()).isEqualTo(TOPIC_ID);
        assertThat(result.getColor()).isEqualTo(COLOR);
        assertThat(result.getName()).isEqualTo(NAME);
        assertThat(result.getTag()).isEqualTo("qa1");
    }

    @Test
    void should_keep_tag_null_when_request_has_no_tag() {
        TopicUpdateRequest request = new TopicUpdateRequest();
        request.setTopicId(TOPIC_ID);
        request.setName(NAME);

        TopicUpdateVo result = converter.map(request);

        assertThat(result.getTag()).isNull();
        assertThat(result.getName()).isEqualTo(NAME);
    }

    @Test
    void should_map_to_null_when_request_is_null() {
        TopicUpdateVo result = converter.map(null);

        assertThat(result).isNull();
    }
}

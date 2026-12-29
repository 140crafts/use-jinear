package co.jinear.core.converter.topic;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.request.topic.TopicInitializeRequest;
import co.jinear.core.model.vo.topic.TopicInitializeVo;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class TopicInitializeVoConverterTest extends BaseTest {

    private static final String OWNER_ID = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PROJECT_ID = "project-1";
    private static final String COLOR = "1C7ED6";
    private static final String NAME = "Backend";

    private final TopicInitializeVoConverter converter = Mappers.getMapper(TopicInitializeVoConverter.class);

    @Test
    void should_map_and_normalize_tag() {
        TopicInitializeRequest request = new TopicInitializeRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setProjectId(PROJECT_ID);
        request.setName(NAME);
        request.setColor(COLOR);
        request.setTag("QA1");

        TopicInitializeVo result = converter.map(request, OWNER_ID);

        assertThat(result.getOwnerId()).isEqualTo(OWNER_ID);
        assertThat(result.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(result.getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(result.getName()).isEqualTo(NAME);
        assertThat(result.getColor()).isEqualTo(COLOR);
        assertThat(result.getTag()).isEqualTo("qa1");
    }

    @Test
    void should_map_to_null_when_request_and_owner_are_null() {
        TopicInitializeVo result = converter.map(null, null);

        assertThat(result).isNull();
    }
}

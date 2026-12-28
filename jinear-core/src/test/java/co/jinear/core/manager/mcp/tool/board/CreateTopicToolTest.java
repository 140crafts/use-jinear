package co.jinear.core.manager.mcp.tool.board;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.mcp.McpViewConverter;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.manager.topic.TopicManager;
import co.jinear.core.model.dto.topic.TopicDto;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpTopicEnvelopeView;
import co.jinear.core.model.mcp.view.McpTopicView;
import co.jinear.core.model.request.topic.TopicInitializeRequest;
import co.jinear.core.model.response.topic.TopicResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class CreateTopicToolTest extends BaseTest {

    private static final String WORKSPACE_ID = "workspace-1";
    private static final String PROJECT_ID = "project-1";
    private static final String TOPIC_ID = "topic-1";

    @Mock
    private TopicManager topicManager;

    private CreateTopicTool createTopicTool;

    @BeforeEach
    void setUp() {
        createTopicTool = new CreateTopicTool(topicManager, new McpViewConverter());
    }

    @Test
    void should_declare_a_write_tool_that_needs_the_tasks_write_scope() {
        McpToolDefinition definition = createTopicTool.definition();

        assertThat(definition.getName()).isEqualTo("create_topic");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.TASKS_WRITE);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isFalse();
    }

    @Test
    void should_create_topic_and_return_it_with_its_id() {
        TopicDto topicDto = new TopicDto();
        topicDto.setTopicId(TOPIC_ID);
        topicDto.setProjectId(PROJECT_ID);
        topicDto.setName("Bug");
        topicDto.setTag("bug");
        topicDto.setColor("FF6600");
        TopicResponse topicResponse = new TopicResponse();
        topicResponse.setTopicDto(topicDto);
        when(topicManager.initializeTopic(any(TopicInitializeRequest.class))).thenReturn(topicResponse);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1","projectId":"project-1","name":"Bug","tag":"BUG","color":"FF6600"}
                """);

        McpToolResult result = createTopicTool.call(context, arguments);

        ArgumentCaptor<TopicInitializeRequest> requestCaptor = ArgumentCaptor.forClass(TopicInitializeRequest.class);
        verify(topicManager).initializeTopic(requestCaptor.capture());
        TopicInitializeRequest request = requestCaptor.getValue();
        assertThat(request.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(request.getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(request.getName()).isEqualTo("Bug");
        assertThat(request.getTag()).isEqualTo("BUG");
        assertThat(request.getColor()).isEqualTo("FF6600");
        McpTopicView topic = ((McpTopicEnvelopeView) result.getStructuredContent()).getTopic();
        assertThat(topic.getTopicId()).isEqualTo(TOPIC_ID);
        assertThat(topic.getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(topic.getName()).isEqualTo("Bug");
        assertThat(topic.getTag()).isEqualTo("bug");
        assertThat(topic.getColor()).isEqualTo("FF6600");
        assertThat(context.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
    }

    @Test
    void should_throw_mcp_tool_exception_when_tag_is_missing() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"workspaceId":"workspace-1","projectId":"project-1","name":"Bug"}
                """);

        assertThatThrownBy(() -> createTopicTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("tag");
                });

        verifyNoInteractions(topicManager);
    }
}

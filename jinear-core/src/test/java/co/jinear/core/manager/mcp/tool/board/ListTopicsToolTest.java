package co.jinear.core.manager.mcp.tool.board;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.mcp.McpViewConverter;
import co.jinear.core.manager.mcp.tool.McpToolArguments;
import co.jinear.core.manager.mcp.tool.McpToolFixtures;
import co.jinear.core.manager.topic.TopicListingManager;
import co.jinear.core.model.dto.PageDto;
import co.jinear.core.model.dto.topic.TopicDto;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import co.jinear.core.model.mcp.McpToolContext;
import co.jinear.core.model.mcp.McpToolDefinition;
import co.jinear.core.model.mcp.McpToolException;
import co.jinear.core.model.mcp.McpToolResult;
import co.jinear.core.model.mcp.view.McpPageView;
import co.jinear.core.model.mcp.view.McpTopicView;
import co.jinear.core.model.response.topic.TopicListingResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.data.domain.PageImpl;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ListTopicsToolTest extends BaseTest {

    private static final String PROJECT_ID = "project-1";

    @Mock
    private TopicListingManager topicListingManager;

    private ListTopicsTool listTopicsTool;

    @BeforeEach
    void setUp() {
        listTopicsTool = new ListTopicsTool(topicListingManager, new McpViewConverter());
    }

    @Test
    void should_declare_a_read_only_tool_that_needs_the_workspace_read_scope() {
        McpToolDefinition definition = listTopicsTool.definition();

        assertThat(definition.getName()).isEqualTo("list_topics");
        assertThat(definition.getRequiredScopes()).containsExactly(OauthScope.WORKSPACE_READ);
        assertThat(definition.getAnnotations().isReadOnlyHint()).isTrue();
    }

    @Test
    @SuppressWarnings("unchecked")
    void should_list_project_topics_of_the_first_page_when_no_page_is_given() {
        TopicDto topicDto = new TopicDto();
        topicDto.setTopicId("topic-1");
        topicDto.setProjectId(PROJECT_ID);
        topicDto.setName("Bug");
        topicDto.setTag("bug");
        TopicListingResponse response = new TopicListingResponse();
        response.setTopicDtoPage(new PageDto<>(new PageImpl<>(List.of(topicDto))));
        when(topicListingManager.retrieveProjectTopics(PROJECT_ID, 0)).thenReturn(response);
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("""
                {"projectId":"project-1"}
                """);

        McpToolResult result = listTopicsTool.call(context, arguments);

        McpPageView<McpTopicView> view = (McpPageView<McpTopicView>) result.getStructuredContent();
        assertThat(view.getItems()).extracting(McpTopicView::getTopicId, McpTopicView::getName, McpTopicView::getTag)
                .containsExactly(tuple("topic-1", "Bug", "bug"));
        assertThat(context.getWorkspaceId()).isNull();
    }

    @Test
    void should_throw_mcp_tool_exception_when_project_id_is_missing() {
        McpToolContext context = McpToolFixtures.context();
        McpToolArguments arguments = McpToolFixtures.arguments("{}");

        assertThatThrownBy(() -> listTopicsTool.call(context, arguments))
                .isInstanceOfSatisfying(McpToolException.class, exception -> {
                    assertThat(exception.getMessage()).isEqualTo("mcp.error.argument.constraint");
                    assertThat(exception.getArguments()[0]).isEqualTo("projectId");
                });

        verifyNoInteractions(topicListingManager);
    }
}

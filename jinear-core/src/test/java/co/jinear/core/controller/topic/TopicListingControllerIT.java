package co.jinear.core.controller.topic;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.dto.topic.TopicDto;
import co.jinear.core.model.request.topic.RetrieveTopicListRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.topic.TopicSearchResponse;
import co.jinear.core.model.response.topic.TopicsGroupedByProjectIdResponse;
import com.jayway.jsonpath.DocumentContext;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;
import tools.jackson.databind.JsonNode;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/topic_listing_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/topic_listing_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class TopicListingControllerIT extends BaseIT {

    private static final String TOPIC_LISTING_BASE_URL = "/v1/topic/list";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String PROJECT_ID = "it-project";
    private static final String BACKEND_TOPIC_ID = "it-topic-backend";
    private static final String FRONTEND_TOPIC_ID = "it-topic-frontend";
    private static final String DELETED_TOPIC_ID = "it-topic-deleted";
    private static final String OUTSIDER_TOPIC_ID = "it-topic-outsider";
    private static final String JOINED_PROJECT_ID = "it-topic-listing-project-joined";
    private static final String JOINED_PROJECT_TOPIC_ID = "it-topic-joined-project";
    private static final String JOINED_PROJECT_WITHOUT_TOPICS_ID = "it-topic-listing-project-without-topics";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";

    @Test
    void should_list_active_project_topics_newest_first() {
        EntityExchangeResult<JsonNode> result = restTestClient.get()
                .uri(TOPIC_LISTING_BASE_URL + "/{projectId}", PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        DocumentContext body = readJson(result);
        List<String> topicIds = body.read("$.data.content[*].topicId");
        Integer totalElements = body.read("$.data.totalElements");
        assertThat(topicIds).containsExactly(FRONTEND_TOPIC_ID, BACKEND_TOPIC_ID);
        assertThat(totalElements).isEqualTo(2);
    }

    @Test
    void should_refuse_topic_listing_when_account_has_no_project_access() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(TOPIC_LISTING_BASE_URL + "/{projectId}", PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void should_refuse_topic_listing_without_session() {
        EntityExchangeResult<Void> result = restTestClient.get()
                .uri(TOPIC_LISTING_BASE_URL + "/{projectId}", PROJECT_ID)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_retrieve_only_requested_active_topics_of_the_project() {
        RetrieveTopicListRequest request = new RetrieveTopicListRequest();
        request.setTopicIds(List.of(BACKEND_TOPIC_ID, DELETED_TOPIC_ID, OUTSIDER_TOPIC_ID));

        EntityExchangeResult<TopicSearchResponse> result = restTestClient.post()
                .uri(TOPIC_LISTING_BASE_URL + "/{projectId}/retrieve-exact", PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(TopicSearchResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        List<String> topicIds = result.getResponseBody().getTopicDtoList().stream()
                .map(TopicDto::getTopicId)
                .toList();
        assertThat(topicIds).containsExactly(BACKEND_TOPIC_ID);
    }

    @Test
    void should_refuse_exact_topic_retrieval_when_account_has_no_project_access() {
        RetrieveTopicListRequest request = new RetrieveTopicListRequest();
        request.setTopicIds(List.of(BACKEND_TOPIC_ID));

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(TOPIC_LISTING_BASE_URL + "/{projectId}/retrieve-exact", PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void should_search_project_topics_by_name_ignoring_case() {
        EntityExchangeResult<TopicSearchResponse> result = restTestClient.get()
                .uri(uriBuilder -> uriBuilder.path(TOPIC_LISTING_BASE_URL + "/{projectId}/search").queryParam("nameOrTag", "front").build(PROJECT_ID))
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(TopicSearchResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        List<TopicDto> topics = result.getResponseBody().getTopicDtoList();
        assertThat(topics).extracting(TopicDto::getTopicId).containsExactly(FRONTEND_TOPIC_ID);
        assertThat(topics).extracting(TopicDto::getName).containsExactly("Frontend");
    }

    @Test
    void should_search_project_topics_by_tag() {
        EntityExchangeResult<TopicSearchResponse> result = restTestClient.get()
                .uri(uriBuilder -> uriBuilder.path(TOPIC_LISTING_BASE_URL + "/{projectId}/search").queryParam("nameOrTag", "BE").build(PROJECT_ID))
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(TopicSearchResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        List<String> topicIds = result.getResponseBody().getTopicDtoList().stream()
                .map(TopicDto::getTopicId)
                .toList();
        assertThat(topicIds).containsExactly(BACKEND_TOPIC_ID);
    }

    @Test
    void should_return_every_active_project_topic_when_search_term_is_missing() {
        EntityExchangeResult<TopicSearchResponse> result = restTestClient.get()
                .uri(TOPIC_LISTING_BASE_URL + "/{projectId}/search", PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(TopicSearchResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        List<String> topicIds = result.getResponseBody().getTopicDtoList().stream()
                .map(TopicDto::getTopicId)
                .toList();
        assertThat(topicIds).containsExactly(FRONTEND_TOPIC_ID, BACKEND_TOPIC_ID);
    }

    @Test
    void should_refuse_topic_search_when_account_has_no_project_access() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(TOPIC_LISTING_BASE_URL + "/{projectId}/search", PROJECT_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void should_return_not_found_when_searching_topics_of_unknown_project() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(TOPIC_LISTING_BASE_URL + "/{projectId}/search", "no-such-project")
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void should_retrieve_topics_of_each_project_membership_of_account_in_active_projects_grouped_by_project_id_newest_first() {
        EntityExchangeResult<TopicsGroupedByProjectIdResponse> result = restTestClient.get()
                .uri(TOPIC_LISTING_BASE_URL + "/project-memberships/{workspaceId}", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(TopicsGroupedByProjectIdResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        Map<String, List<TopicDto>> topicDtoListGroupedByProjectId = result.getResponseBody().getTopicDtoListGroupedByProjectId();
        assertThat(topicDtoListGroupedByProjectId).containsOnlyKeys(PROJECT_ID, JOINED_PROJECT_ID, JOINED_PROJECT_WITHOUT_TOPICS_ID);
        assertThat(topicDtoListGroupedByProjectId.get(PROJECT_ID))
                .extracting(TopicDto::getTopicId)
                .containsExactly(FRONTEND_TOPIC_ID, BACKEND_TOPIC_ID);
        assertThat(topicDtoListGroupedByProjectId.get(JOINED_PROJECT_ID))
                .extracting(TopicDto::getTopicId)
                .containsExactly(JOINED_PROJECT_TOPIC_ID);
        assertThat(topicDtoListGroupedByProjectId.get(JOINED_PROJECT_WITHOUT_TOPICS_ID)).isEmpty();
    }

    @Test
    void should_refuse_topics_of_project_memberships_when_account_is_not_a_workspace_member() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(TOPIC_LISTING_BASE_URL + "/project-memberships/{workspaceId}", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_refuse_topics_of_project_memberships_without_session() {
        EntityExchangeResult<Void> result = restTestClient.get()
                .uri(TOPIC_LISTING_BASE_URL + "/project-memberships/{workspaceId}", WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    private DocumentContext readJson(EntityExchangeResult<JsonNode> result) {
        JsonNode responseBody = result.getResponseBody();
        String json = responseBody.toString();
        return JsonPath.parse(json);
    }
}

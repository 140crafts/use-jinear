package co.jinear.core.controller.topic;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.dto.topic.TopicDto;
import co.jinear.core.model.request.topic.TopicInitializeRequest;
import co.jinear.core.model.request.topic.TopicUpdateRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.topic.TopicResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = {"classpath:sql/base_workspace_add.sql", "classpath:sql/topic_add.sql"})
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = {"classpath:sql/topic_revert.sql", "classpath:sql/base_workspace_revert.sql"})
class TopicControllerIT extends BaseIT {

    private static final String TOPIC_BASE_URL = "/v1/topic";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String TEAM_ID = "it-team";
    private static final String TOPIC_ID = "it-topic";
    private static final String NOT_A_WORKSPACE_MEMBER_ERROR_CODE = "14001";
    private static final String INVALID_TOPIC_TAG_ERROR_CODE = "17002";

    @Test
    void should_initialize_topic_when_account_is_team_member() {
        TopicInitializeRequest request = new TopicInitializeRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setTeamId(TEAM_ID);
        request.setName("Frontend");
        request.setTag("FE");
        request.setColor("F76707");

        EntityExchangeResult<TopicResponse> result = restTestClient.post()
                .uri(TOPIC_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(TopicResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.CREATED);
        TopicDto topicDto = result.getResponseBody().getTopicDto();
        assertThat(topicDto.getTopicId()).isNotBlank();
        assertThat(topicDto.getName()).isEqualTo("Frontend");
        assertThat(topicDto.getTag()).isEqualTo("fe");
        assertThat(topicDto.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(topicDto.getTeamId()).isEqualTo(TEAM_ID);
    }

    @Test
    void should_refuse_topic_initialization_when_tag_has_symbols() {
        TopicInitializeRequest request = new TopicInitializeRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setTeamId(TEAM_ID);
        request.setName("Frontend");
        request.setTag("F-E");

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(TOPIC_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(INVALID_TOPIC_TAG_ERROR_CODE);
    }

    @Test
    void should_refuse_topic_initialization_when_account_is_not_in_workspace() {
        TopicInitializeRequest request = new TopicInitializeRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setTeamId(TEAM_ID);
        request.setName("Frontend");
        request.setTag("FE");

        EntityExchangeResult<BaseResponse> result = restTestClient.post()
                .uri(TOPIC_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_refuse_topic_initialization_without_session() {
        TopicInitializeRequest request = new TopicInitializeRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setTeamId(TEAM_ID);
        request.setName("Frontend");
        request.setTag("FE");

        EntityExchangeResult<Void> result = restTestClient.post()
                .uri(TOPIC_BASE_URL)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .body(request)
                .exchange()
                .expectBody(Void.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void should_retrieve_topic_by_id() {
        EntityExchangeResult<TopicResponse> result = restTestClient.get()
                .uri(TOPIC_BASE_URL + "/{topicId}", TOPIC_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(TopicResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        TopicDto topicDto = result.getResponseBody().getTopicDto();
        assertThat(topicDto.getTopicId()).isEqualTo(TOPIC_ID);
        assertThat(topicDto.getName()).isEqualTo("Backend");
        assertThat(topicDto.getColor()).isEqualTo("1C7ED6");
    }

    @Test
    void should_retrieve_topic_by_tag() {
        EntityExchangeResult<TopicResponse> result = restTestClient.get()
                .uri(TOPIC_BASE_URL + "/tag/{topicTag}/workspace/{workspaceId}/team/{teamId}", "be", WORKSPACE_ID, TEAM_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(TopicResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody().getTopicDto().getTopicId()).isEqualTo(TOPIC_ID);
    }

    @Test
    void should_refuse_topic_retrieval_when_account_is_not_in_workspace() {
        EntityExchangeResult<BaseResponse> result = restTestClient.get()
                .uri(TOPIC_BASE_URL + "/{topicId}", TOPIC_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OUTSIDER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(NOT_A_WORKSPACE_MEMBER_ERROR_CODE);
    }

    @Test
    void should_update_topic_name_and_color() {
        TopicUpdateRequest request = new TopicUpdateRequest();
        request.setTopicId(TOPIC_ID);
        request.setName("Platform");
        request.setColor("37B24D");

        EntityExchangeResult<TopicResponse> result = restTestClient.put()
                .uri(TOPIC_BASE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .body(request)
                .exchange()
                .expectBody(TopicResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        TopicDto topicDto = result.getResponseBody().getTopicDto();
        assertThat(topicDto.getName()).isEqualTo("Platform");
        assertThat(topicDto.getColor()).isEqualTo("37B24D");
        assertThat(topicDto.getTag()).isEqualTo("be");
    }

    @Test
    void should_delete_topic() {
        EntityExchangeResult<BaseResponse> deleteResult = restTestClient.delete()
                .uri(TOPIC_BASE_URL + "/{topicId}", TOPIC_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();
        EntityExchangeResult<BaseResponse> retrieveResult = restTestClient.get()
                .uri(TOPIC_BASE_URL + "/{topicId}", TOPIC_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(OWNER_ACCOUNT_ID)))
                .exchange()
                .expectBody(BaseResponse.class)
                .returnResult();

        assertThat(deleteResult.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(retrieveResult.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
    }
}

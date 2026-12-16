package co.jinear.core.controller;

import co.jinear.core.configuration.BaseIT;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.client.EntityExchangeResult;
import tools.jackson.databind.JsonNode;

import static org.assertj.core.api.Assertions.assertThat;

class HomeControllerIT extends BaseIT {

    private static final String HOME_URL = "/";
    private static final String GREETING = "Hi! ( ˘ ³˘)♥";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";

    @Test
    void should_greet_without_session() {
        EntityExchangeResult<JsonNode> result = get(buildGuestHeaders());

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody().path("message").asString()).isEqualTo(GREETING);
    }

    @Test
    void should_greet_with_session() {
        EntityExchangeResult<JsonNode> result = get(buildMemberHeaders(MEMBER_ACCOUNT_ID));

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(result.getResponseBody().path("message").asString()).isEqualTo(GREETING);
    }

    private EntityExchangeResult<JsonNode> get(HttpHeaders requestHeaders) {
        return restTestClient.get()
                .uri(HOME_URL)
                .headers(headers -> headers.addAll(requestHeaders))
                .exchange()
                .expectBody(JsonNode.class)
                .returnResult();
    }
}

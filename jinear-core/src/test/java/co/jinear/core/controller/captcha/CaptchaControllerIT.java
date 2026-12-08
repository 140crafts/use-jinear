package co.jinear.core.controller.captcha;

import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.dto.captcha.CaptchaChallengeDto;
import co.jinear.core.model.response.captcha.CaptchaChallengeResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/base_workspace_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/base_workspace_revert.sql")
class CaptchaControllerIT extends BaseIT {

    private static final String CAPTCHA_GENERATE_URL = "/v1/captcha/generate";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";

    @Test
    void should_generate_captcha_challenge_without_session() {
        EntityExchangeResult<CaptchaChallengeResponse> result = restTestClient.get()
                .uri(CAPTCHA_GENERATE_URL)
                .headers(headers -> headers.addAll(buildGuestHeaders()))
                .exchange()
                .expectBody(CaptchaChallengeResponse.class)
                .returnResult();

        assertThat(result.getStatus()).isEqualTo(HttpStatus.OK);
        CaptchaChallengeDto captchaChallengeDto = result.getResponseBody().getCaptchaChallengeDto();
        assertThat(captchaChallengeDto.getDifficulty()).isEqualTo(4);
        assertThat(captchaChallengeDto.getPrefixes()).hasSize(2);
        assertThat(captchaChallengeDto.getPrefixes()).allSatisfy(prefix -> assertThat(prefix).matches("[0-9a-f]{10}"));
    }

    @Test
    void should_generate_new_prefixes_for_each_captcha_challenge() {
        EntityExchangeResult<CaptchaChallengeResponse> firstResult = restTestClient.get()
                .uri(CAPTCHA_GENERATE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(CaptchaChallengeResponse.class)
                .returnResult();

        EntityExchangeResult<CaptchaChallengeResponse> secondResult = restTestClient.get()
                .uri(CAPTCHA_GENERATE_URL)
                .headers(headers -> headers.addAll(buildMemberHeaders(MEMBER_ACCOUNT_ID)))
                .exchange()
                .expectBody(CaptchaChallengeResponse.class)
                .returnResult();

        assertThat(firstResult.getStatus()).isEqualTo(HttpStatus.OK);
        assertThat(secondResult.getStatus()).isEqualTo(HttpStatus.OK);
        String[] firstPrefixes = firstResult.getResponseBody().getCaptchaChallengeDto().getPrefixes();
        String[] secondPrefixes = secondResult.getResponseBody().getCaptchaChallengeDto().getPrefixes();
        assertThat(secondPrefixes).doesNotContain(firstPrefixes);
    }
}

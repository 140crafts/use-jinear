package co.jinear.core.service.vcs.client;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.enumtype.vcs.VcsTokenWriteAccess;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import java.net.SocketTimeoutException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class GithubProviderClientTest extends BaseTest {

    private static final String HOSTED_BASE_URL = "https://github.com";
    private static final String HOSTED_REPOSITORIES_URL = "https://api.github.com/user/repos?per_page=1";
    private static final String REPOSITORIES = "[{\"full_name\":\"acme/api\",\"permissions\":{\"push\":true}}]";
    private static final String CLASSIC_TOKEN = "ghp_token";

    private MockRestServiceServer mockRestServiceServer;
    private GithubProviderClient githubProviderClient;

    @BeforeEach
    void setUp() {
        RestTemplate restTemplate = new RestTemplate();
        mockRestServiceServer = MockRestServiceServer.createServer(restTemplate);
        githubProviderClient = new GithubProviderClient(new VcsApiCaller(restTemplate));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "read:user, repo | CAN_WRITE",
            "public_repo | CAN_WRITE",
            "repo:status, read:org | READ_ONLY",
            "'' | READ_ONLY"
    })
    void should_read_the_write_access_of_a_classic_token_from_its_scopes(String scopes, VcsTokenWriteAccess expected) {
        mockRestServiceServer.expect(requestTo(HOSTED_REPOSITORIES_URL))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer " + CLASSIC_TOKEN))
                .andRespond(withSuccess(REPOSITORIES, MediaType.APPLICATION_JSON).header("X-OAuth-Scopes", scopes));

        VcsTokenWriteAccess writeAccess = githubProviderClient.validateTokenAndRetrieveWriteAccess(HOSTED_BASE_URL, CLASSIC_TOKEN);

        assertThat(writeAccess).isEqualTo(expected);
    }

    @Test
    void should_not_guess_the_write_access_of_a_fine_grained_token() {
        mockRestServiceServer.expect(requestTo(HOSTED_REPOSITORIES_URL))
                .andRespond(withSuccess(REPOSITORIES, MediaType.APPLICATION_JSON).header("X-OAuth-Scopes", ""));

        VcsTokenWriteAccess writeAccess = githubProviderClient.validateTokenAndRetrieveWriteAccess(HOSTED_BASE_URL, "github_pat_token");

        assertThat(writeAccess).isEqualTo(VcsTokenWriteAccess.UNKNOWN);
    }

    @Test
    void should_use_the_api_address_of_github_enterprise() {
        mockRestServiceServer.expect(requestTo("https://github.acme.com/api/v3/user/repos?per_page=1"))
                .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));

        githubProviderClient.validateTokenAndRetrieveWriteAccess("https://github.acme.com", CLASSIC_TOKEN);

        mockRestServiceServer.verify();
    }

    @ParameterizedTest
    @CsvSource({
            "UNAUTHORIZED, vcs.connection.token-refused",
            "FORBIDDEN, vcs.connection.token-permission-missing",
            "TOO_MANY_REQUESTS, vcs.connection.rate-limited",
            "NOT_FOUND, vcs.connection.address-is-not-the-provider",
            "FOUND, vcs.connection.address-is-not-the-provider",
            "BAD_GATEWAY, vcs.connection.unreachable"
    })
    void should_explain_why_the_token_check_failed(HttpStatus status, String expectedMessageKey) {
        mockRestServiceServer.expect(requestTo(HOSTED_REPOSITORIES_URL)).andRespond(withStatus(status));

        assertValidationFailsWith(expectedMessageKey);
    }

    @Test
    void should_tell_a_rate_limit_from_a_missing_permission() {
        HttpHeaders headers = new HttpHeaders();
        headers.set("x-ratelimit-remaining", "0");
        mockRestServiceServer.expect(requestTo(HOSTED_REPOSITORIES_URL)).andRespond(withStatus(HttpStatus.FORBIDDEN).headers(headers));

        assertValidationFailsWith("vcs.connection.rate-limited");
    }

    @Test
    void should_refuse_a_server_that_answers_with_a_web_page() {
        mockRestServiceServer.expect(requestTo(HOSTED_REPOSITORIES_URL)).andRespond(withSuccess("<html></html>", MediaType.TEXT_HTML));

        assertValidationFailsWith("vcs.connection.address-is-not-the-provider");
    }

    @Test
    void should_report_a_timeout_as_unreachable() {
        mockRestServiceServer.expect(requestTo(HOSTED_REPOSITORIES_URL)).andRespond(withException(new SocketTimeoutException()));

        assertValidationFailsWith("vcs.connection.unreachable");
    }

    private void assertValidationFailsWith(String expectedMessageKey) {
        assertThatThrownBy(() -> githubProviderClient.validateTokenAndRetrieveWriteAccess(HOSTED_BASE_URL, CLASSIC_TOKEN))
                .isInstanceOf(BusinessException.class)
                .hasMessage(expectedMessageKey);
    }
}

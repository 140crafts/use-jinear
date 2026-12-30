package co.jinear.core.controller.vcs;

import co.jinear.core.config.properties.VcsProperties;
import co.jinear.core.configuration.BaseIT;
import co.jinear.core.model.dto.vcs.VcsConnectionDto;
import co.jinear.core.model.enumtype.vcs.VcsProvider;
import co.jinear.core.model.enumtype.vcs.VcsTokenWriteAccess;
import co.jinear.core.model.request.vcs.VcsConnectionInitializeRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.vcs.VcsConnectionListingResponse;
import co.jinear.core.model.response.vcs.VcsConnectionResponse;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/base_workspace_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/base_workspace_revert.sql")
class VcsConnectionControllerIT extends BaseIT {

    private static final String BASE_URL = "/v1/vcs/connection/workspace/";
    private static final String WORKSPACE_ID = "it-workspace";
    private static final String OUTSIDER_WORKSPACE_ID = "it-workspace-outsider";
    private static final String OWNER_ACCOUNT_ID = "it-account-owner";
    private static final String MEMBER_ACCOUNT_ID = "it-account-member";
    private static final String OUTSIDER_ACCOUNT_ID = "it-account-outsider";
    private static final String VALID_TOKEN = "glpat-valid-token";
    private static final String PRIVATE_ADDRESS_NOT_ALLOWED_ERROR_CODE = "24002";
    private static final String ADDRESS_IS_NOT_THE_PROVIDER_ERROR_CODE = "24004";
    private static final String TOKEN_MALFORMED_ERROR_CODE = "24005";
    private static final String TOKEN_REFUSED_ERROR_CODE = "24006";

    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private VcsProperties vcsProperties;

    private final AtomicInteger requestCountOfRedirectTarget = new AtomicInteger();
    private HttpServer gitlabServer;
    private String gitlabUrl;

    @BeforeEach
    void startGitlabServer() throws IOException {
        gitlabServer = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        gitlabServer.createContext("/api/v4/projects", exchange -> answerWhenTokenIsValid(exchange, "[{\"path_with_namespace\":\"acme/api\"}]"));
        gitlabServer.createContext("/api/v4/personal_access_tokens/self", exchange -> answerWhenTokenIsValid(exchange, "{\"scopes\":[\"read_api\",\"write_repository\"]}"));
        gitlabServer.createContext("/redirecting/api/v4/projects", this::redirectToAnotherPath);
        gitlabServer.createContext("/redirect-target", exchange -> {
            requestCountOfRedirectTarget.incrementAndGet();
            answer(exchange, HttpStatus.OK, "[]");
        });
        gitlabServer.start();
        gitlabUrl = "http://127.0.0.1:" + gitlabServer.getAddress().getPort();
        vcsProperties.setPrivateNetworkAccessEnabled(true);
    }

    @AfterEach
    void stopGitlabServer() {
        vcsProperties.setPrivateNetworkAccessEnabled(false);
        gitlabServer.stop(0);
    }

    @Test
    void should_connect_list_and_disconnect_without_showing_the_token() {
        EntityExchangeResult<VcsConnectionResponse> connectResult = connect(OWNER_ACCOUNT_ID, gitlabUrl + "/", VALID_TOKEN);

        assertThat(connectResult.getStatus()).isEqualTo(HttpStatus.CREATED);
        VcsConnectionDto connected = connectResult.getResponseBody().getVcsConnectionDto();
        assertThat(connected.getProvider()).isEqualTo(VcsProvider.GITLAB);
        assertThat(connected.getBaseUrl()).isEqualTo(gitlabUrl);
        assertThat(connected.getTokenWriteAccess()).isEqualTo(VcsTokenWriteAccess.CAN_WRITE);
        assertThat(new String(connectResult.getResponseBodyContent(), StandardCharsets.UTF_8)).doesNotContain(VALID_TOKEN).doesNotContainIgnoringCase("accessToken");
        String encryptedAccessToken = retrieveEncryptedAccessToken(connected.getVcsConnectionId());
        assertThat(encryptedAccessToken).isNotBlank().doesNotContain(VALID_TOKEN);
        assertThat(list(OWNER_ACCOUNT_ID, WORKSPACE_ID).getResponseBody().getVcsConnectionDtoList())
                .extracting(VcsConnectionDto::getVcsConnectionId)
                .containsExactly(connected.getVcsConnectionId());

        HttpStatus removeStatus = remove(OWNER_ACCOUNT_ID, WORKSPACE_ID, connected.getVcsConnectionId());

        assertThat(removeStatus).isEqualTo(HttpStatus.OK);
        assertThat(list(OWNER_ACCOUNT_ID, WORKSPACE_ID).getResponseBody().getVcsConnectionDtoList()).isEmpty();
        assertThat(retrieveEncryptedAccessToken(connected.getVcsConnectionId())).isNull();
    }

    @Test
    void should_not_save_a_connection_that_does_not_work() {
        EntityExchangeResult<VcsConnectionResponse> refusedToken = connect(OWNER_ACCOUNT_ID, gitlabUrl, "glpat-wrong-token");
        EntityExchangeResult<VcsConnectionResponse> malformedToken = connect(OWNER_ACCOUNT_ID, gitlabUrl, "two words");
        EntityExchangeResult<VcsConnectionResponse> notGitlab = connect(OWNER_ACCOUNT_ID, gitlabUrl + "/another-path", VALID_TOKEN);

        assertThat(refusedToken.getResponseBody().getErrorCode()).isEqualTo(TOKEN_REFUSED_ERROR_CODE);
        assertThat(malformedToken.getResponseBody().getErrorCode()).isEqualTo(TOKEN_MALFORMED_ERROR_CODE);
        assertThat(notGitlab.getResponseBody().getErrorCode()).isEqualTo(ADDRESS_IS_NOT_THE_PROVIDER_ERROR_CODE);
        assertThat(countConnections()).isZero();
    }

    @Test
    void should_not_follow_a_redirect_with_the_token() {
        EntityExchangeResult<VcsConnectionResponse> result = connect(OWNER_ACCOUNT_ID, gitlabUrl + "/redirecting", VALID_TOKEN);

        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(ADDRESS_IS_NOT_THE_PROVIDER_ERROR_CODE);
        assertThat(requestCountOfRedirectTarget).hasValue(0);
    }

    @Test
    void should_not_call_a_private_address_unless_the_instance_allows_it() {
        vcsProperties.setPrivateNetworkAccessEnabled(false);
        String httpsUrlOfPrivateAddress = "https://127.0.0.1:" + gitlabServer.getAddress().getPort();

        EntityExchangeResult<VcsConnectionResponse> result = connect(OWNER_ACCOUNT_ID, httpsUrlOfPrivateAddress, VALID_TOKEN);

        assertThat(result.getResponseBody().getErrorCode()).isEqualTo(PRIVATE_ADDRESS_NOT_ALLOWED_ERROR_CODE);
        assertThat(countConnections()).isZero();
    }

    @Test
    void should_be_only_for_admins_of_the_workspace() {
        String vcsConnectionId = connect(OWNER_ACCOUNT_ID, gitlabUrl, VALID_TOKEN).getResponseBody().getVcsConnectionDto().getVcsConnectionId();

        assertThat(connect(MEMBER_ACCOUNT_ID, gitlabUrl, VALID_TOKEN).getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(list(MEMBER_ACCOUNT_ID, WORKSPACE_ID).getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(remove(MEMBER_ACCOUNT_ID, WORKSPACE_ID, vcsConnectionId)).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(remove(OUTSIDER_ACCOUNT_ID, OUTSIDER_WORKSPACE_ID, vcsConnectionId)).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(retrieveEncryptedAccessToken(vcsConnectionId)).isNotBlank();
    }

    private EntityExchangeResult<VcsConnectionResponse> connect(String accountId, String baseUrl, String accessToken) {
        VcsConnectionInitializeRequest request = new VcsConnectionInitializeRequest();
        request.setProvider(VcsProvider.GITLAB);
        request.setBaseUrl(baseUrl);
        request.setAccessToken(accessToken);
        return restTestClient.post()
                .uri(BASE_URL + WORKSPACE_ID)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .body(request)
                .exchange()
                .returnResult(VcsConnectionResponse.class);
    }

    private EntityExchangeResult<VcsConnectionListingResponse> list(String accountId, String workspaceId) {
        return restTestClient.get()
                .uri(BASE_URL + workspaceId)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .exchange()
                .returnResult(VcsConnectionListingResponse.class);
    }

    private HttpStatus remove(String accountId, String workspaceId, String vcsConnectionId) {
        EntityExchangeResult<BaseResponse> result = restTestClient.delete()
                .uri(BASE_URL + workspaceId + "/" + vcsConnectionId)
                .headers(headers -> headers.addAll(buildMemberHeaders(accountId)))
                .exchange()
                .returnResult(BaseResponse.class);
        return HttpStatus.valueOf(result.getStatus().value());
    }

    private String retrieveEncryptedAccessToken(String vcsConnectionId) {
        return jdbcTemplate.queryForObject("select encrypted_access_token from vcs_connection where vcs_connection_id = ?", String.class, vcsConnectionId);
    }

    private Integer countConnections() {
        return jdbcTemplate.queryForObject("select count(*) from vcs_connection", Integer.class);
    }

    private void answerWhenTokenIsValid(HttpExchange exchange, String body) throws IOException {
        boolean isTokenValid = VALID_TOKEN.equals(exchange.getRequestHeaders().getFirst("PRIVATE-TOKEN"));
        answer(exchange, isTokenValid ? HttpStatus.OK : HttpStatus.UNAUTHORIZED, isTokenValid ? body : "{\"message\":\"401 Unauthorized\"}");
    }

    private void redirectToAnotherPath(HttpExchange exchange) throws IOException {
        exchange.getResponseHeaders().add("Location", gitlabUrl + "/redirect-target");
        answer(exchange, HttpStatus.FOUND, "{}");
    }

    private void answer(HttpExchange exchange, HttpStatus status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(status.value(), bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }
}

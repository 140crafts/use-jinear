package co.jinear.core.service.vcs.client;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.enumtype.vcs.VcsTokenWriteAccess;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class GitlabProviderClientTest extends BaseTest {

    private static final String BASE_URL = "https://example.com/gitlab";
    private static final String PROJECTS_URL = "https://example.com/gitlab/api/v4/projects?membership=true&simple=true&per_page=1";
    private static final String TOKEN_DETAILS_URL = "https://example.com/gitlab/api/v4/personal_access_tokens/self";
    private static final String PROJECTS = "[{\"path_with_namespace\":\"acme/api\"}]";
    private static final String ACCESS_TOKEN = "glpat-token";

    private MockRestServiceServer mockRestServiceServer;
    private GitlabProviderClient gitlabProviderClient;

    @BeforeEach
    void setUp() {
        RestTemplate restTemplate = new RestTemplate();
        mockRestServiceServer = MockRestServiceServer.createServer(restTemplate);
        gitlabProviderClient = new GitlabProviderClient(new VcsApiCaller(restTemplate));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "{\"scopes\":[\"read_api\"]} | READ_ONLY",
            "{\"scopes\":[\"read_api\",\"write_repository\"]} | CAN_WRITE",
            "{\"scopes\":[\"api\"]} | CAN_WRITE",
            "{\"scopes\":[],\"granular_scopes\":[{\"access\":\"x\"}]} | UNKNOWN",
            "{} | UNKNOWN"
    })
    void should_read_the_write_access_from_the_scopes(String tokenDetails, VcsTokenWriteAccess expected) {
        mockRestServiceServer.expect(requestTo(PROJECTS_URL))
                .andExpect(header("PRIVATE-TOKEN", ACCESS_TOKEN))
                .andRespond(withSuccess(PROJECTS, MediaType.APPLICATION_JSON));
        mockRestServiceServer.expect(requestTo(TOKEN_DETAILS_URL))
                .andExpect(header("PRIVATE-TOKEN", ACCESS_TOKEN))
                .andRespond(withSuccess(tokenDetails, MediaType.APPLICATION_JSON));

        assertThat(gitlabProviderClient.validateTokenAndRetrieveWriteAccess(BASE_URL, ACCESS_TOKEN)).isEqualTo(expected);
    }

    @Test
    void should_connect_to_an_old_gitlab_that_does_not_tell_the_scopes() {
        mockRestServiceServer.expect(requestTo(PROJECTS_URL)).andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));
        mockRestServiceServer.expect(requestTo(TOKEN_DETAILS_URL)).andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertThat(gitlabProviderClient.validateTokenAndRetrieveWriteAccess(BASE_URL, ACCESS_TOKEN)).isEqualTo(VcsTokenWriteAccess.UNKNOWN);
    }

    @Test
    void should_refuse_a_token_that_cannot_read_projects() {
        mockRestServiceServer.expect(requestTo(PROJECTS_URL)).andRespond(withStatus(HttpStatus.FORBIDDEN));

        assertThatThrownBy(() -> gitlabProviderClient.validateTokenAndRetrieveWriteAccess(BASE_URL, ACCESS_TOKEN))
                .isInstanceOf(BusinessException.class)
                .hasMessage("vcs.connection.token-permission-missing");
    }
}

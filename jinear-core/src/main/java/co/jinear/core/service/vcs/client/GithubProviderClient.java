package co.jinear.core.service.vcs.client;

import co.jinear.core.model.enumtype.vcs.VcsProvider;
import co.jinear.core.model.enumtype.vcs.VcsTokenWriteAccess;
import co.jinear.core.service.vcs.client.response.GithubRepositoryResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class GithubProviderClient implements VcsProviderClient {

    private static final String HOSTED_API_URL = "https://api.github.com";
    private static final String ENTERPRISE_API_PATH = "/api/v3";
    private static final String FIRST_REPOSITORY_OF_TOKEN_PATH = "/user/repos?per_page=1";
    private static final String API_VERSION_HEADER = "X-GitHub-Api-Version";
    private static final String API_VERSION = "2022-11-28";
    private static final String CLASSIC_TOKEN_SCOPES_HEADER = "X-OAuth-Scopes";
    private static final String FINE_GRAINED_TOKEN_PREFIX = "github_pat_";
    private static final Set<String> SCOPES_THAT_CAN_PUSH = Set.of("repo", "public_repo");

    private final VcsApiCaller vcsApiCaller;

    @Override
    public VcsProvider getProvider() {
        return VcsProvider.GITHUB;
    }

    @Override
    public VcsTokenWriteAccess validateTokenAndRetrieveWriteAccess(String baseUrl, String accessToken) {
        log.info("Validate github token has started. baseUrl: {}", baseUrl);
        URI uri = URI.create(resolveApiUrl(baseUrl) + FIRST_REPOSITORY_OF_TOKEN_PATH);
        ResponseEntity<GithubRepositoryResponse[]> response = vcsApiCaller.get(uri, buildHeaders(accessToken), GithubRepositoryResponse[].class);
        List<String> classicTokenScopes = response.getHeaders().get(CLASSIC_TOKEN_SCOPES_HEADER);
        if (accessToken.startsWith(FINE_GRAINED_TOKEN_PREFIX) || Objects.isNull(classicTokenScopes)) {
            return VcsTokenWriteAccess.UNKNOWN;
        }
        return canPush(classicTokenScopes) ? VcsTokenWriteAccess.CAN_WRITE : VcsTokenWriteAccess.READ_ONLY;
    }

    private boolean canPush(List<String> classicTokenScopes) {
        return classicTokenScopes.stream()
                .flatMap(commaSeparatedScopes -> Arrays.stream(commaSeparatedScopes.split(",")))
                .map(String::strip)
                .anyMatch(SCOPES_THAT_CAN_PUSH::contains);
    }

    private String resolveApiUrl(String baseUrl) {
        return VcsProvider.GITHUB.getHostedBaseUrl().equalsIgnoreCase(baseUrl)
                ? HOSTED_API_URL
                : baseUrl + ENTERPRISE_API_PATH;
    }

    private HttpHeaders buildHeaders(String accessToken) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(accessToken);
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));
        headers.set(API_VERSION_HEADER, API_VERSION);
        return headers;
    }
}

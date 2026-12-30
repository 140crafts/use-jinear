package co.jinear.core.service.vcs.client;

import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.enumtype.vcs.VcsProvider;
import co.jinear.core.model.enumtype.vcs.VcsTokenWriteAccess;
import co.jinear.core.service.vcs.client.response.GitlabAccessTokenResponse;
import co.jinear.core.service.vcs.client.response.GitlabProjectResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.util.List;
import java.util.Objects;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class GitlabProviderClient implements VcsProviderClient {

    private static final String API_PATH = "/api/v4";
    private static final String FIRST_PROJECT_OF_TOKEN_PATH = "/projects?membership=true&simple=true&per_page=1";
    private static final String TOKEN_DETAILS_PATH = "/personal_access_tokens/self";
    private static final String TOKEN_HEADER = "PRIVATE-TOKEN";
    private static final Set<String> SCOPES_THAT_CAN_WRITE = Set.of("api", "write_repository");

    private final VcsApiCaller vcsApiCaller;

    @Override
    public VcsProvider getProvider() {
        return VcsProvider.GITLAB;
    }

    @Override
    public VcsTokenWriteAccess validateTokenAndRetrieveWriteAccess(String baseUrl, String accessToken) {
        log.info("Validate gitlab token has started. baseUrl: {}", baseUrl);
        URI firstProjectUri = URI.create(baseUrl + API_PATH + FIRST_PROJECT_OF_TOKEN_PATH);
        vcsApiCaller.get(firstProjectUri, buildHeaders(accessToken), GitlabProjectResponse[].class);
        return retrieveWriteAccessOrUnknownWhenGitlabDoesNotTell(baseUrl, accessToken);
    }

    private VcsTokenWriteAccess retrieveWriteAccessOrUnknownWhenGitlabDoesNotTell(String baseUrl, String accessToken) {
        URI tokenDetailsUri = URI.create(baseUrl + API_PATH + TOKEN_DETAILS_PATH);
        try {
            GitlabAccessTokenResponse tokenDetails = vcsApiCaller.get(tokenDetailsUri, buildHeaders(accessToken), GitlabAccessTokenResponse.class).getBody();
            return mapScopesToWriteAccess(tokenDetails.getScopes());
        } catch (BusinessException exception) {
            log.warn("Gitlab does not tell the scopes of the token. baseUrl: {}, reason: {}", baseUrl, exception.getMessage());
            return VcsTokenWriteAccess.UNKNOWN;
        }
    }

    private VcsTokenWriteAccess mapScopesToWriteAccess(List<String> scopes) {
        if (Objects.isNull(scopes) || scopes.isEmpty()) {
            return VcsTokenWriteAccess.UNKNOWN;
        }
        boolean canWrite = scopes.stream().anyMatch(SCOPES_THAT_CAN_WRITE::contains);
        return canWrite ? VcsTokenWriteAccess.CAN_WRITE : VcsTokenWriteAccess.READ_ONLY;
    }

    private HttpHeaders buildHeaders(String accessToken) {
        HttpHeaders headers = new HttpHeaders();
        headers.set(TOKEN_HEADER, accessToken);
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));
        return headers;
    }
}

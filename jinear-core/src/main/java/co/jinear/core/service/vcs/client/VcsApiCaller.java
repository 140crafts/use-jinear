package co.jinear.core.service.vcs.client;

import co.jinear.core.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.net.URI;
import java.util.Objects;

@Slf4j
@Component
@RequiredArgsConstructor
public class VcsApiCaller {

    private static final String RATE_LIMIT_REMAINING_HEADER = "X-RateLimit-Remaining";
    private static final String NO_REQUEST_REMAINING = "0";
    private static final String UNREACHABLE = "vcs.connection.unreachable";
    private static final String ADDRESS_IS_NOT_THE_PROVIDER = "vcs.connection.address-is-not-the-provider";

    private final RestTemplate vcsRestTemplate;

    public <T> ResponseEntity<T> get(URI uri, HttpHeaders headers, Class<T> responseType) {
        log.info("Vcs api get has started. host: {}, path: {}", uri.getHost(), uri.getPath());
        try {
            ResponseEntity<T> response = vcsRestTemplate.exchange(uri, HttpMethod.GET, new HttpEntity<>(headers), responseType);
            if (!response.getStatusCode().is2xxSuccessful() || Objects.isNull(response.getBody())) {
                log.warn("Vcs api answered without the expected body. host: {}, status: {}", uri.getHost(), response.getStatusCode());
                throw new BusinessException(ADDRESS_IS_NOT_THE_PROVIDER);
            }
            return response;
        } catch (HttpClientErrorException exception) {
            log.warn("Vcs api refused the request. host: {}, status: {}", uri.getHost(), exception.getStatusCode());
            throw new BusinessException(resolveMessageKey(exception));
        } catch (HttpServerErrorException | ResourceAccessException exception) {
            log.warn("Vcs api is not reachable. host: {}, reason: {}", uri.getHost(), exception.getMessage());
            throw new BusinessException(UNREACHABLE);
        } catch (RestClientException exception) {
            log.warn("Vcs api answer could not be read. host: {}, reason: {}", uri.getHost(), exception.getMessage());
            throw new BusinessException(ADDRESS_IS_NOT_THE_PROVIDER);
        }
    }

    private String resolveMessageKey(HttpClientErrorException exception) {
        if (isRateLimited(exception)) {
            return "vcs.connection.rate-limited";
        }
        return switch (HttpStatus.resolve(exception.getStatusCode().value())) {
            case UNAUTHORIZED -> "vcs.connection.token-refused";
            case FORBIDDEN -> "vcs.connection.token-permission-missing";
            case null, default -> ADDRESS_IS_NOT_THE_PROVIDER;
        };
    }

    private boolean isRateLimited(HttpClientErrorException exception) {
        if (HttpStatus.TOO_MANY_REQUESTS.equals(exception.getStatusCode())) {
            return true;
        }
        HttpHeaders responseHeaders = exception.getResponseHeaders();
        return HttpStatus.FORBIDDEN.equals(exception.getStatusCode())
                && Objects.nonNull(responseHeaders)
                && NO_REQUEST_REMAINING.equals(responseHeaders.getFirst(RATE_LIMIT_REMAINING_HEADER));
    }
}

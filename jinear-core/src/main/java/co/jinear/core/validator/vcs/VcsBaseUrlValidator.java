package co.jinear.core.validator.vcs;

import co.jinear.core.config.properties.VcsProperties;
import co.jinear.core.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Objects;

@Component
@RequiredArgsConstructor
public class VcsBaseUrlValidator {

    private static final String INVALID_BASE_URL = "vcs.connection.base-url-invalid";
    private static final int MAX_PORT = 65535;

    private final VcsProperties vcsProperties;

    public void validateBaseUrl(String baseUrl) {
        URI uri = parse(baseUrl);
        boolean hasOnlySchemeHostPortAndPath = Objects.nonNull(uri.getHost())
                && uri.getPort() <= MAX_PORT
                && Objects.isNull(uri.getUserInfo())
                && Objects.isNull(uri.getQuery())
                && Objects.isNull(uri.getFragment());
        if (!hasOnlySchemeHostPortAndPath || !isSchemeAllowed(uri.getScheme())) {
            throw new BusinessException(INVALID_BASE_URL);
        }
    }

    private boolean isSchemeAllowed(String scheme) {
        return "https".equalsIgnoreCase(scheme)
                || ("http".equalsIgnoreCase(scheme) && vcsProperties.isPrivateNetworkAccessAllowed());
    }

    private URI parse(String baseUrl) {
        try {
            return new URI(baseUrl);
        } catch (URISyntaxException exception) {
            throw new BusinessException(INVALID_BASE_URL);
        }
    }
}

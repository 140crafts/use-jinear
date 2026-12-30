package co.jinear.core.config.client.vcs;

import co.jinear.core.config.properties.VcsProperties;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.system.util.NetworkAddressHelper;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.InetAddress;
import java.util.Arrays;

@Slf4j
@Component
@RequiredArgsConstructor
public class VcsAddressGuardInterceptor implements ClientHttpRequestInterceptor {

    private final VcsProperties vcsProperties;

    @Override
    public @NonNull ClientHttpResponse intercept(@NonNull HttpRequest request, byte @NonNull [] body, @NonNull ClientHttpRequestExecution execution) throws IOException {
        String host = request.getURI().getHost();
        if (!vcsProperties.isPrivateNetworkAccessAllowed() && resolvesToNotPublicAddress(host)) {
            log.warn("Refusing to call a vcs provider on an address that is not public. host: {}", host);
            throw new BusinessException("vcs.connection.private-address-not-allowed");
        }
        return execution.execute(request, body);
    }

    private boolean resolvesToNotPublicAddress(String host) throws IOException {
        return Arrays.stream(InetAddress.getAllByName(host))
                .anyMatch(NetworkAddressHelper::isNotPublicAddress);
    }
}

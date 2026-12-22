package co.jinear.core.service.session;

import co.jinear.core.model.vo.auth.RequestClientVo;
import co.jinear.ratelimiter.resolver.ClientIpResolver;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class RequestClientRetrieveService {

    private static final int REMOTE_ADDR_MAX_LENGTH = 255;
    private static final int USER_AGENT_MAX_LENGTH = 512;

    private final ClientIpResolver clientIpResolver;

    public RequestClientVo retrieveClientOfCurrentRequest() {
        return Optional.ofNullable(RequestContextHolder.getRequestAttributes())
                .filter(ServletRequestAttributes.class::isInstance)
                .map(ServletRequestAttributes.class::cast)
                .map(ServletRequestAttributes::getRequest)
                .map(this::mapClient)
                .orElseGet(RequestClientVo::new);
    }

    private RequestClientVo mapClient(HttpServletRequest request) {
        String clientIp = clientIpResolver.resolveClientIp(request);
        String userAgent = request.getHeader(HttpHeaders.USER_AGENT);
        RequestClientVo requestClientVo = new RequestClientVo();
        requestClientVo.setRemoteAddr(StringUtils.left(clientIp, REMOTE_ADDR_MAX_LENGTH));
        requestClientVo.setUserAgent(StringUtils.left(userAgent, USER_AGENT_MAX_LENGTH));
        return requestClientVo;
    }
}

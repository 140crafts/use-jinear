package co.jinear.core.config.security;

import co.jinear.core.model.vo.auth.SessionStateVo;
import co.jinear.core.service.robot.RobotTokenValidator;
import co.jinear.core.service.session.SessionStateService;
import co.jinear.core.system.mcp.McpPaths;
import co.jinear.core.system.JwtHelper;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.SignatureException;
import io.jsonwebtoken.UnsupportedJwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

import static co.jinear.core.system.JwtHelper.JWT_COOKIE;
import static org.springframework.http.HttpHeaders.AUTHORIZATION;

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtRequestFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";
    private static final Set<String> SERVICE_AUTHORITIES = Set.of("ROLE_INTERNAL", "ROLE_DOMAINSERVER");

    private final JwtHelper jwtHelper;
    private final RobotTokenValidator robotTokenValidator;
    private final SessionStateService sessionStateService;

    @Override
    protected boolean shouldNotFilter(@NonNull HttpServletRequest request) {
        String path = request.getServletPath();
        return McpPaths.MCP_ENDPOINT.equals(path) || path.startsWith(McpPaths.WELL_KNOWN_PREFIX);
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response, @NonNull FilterChain chain) throws ServletException, IOException {
        if (Objects.isNull(SecurityContextHolder.getContext().getAuthentication())) {
            retrieveAndValidateJwtCookie(request);
            retrieveAndValidateBearerToken(request);
        }
        chain.doFilter(request, response);
    }

    private void retrieveAndValidateBearerToken(HttpServletRequest request) {
        String token = retrieveTokenFromBearerToken(request);
        validateAndSetAuthentication(token);
    }

    private void retrieveAndValidateJwtCookie(HttpServletRequest request) {
        String token = retrieveTokenFromCookie(request);
        validateAndSetAuthentication(token);
    }

    private String retrieveTokenFromBearerToken(HttpServletRequest request) {
        return Optional.of(request)
                .map(r -> r.getHeader(AUTHORIZATION))
                .filter(header -> header.startsWith(BEARER_PREFIX))
                .map(header -> header.substring(BEARER_PREFIX.length()))
                .orElse(null);
    }

    private String retrieveTokenFromCookie(HttpServletRequest request) {
        return Optional.of(request)
                .map(HttpServletRequest::getCookies)
                .map(Arrays::stream)
                .map(cookieStream -> cookieStream.filter(cookie -> JWT_COOKIE.equals(cookie.getName()))
                        .findFirst()
                        .map(Cookie::getValue)
                        .orElse(null))
                .orElse(null);
    }

    private void validateAndSetAuthentication(String token) {
        if (Objects.isNull(token)) {
            return;
        }
        try {
            jwtHelper.validateToken(token);
            String subjectId = jwtHelper.getSubjectFromToken(token);
            retrieveCurrentAuthorities(token, subjectId)
                    .ifPresent(grantedAuthorities -> setAuthentication(token, subjectId, grantedAuthorities));
        } catch (ExpiredJwtException | SignatureException | MalformedJwtException | UnsupportedJwtException exception) {
            log.warn("[JWT] Ignoring an expired or unreadable token: {}", exception.getClass().getSimpleName());
        }
    }

    private Optional<List<SimpleGrantedAuthority>> retrieveCurrentAuthorities(String token, String subjectId) {
        if (jwtHelper.isRobot(token)) {
            robotTokenValidator.validate(token);
            return Optional.of(jwtHelper.getGrantedAuthorities(token));
        }
        String sessionInfoId = jwtHelper.getSessionIdFromToken(token);
        return Objects.isNull(sessionInfoId)
                ? retrieveServiceAuthorities(token)
                : retrieveSessionAuthorities(sessionInfoId, subjectId);
    }

    private Optional<List<SimpleGrantedAuthority>> retrieveSessionAuthorities(String sessionInfoId, String accountId) {
        Optional<SessionStateVo> sessionStateVo = sessionStateService.retrieveActiveSessionState(sessionInfoId, accountId);
        if (sessionStateVo.isEmpty()) {
            log.info("[JWT] Ignoring the token of an ended or unknown session. sessionInfoId: {}", sessionInfoId);
        }
        return sessionStateVo
                .map(SessionStateVo::getAuthorities)
                .map(authorities -> authorities.stream().map(SimpleGrantedAuthority::new).toList());
    }

    // Service tokens are signed by hand and have no session. They must never carry the authorities of a user or an admin.
    private Optional<List<SimpleGrantedAuthority>> retrieveServiceAuthorities(String token) {
        List<SimpleGrantedAuthority> serviceAuthorities = jwtHelper.getGrantedAuthorities(token).stream()
                .filter(authority -> SERVICE_AUTHORITIES.contains(authority.getAuthority()))
                .toList();
        return Optional.of(serviceAuthorities)
                .filter(Predicate.not(List::isEmpty));
    }

    private void setAuthentication(String token, String subjectId, List<SimpleGrantedAuthority> grantedAuthorities) {
        UsernamePasswordAuthenticationToken usernamePasswordAuthenticationToken = new UsernamePasswordAuthenticationToken(subjectId, token, grantedAuthorities);
        SecurityContextHolder.getContext().setAuthentication(usernamePasswordAuthenticationToken);
    }
}

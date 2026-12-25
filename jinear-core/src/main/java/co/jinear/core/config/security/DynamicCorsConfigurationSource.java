package co.jinear.core.config.security;

import co.jinear.core.config.properties.CorsProperties;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.PatternMatchUtils;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;

import java.util.List;

@Component
@RequiredArgsConstructor
public class DynamicCorsConfigurationSource implements CorsConfigurationSource {

    private final CorsProperties corsProperties;

    @Override
    public CorsConfiguration getCorsConfiguration(HttpServletRequest request) {
        String origin = request.getHeader("Origin");

        if (origin == null) return null;

        if (isValidInternalDomain(origin)) {
            return buildConfig(origin);
        }
        return null;
    }

    private CorsConfiguration buildConfig(String origin) {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of(origin));
        config.setAllowedMethods(corsProperties.getAllowedMethods());
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(corsProperties.getAllowCredentials());
        return config;
    }

    private boolean isValidInternalDomain(String origin) {
        List<String> allowedOriginPatterns = corsProperties.getAllowedOriginPatterns();
        if (allowedOriginPatterns == null) {
            return false;
        }
        for (String pattern : allowedOriginPatterns) {
            if (PatternMatchUtils.simpleMatch(pattern, origin)) {
                return true;
            }
        }
        return false;
    }
}

package co.jinear.core.configuration;

import co.jinear.ratelimiter.config.RateLimitProperties;
import co.jinear.ratelimiter.filter.RateLimitingFilter;
import co.jinear.ratelimiter.resolver.ClientIpResolver;
import co.jinear.ratelimiter.resolver.DefaultClientIpResolver;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

@TestConfiguration
public class IntegrationTestConfiguration {

    @Bean
    public RateLimitingFilter rateLimitingFilter() {
        return new UnlimitedRateLimitingFilter();
    }

    @Bean
    public ClientIpResolver clientIpResolver() {
        RateLimitProperties rateLimitProperties = new RateLimitProperties();
        return new DefaultClientIpResolver(rateLimitProperties);
    }

    @Bean
    @Primary
    public FakeGoogleAuthClient fakeGoogleAuthClient() {
        return new FakeGoogleAuthClient();
    }
}

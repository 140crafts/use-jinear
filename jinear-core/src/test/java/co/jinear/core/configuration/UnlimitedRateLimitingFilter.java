package co.jinear.core.configuration;

import co.jinear.ratelimiter.filter.RateLimitingFilter;
import jakarta.servlet.http.HttpServletRequest;

public class UnlimitedRateLimitingFilter extends RateLimitingFilter {

    public UnlimitedRateLimitingFilter() {
        super(null, null);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return true;
    }
}

package co.jinear.core.validator.oauth;

import co.jinear.core.exception.NoAccessException;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Slf4j
@Component
public class GoogleOAuthStateValidator {

    public void validateStateTokenMatchesCookie(String stateToken, String stateCookieToken) {
        if (!checkStateTokenMatchesCookie(stateToken, stateCookieToken)) {
            log.warn("[GOOGLE_OAUTH] The state token does not match the state cookie of the browser.");
            throw new NoAccessException();
        }
    }

    private boolean checkStateTokenMatchesCookie(String stateToken, String stateCookieToken) {
        return StringUtils.isNotBlank(stateToken)
                && StringUtils.isNotBlank(stateCookieToken)
                && MessageDigest.isEqual(stateToken.getBytes(StandardCharsets.UTF_8), stateCookieToken.getBytes(StandardCharsets.UTF_8));
    }
}

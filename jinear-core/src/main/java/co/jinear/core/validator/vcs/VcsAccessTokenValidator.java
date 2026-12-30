package co.jinear.core.validator.vcs;

import co.jinear.core.exception.BusinessException;
import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

@Component
public class VcsAccessTokenValidator {

    private static final Pattern PRINTABLE_ASCII_WITHOUT_SPACES = Pattern.compile("[\\x21-\\x7E]{1,1024}");

    public void validateFormat(String accessToken) {
        if (!PRINTABLE_ASCII_WITHOUT_SPACES.matcher(accessToken).matches()) {
            throw new BusinessException("vcs.connection.token-malformed");
        }
    }
}

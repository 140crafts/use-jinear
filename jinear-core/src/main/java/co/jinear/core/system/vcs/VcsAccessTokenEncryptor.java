package co.jinear.core.system.vcs;

import co.jinear.core.exception.BusinessException;
import co.jinear.core.system.util.CryptoHelper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.security.GeneralSecurityException;

@Slf4j
@Component
public class VcsAccessTokenEncryptor {

    private static final String DERIVATION_LABEL = "jinear-vcs-access-token-key-v1:";

    private final String encryptionPassword;

    public VcsAccessTokenEncryptor(@Value("${jwt.secret}") String instanceSecret) {
        this.encryptionPassword = DERIVATION_LABEL + instanceSecret;
    }

    public String encrypt(String accessToken) {
        try {
            return CryptoHelper.encrypt(accessToken, encryptionPassword);
        } catch (GeneralSecurityException exception) {
            log.error("Encrypt vcs access token has failed.", exception);
            throw new BusinessException();
        }
    }
}

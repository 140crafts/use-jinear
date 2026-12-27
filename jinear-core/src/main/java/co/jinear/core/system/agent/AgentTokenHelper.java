package co.jinear.core.system.agent;

import co.jinear.core.system.RandomHelper;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Objects;

@Component
public class AgentTokenHelper {

    public static final String TOKEN_PREFIX = "jna_";

    public String generateToken() {
        return TOKEN_PREFIX + RandomHelper.generateUrlSafeToken();
    }

    public boolean isAgentToken(String token) {
        return Objects.nonNull(token) && token.startsWith(TOKEN_PREFIX);
    }

    public String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }
}

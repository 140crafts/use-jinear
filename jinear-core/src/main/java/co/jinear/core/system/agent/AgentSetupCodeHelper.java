package co.jinear.core.system.agent;

import co.jinear.core.config.properties.OauthProperties;
import co.jinear.core.model.vo.agent.AgentSetupCodePayloadVo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.HexFormat;

@Component
@RequiredArgsConstructor
public class AgentSetupCodeHelper {

    public static final String SETUP_CODE_PREFIX = "jna_setup_";
    public static final String CHECKSUM_SEPARATOR = ".";
    public static final int SETUP_CODE_VERSION = 1;
    private static final int CHECKSUM_BYTE_LENGTH = 4;

    private final OauthProperties oauthProperties;
    private final ObjectMapper objectMapper;

    public String buildSetupCode(String token) {
        AgentSetupCodePayloadVo payloadVo = new AgentSetupCodePayloadVo(SETUP_CODE_VERSION, oauthProperties.getIssuerUrl(), token);
        byte[] payloadJson = objectMapper.writeValueAsBytes(payloadVo);
        String encodedPayload = Base64.getUrlEncoder().withoutPadding().encodeToString(payloadJson);
        return SETUP_CODE_PREFIX + encodedPayload + CHECKSUM_SEPARATOR + checksumOf(encodedPayload);
    }

    public String checksumOf(String encodedPayload) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(encodedPayload.getBytes(StandardCharsets.US_ASCII));
            return HexFormat.of().formatHex(digest, 0, CHECKSUM_BYTE_LENGTH);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }
}

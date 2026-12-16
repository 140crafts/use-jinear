package co.jinear.core.service.client.apple.model;

import com.google.gson.Gson;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class IdTokenPayloadTest {

    private final Gson gson = new Gson();

    @Test
    void should_read_snake_case_claims_of_apple_id_token() {
        String idTokenJson = """
                {"sub": "apple-sub-1", "email": "user@privaterelay.appleid.com", "email_verified": true,
                 "at_hash": "hash-1", "auth_time": 1765000000, "nonce_supported": true}
                """;

        IdTokenPayload idTokenPayload = gson.fromJson(idTokenJson, IdTokenPayload.class);

        assertThat(idTokenPayload.getSub()).isEqualTo("apple-sub-1");
        assertThat(idTokenPayload.getEmail()).isEqualTo("user@privaterelay.appleid.com");
        assertThat(idTokenPayload.getEmailVerified()).isTrue();
        assertThat(idTokenPayload.getAtHash()).isEqualTo("hash-1");
        assertThat(idTokenPayload.getAuthTime()).isEqualTo(1765000000L);
        assertThat(idTokenPayload.getNonceSupported()).isTrue();
    }

    @Test
    void should_read_email_verified_when_apple_sends_it_as_text() {
        IdTokenPayload verifiedPayload = gson.fromJson("{\"email_verified\": \"true\"}", IdTokenPayload.class);
        IdTokenPayload notVerifiedPayload = gson.fromJson("{\"email_verified\": \"false\"}", IdTokenPayload.class);

        assertThat(verifiedPayload.getEmailVerified()).isTrue();
        assertThat(notVerifiedPayload.getEmailVerified()).isFalse();
    }
}

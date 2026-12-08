package co.jinear.core.converter.account;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.entity.account.AppleUser;
import co.jinear.core.service.client.apple.model.IdTokenPayload;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class IdTokenPayloadToAppleUserConverterTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String APPLE_SUB = "apple-sub-1";
    private static final String APPLE_EMAIL = "user@privaterelay.appleid.com";

    private final IdTokenPayloadToAppleUserConverter idTokenPayloadToAppleUserConverter = Mappers.getMapper(IdTokenPayloadToAppleUserConverter.class);

    @Test
    void should_map_apple_sub_email_and_account() {
        IdTokenPayload idTokenPayload = new IdTokenPayload();
        idTokenPayload.setSub(APPLE_SUB);
        idTokenPayload.setEmail(APPLE_EMAIL);

        AppleUser appleUser = idTokenPayloadToAppleUserConverter.map(idTokenPayload, ACCOUNT_ID);

        assertThat(appleUser.getExternalAppleId()).isEqualTo(APPLE_SUB);
        assertThat(appleUser.getAppleMail()).isEqualTo(APPLE_EMAIL);
        assertThat(appleUser.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(appleUser.getAppleUserId()).isNull();
    }
}

package co.jinear.core.system.vcs;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.system.util.CryptoHelper;
import org.junit.jupiter.api.Test;

import java.security.GeneralSecurityException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class VcsAccessTokenEncryptorTest extends BaseTest {

    private static final String ACCESS_TOKEN = "glpat-token";

    @Test
    void should_encrypt_with_a_key_of_this_instance() throws GeneralSecurityException {
        String encrypted = new VcsAccessTokenEncryptor("instance-secret").encrypt(ACCESS_TOKEN);

        assertThat(encrypted).doesNotContain(ACCESS_TOKEN);
        assertThat(CryptoHelper.decrypt(encrypted, "jinear-vcs-access-token-key-v1:instance-secret")).isEqualTo(ACCESS_TOKEN);
    }

    @Test
    void should_not_be_readable_with_the_secret_of_another_instance() {
        String encrypted = new VcsAccessTokenEncryptor("instance-secret").encrypt(ACCESS_TOKEN);

        assertThatThrownBy(() -> CryptoHelper.decrypt(encrypted, "jinear-vcs-access-token-key-v1:another-secret"))
                .isInstanceOf(GeneralSecurityException.class);
    }
}

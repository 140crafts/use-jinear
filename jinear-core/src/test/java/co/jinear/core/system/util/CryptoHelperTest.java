package co.jinear.core.system.util;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import org.junit.jupiter.api.Test;

import javax.crypto.AEADBadTagException;
import javax.crypto.SecretKey;
import java.security.GeneralSecurityException;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CryptoHelperTest extends BaseTest {

    @Test
    void should_decrypt_what_was_encrypted_with_the_default_secret() {
        String encrypted = CryptoHelper.encrypt("secret text with unicode: çğş");

        assertThat(CryptoHelper.decrypt(encrypted)).isEqualTo("secret text with unicode: çğş");
    }

    @Test
    void should_not_put_the_plain_text_in_the_cipher_text() {
        String encrypted = CryptoHelper.encrypt("plain-value");

        assertThat(encrypted).doesNotContain("plain-value");
        assertThat(new String(Base64.getDecoder().decode(encrypted))).doesNotContain("plain-value");
    }

    @Test
    void should_produce_a_different_cipher_text_each_time() {
        String first = CryptoHelper.encrypt("same");
        String second = CryptoHelper.encrypt("same");

        assertThat(first).isNotEqualTo(second);
    }

    @Test
    void should_encrypt_an_empty_text() {
        String encrypted = CryptoHelper.encrypt("");

        assertThat(CryptoHelper.decrypt(encrypted)).isEmpty();
    }

    @Test
    void should_decrypt_with_the_same_password_only() throws GeneralSecurityException {
        String encrypted = CryptoHelper.encrypt("value", "password-one");

        assertThat(CryptoHelper.decrypt(encrypted, "password-one")).isEqualTo("value");
        assertThatThrownBy(() -> CryptoHelper.decrypt(encrypted, "password-two"))
                .isInstanceOf(AEADBadTagException.class);
    }

    @Test
    void should_refuse_a_tampered_cipher_text() {
        String encrypted = CryptoHelper.encrypt("value");
        byte[] bytes = Base64.getDecoder().decode(encrypted);
        bytes[bytes.length - 1] = (byte) (bytes[bytes.length - 1] ^ 1);
        String tampered = Base64.getEncoder().encodeToString(bytes);

        assertThatThrownBy(() -> CryptoHelper.decrypt(tampered)).isInstanceOf(BusinessException.class);
    }

    @Test
    void should_throw_business_exception_for_text_that_is_not_base64() {
        assertThatThrownBy(() -> CryptoHelper.decrypt("not base64 !!")).isInstanceOf(BusinessException.class);
    }

    @Test
    void should_throw_business_exception_for_a_cipher_text_that_is_too_short() {
        String tooShort = Base64.getEncoder().encodeToString(new byte[4]);

        assertThatThrownBy(() -> CryptoHelper.decrypt(tooShort)).isInstanceOf(BusinessException.class);
    }

    @Test
    void should_throw_business_exception_when_the_text_to_encrypt_is_null() {
        assertThatThrownBy(() -> CryptoHelper.encrypt(null)).isInstanceOf(BusinessException.class);
    }

    @Test
    void should_generate_random_nonces_of_the_requested_length() {
        byte[] first = CryptoUtils.getRandomNonce(12);
        byte[] second = CryptoUtils.getRandomNonce(12);

        assertThat(first).hasSize(12);
        assertThat(second).hasSize(12);
        assertThat(first).isNotEqualTo(second);
    }

    @Test
    void should_derive_the_same_key_from_the_same_password_and_salt() throws GeneralSecurityException {
        byte[] salt = new byte[16];

        SecretKey first = CryptoUtils.getAESKeyFromPassword("password".toCharArray(), salt);
        SecretKey second = CryptoUtils.getAESKeyFromPassword("password".toCharArray(), salt);

        assertThat(first.getEncoded()).hasSize(32).isEqualTo(second.getEncoded());
        assertThat(first.getAlgorithm()).isEqualTo("AES");
    }

    @Test
    void should_derive_a_different_key_from_a_different_salt() throws GeneralSecurityException {
        byte[] saltOne = new byte[16];
        byte[] saltTwo = new byte[16];
        saltTwo[0] = 1;

        SecretKey first = CryptoUtils.getAESKeyFromPassword("password".toCharArray(), saltOne);
        SecretKey second = CryptoUtils.getAESKeyFromPassword("password".toCharArray(), saltTwo);

        assertThat(first.getEncoded()).isNotEqualTo(second.getEncoded());
    }

    @Test
    void should_generate_an_aes_key_of_the_requested_size() throws GeneralSecurityException {
        SecretKey key = CryptoUtils.getAESKey(128);

        assertThat(key.getEncoded()).hasSize(16);
        assertThat(key.getAlgorithm()).isEqualTo("AES");
    }

    @Test
    void should_format_bytes_as_lowercase_hex() {
        assertThat(CryptoUtils.hex(new byte[]{0, 15, 16, (byte) 255})).isEqualTo("000f10ff");
    }

    @Test
    void should_format_hex_in_blocks() {
        String blocks = CryptoUtils.hexWithBlockSize(new byte[]{1, 2, 3, 4, 5}, 2);

        assertThat(blocks).isEqualTo("[0102, 0304, 05]");
    }

    @Test
    void should_format_an_empty_array_as_an_empty_hex_and_an_empty_list() {
        assertThat(CryptoUtils.hex(new byte[0])).isEmpty();
        assertThat(CryptoUtils.hexWithBlockSize(new byte[0], 4)).isEqualTo("[]");
    }
}

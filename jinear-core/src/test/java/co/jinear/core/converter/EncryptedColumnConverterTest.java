package co.jinear.core.converter;

import co.jinear.core.configuration.BaseTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class EncryptedColumnConverterTest extends BaseTest {

    private static final String PLAIN_TOKEN = "ya29.plain-access-token";

    private EncryptedColumnConverter encryptedColumnConverter;

    @BeforeEach
    void setUp() {
        encryptedColumnConverter = new EncryptedColumnConverter();
    }

    @Test
    void should_return_a_different_value_when_converting_to_database_column() {
        String encrypted = encryptedColumnConverter.convertToDatabaseColumn(PLAIN_TOKEN);

        assertThat(encrypted).isNotBlank();
        assertThat(encrypted).doesNotContain(PLAIN_TOKEN);
    }

    @Test
    void should_return_the_plain_value_when_round_tripping() {
        String encrypted = encryptedColumnConverter.convertToDatabaseColumn(PLAIN_TOKEN);
        String decrypted = encryptedColumnConverter.convertToEntityAttribute(encrypted);

        assertThat(decrypted).isEqualTo(PLAIN_TOKEN);
    }

    @Test
    void should_return_null_when_plain_value_is_null() {
        String encrypted = encryptedColumnConverter.convertToDatabaseColumn(null);

        assertThat(encrypted).isNull();
    }

    @Test
    void should_return_null_when_encrypted_value_is_null() {
        String decrypted = encryptedColumnConverter.convertToEntityAttribute(null);

        assertThat(decrypted).isNull();
    }
}

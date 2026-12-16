package co.jinear.core.validator.common;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ColorValidatorTest extends BaseTest {

    private ColorValidator colorValidator;

    @BeforeEach
    void setUp() {
        colorValidator = new ColorValidator();
    }

    @ParameterizedTest
    @ValueSource(strings = {"FF6600", "ff6600", "0000fF", "123456"})
    void should_accept_six_hex_digits(String color) {
        colorValidator.validateHexColorIfPresent(color);
    }

    @ParameterizedTest
    @NullAndEmptySource
    void should_accept_absent_color(String color) {
        colorValidator.validateHexColorIfPresent(color);
    }

    @ParameterizedTest
    @ValueSource(strings = {"ZZZZZZ", "GGGGGG", "#FF6600", "FFF", "FFFFF", "FF66001", " ", "FF 600"})
    void should_refuse_anything_else(String color) {
        assertThatThrownBy(() -> colorValidator.validateHexColorIfPresent(color))
                .isInstanceOf(BusinessException.class)
                .hasMessage("common.error.invalid-color");
    }
}

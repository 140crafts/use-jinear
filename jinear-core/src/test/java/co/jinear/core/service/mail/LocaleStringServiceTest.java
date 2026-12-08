package co.jinear.core.service.mail;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.entity.LocaleString;
import co.jinear.core.model.enumtype.localestring.LocaleStringType;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.repository.LocaleStringRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

class LocaleStringServiceTest extends BaseTest {

    private static final String TURKISH_VALUE = "Giris kodu";
    private static final String ENGLISH_VALUE = "Login code";

    @Mock
    private LocaleStringRepository localeStringRepository;

    private LocaleStringService localeStringService;

    @BeforeEach
    void setUp() {
        localeStringService = new LocaleStringService(localeStringRepository);
    }

    @Test
    void should_retrieve_string_in_requested_locale() {
        when(localeStringRepository.findByStringTypeAndLocaleAndPassiveIdIsNull(LocaleStringType.LOGIN_MAIL_TITLE, LocaleType.TR)).thenReturn(Optional.of(buildLocaleString(TURKISH_VALUE)));

        String value = localeStringService.retrieveLocalString(LocaleStringType.LOGIN_MAIL_TITLE, LocaleType.TR);

        assertThat(value).isEqualTo(TURKISH_VALUE);
    }

    @Test
    void should_retrieve_english_string_when_locale_is_missing() {
        when(localeStringRepository.findByStringTypeAndLocaleAndPassiveIdIsNull(LocaleStringType.LOGIN_MAIL_TITLE, LocaleType.EN)).thenReturn(Optional.of(buildLocaleString(ENGLISH_VALUE)));

        String value = localeStringService.retrieveLocalString(LocaleStringType.LOGIN_MAIL_TITLE, null);

        assertThat(value).isEqualTo(ENGLISH_VALUE);
    }

    @Test
    void should_throw_not_found_when_string_does_not_exist() {
        when(localeStringRepository.findByStringTypeAndLocaleAndPassiveIdIsNull(LocaleStringType.LOGIN_MAIL_TITLE, LocaleType.TR)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> localeStringService.retrieveLocalString(LocaleStringType.LOGIN_MAIL_TITLE, LocaleType.TR))
                .isInstanceOf(NotFoundException.class);
    }

    private LocaleString buildLocaleString(String value) {
        LocaleString localeString = new LocaleString();
        localeString.setValue(value);
        return localeString;
    }
}

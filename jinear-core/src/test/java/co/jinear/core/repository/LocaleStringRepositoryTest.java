package co.jinear.core.repository;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.LocaleString;
import co.jinear.core.model.enumtype.localestring.LocaleStringType;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.jdbc.Sql;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/auth_locale_string_repository_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/auth_locale_string_repository_revert.sql")
class LocaleStringRepositoryTest extends BaseJpaTest {

    @Autowired
    private LocaleStringRepository localeStringRepository;

    @Test
    void should_find_string_of_requested_locale() {
        Optional<LocaleString> english = localeStringRepository.findByStringTypeAndLocaleAndPassiveIdIsNull(LocaleStringType.LOGIN_MAIL_TITLE, LocaleType.EN);
        Optional<LocaleString> turkish = localeStringRepository.findByStringTypeAndLocaleAndPassiveIdIsNull(LocaleStringType.LOGIN_MAIL_TITLE, LocaleType.TR);

        assertThat(english).map(LocaleString::getValue).contains("jpa title en");
        assertThat(turkish).map(LocaleString::getValue).contains("jpa title tr");
    }

    @Test
    void should_not_find_passive_string() {
        Optional<LocaleString> passive = localeStringRepository.findByStringTypeAndLocaleAndPassiveIdIsNull(LocaleStringType.LOGIN_MAIL_TEXT, LocaleType.EN);

        assertThat(passive).isEmpty();
    }
}

package co.jinear.core.repository.richtext;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.richtext.RichTextVersion;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.jdbc.Sql;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/rich_text_jpa_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/rich_text_jpa_revert.sql")
class RichTextVersionRepositoryTest extends BaseJpaTest {

    private static final String RICH_TEXT_ID = "jpa-rich-text";
    private static final String ACCOUNT_ID = "jpa-account-owner";
    private static final String SESSION_INFO_ID = "jpa-session-1";

    @Autowired
    private RichTextVersionRepository richTextVersionRepository;

    @Test
    void should_find_latest_active_version_of_the_rich_text() {
        Optional<RichTextVersion> latest = richTextVersionRepository.findFirstByRichTextIdAndPassiveIdIsNullOrderByCreatedDateDesc(RICH_TEXT_ID);

        assertThat(latest).map(RichTextVersion::getRichTextVersionId).contains("jpa-rich-text-version-3");
    }

    @Test
    void should_find_latest_active_version_of_the_session_created_after_the_window_start() {
        Date windowStart = toDate(LocalDateTime.of(2026, 1, 6, 10, 1));

        Optional<RichTextVersion> openVersion = richTextVersionRepository.findFirstByRichTextIdAndAccountIdAndSessionInfoIdAndCreatedDateAfterAndPassiveIdIsNullOrderByCreatedDateDesc(RICH_TEXT_ID, ACCOUNT_ID, SESSION_INFO_ID, windowStart);

        assertThat(openVersion).map(RichTextVersion::getRichTextVersionId).contains("jpa-rich-text-version-2");
    }

    @Test
    void should_find_no_open_version_when_the_session_has_no_active_version_in_the_window() {
        Date windowStart = toDate(LocalDateTime.of(2026, 1, 6, 10, 5));

        Optional<RichTextVersion> openVersion = richTextVersionRepository.findFirstByRichTextIdAndAccountIdAndSessionInfoIdAndCreatedDateAfterAndPassiveIdIsNullOrderByCreatedDateDesc(RICH_TEXT_ID, ACCOUNT_ID, SESSION_INFO_ID, windowStart);

        assertThat(openVersion).isEmpty();
    }

    @Test
    void should_find_active_version_only_inside_its_own_rich_text() {
        Optional<RichTextVersion> own = richTextVersionRepository.findByRichTextVersionIdAndRichTextIdAndPassiveIdIsNull("jpa-rich-text-version-1", RICH_TEXT_ID);
        Optional<RichTextVersion> otherRichText = richTextVersionRepository.findByRichTextVersionIdAndRichTextIdAndPassiveIdIsNull("jpa-rich-text-version-other", RICH_TEXT_ID);
        Optional<RichTextVersion> deleted = richTextVersionRepository.findByRichTextVersionIdAndRichTextIdAndPassiveIdIsNull("jpa-rich-text-version-deleted", RICH_TEXT_ID);

        assertThat(own).isPresent();
        assertThat(otherRichText).isEmpty();
        assertThat(deleted).isEmpty();
    }

    @Test
    void should_retrieve_active_versions_newest_first_in_pages() {
        Page<RichTextVersion> firstPage = richTextVersionRepository.findAllByRichTextIdAndPassiveIdIsNullOrderByCreatedDateDesc(RICH_TEXT_ID, PageRequest.of(0, 2));

        assertThat(firstPage.getContent())
                .extracting(RichTextVersion::getRichTextVersionId)
                .containsExactly("jpa-rich-text-version-3", "jpa-rich-text-version-2");
        assertThat(firstPage.getTotalElements()).isEqualTo(3L);
    }

    private Date toDate(LocalDateTime localDateTime) {
        return Date.from(localDateTime.atZone(ZoneId.systemDefault()).toInstant());
    }
}

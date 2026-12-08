package co.jinear.core.repository.richtext;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.richtext.RichTextUpdate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/rich_text_jpa_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/rich_text_jpa_revert.sql")
class RichTextUpdateRepositoryTest extends BaseJpaTest {

    private static final String RICH_TEXT_ID = "jpa-rich-text";

    @Autowired
    private RichTextUpdateRepository richTextUpdateRepository;

    @Test
    void should_retrieve_updates_after_the_given_seq_in_seq_order() {
        List<RichTextUpdate> updates = richTextUpdateRepository.findByRichTextIdAndSeqGreaterThanOrderBySeqAsc(RICH_TEXT_ID, 1L);

        assertThat(updates)
                .extracting(RichTextUpdate::getSeq)
                .containsExactly(2L, 3L);
    }

    @Test
    void should_retrieve_every_update_from_seq_zero() {
        List<RichTextUpdate> updates = richTextUpdateRepository.findByRichTextIdAndSeqGreaterThanOrderBySeqAsc(RICH_TEXT_ID, 0L);

        assertThat(updates)
                .extracting(RichTextUpdate::getRichTextUpdateId)
                .containsExactly("jpa-rich-text-update-1", "jpa-rich-text-update-2", "jpa-rich-text-update-3");
    }

    @Test
    void should_delete_updates_up_to_and_including_the_seq_of_the_rich_text_only() {
        richTextUpdateRepository.deleteByRichTextIdAndSeqLessThanEqual(RICH_TEXT_ID, 2L);

        List<RichTextUpdate> remaining = richTextUpdateRepository.findByRichTextIdAndSeqGreaterThanOrderBySeqAsc(RICH_TEXT_ID, 0L);
        List<RichTextUpdate> otherRichTextUpdates = richTextUpdateRepository.findByRichTextIdAndSeqGreaterThanOrderBySeqAsc("jpa-rich-text-task", 0L);
        assertThat(remaining)
                .extracting(RichTextUpdate::getSeq)
                .containsExactly(3L);
        assertThat(otherRichTextUpdates)
                .extracting(RichTextUpdate::getRichTextUpdateId)
                .containsExactly("jpa-rich-text-update-other");
    }
}

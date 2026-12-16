package co.jinear.core.repository;

import co.jinear.core.configuration.BaseJpaTest;
import co.jinear.core.model.entity.richtext.RichText;
import co.jinear.core.model.enumtype.richtext.RichTextFormat;
import co.jinear.core.model.enumtype.richtext.RichTextType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.jdbc.Sql;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD, scripts = "classpath:sql/rich_text_jpa_add.sql")
@Sql(executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD, scripts = "classpath:sql/rich_text_jpa_revert.sql")
class RichTextRepositoryTest extends BaseJpaTest {

    @Autowired
    private RichTextRepository richTextRepository;

    @Test
    void should_find_rich_text_including_deleted_ones() {
        Optional<RichText> deleted = richTextRepository.findByRichTextId("jpa-rich-text-deleted");

        assertThat(deleted).map(RichText::getPassiveId).contains("jpa-passive");
    }

    @Test
    void should_find_only_active_rich_text_with_its_crdt_state() {
        Optional<RichText> active = richTextRepository.findByRichTextIdAndPassiveIdIsNull("jpa-rich-text");
        Optional<RichText> deleted = richTextRepository.findByRichTextIdAndPassiveIdIsNull("jpa-rich-text-deleted");

        assertThat(active).isPresent();
        assertThat(active.get().getFormat()).isEqualTo(RichTextFormat.CRDT);
        assertThat(active.get().getUpdateSeq()).isEqualTo(3L);
        assertThat(active.get().getYjsState()).containsExactly(0, 0);
        assertThat(deleted).isEmpty();
    }

    @Test
    void should_find_active_rich_text_of_related_object_by_type() {
        Optional<RichText> noteBody = richTextRepository.findByRelatedObjectIdAndTypeAndPassiveIdIsNull("jpa-note-a", RichTextType.NOTE);
        Optional<RichText> taskBody = richTextRepository.findByRelatedObjectIdAndTypeAndPassiveIdIsNull("jpa-task-a", RichTextType.TASK_DETAIL);
        Optional<RichText> wrongType = richTextRepository.findByRelatedObjectIdAndTypeAndPassiveIdIsNull("jpa-note-a", RichTextType.TASK_DETAIL);
        Optional<RichText> deletedBody = richTextRepository.findByRelatedObjectIdAndTypeAndPassiveIdIsNull("jpa-note-b", RichTextType.NOTE);

        assertThat(noteBody).map(RichText::getRichTextId).contains("jpa-rich-text");
        assertThat(taskBody).map(RichText::getRichTextId).contains("jpa-rich-text-task");
        assertThat(wrongType).isEmpty();
        assertThat(deletedBody).isEmpty();
    }
}

package co.jinear.core.model.vo.note.change;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.note.NoteEditRejectedException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReplaceTextBodyChangeTest extends BaseTest {

    private static final String TEXT_MATCH_COUNT_MESSAGE = "note.error.edit.text-match-count";

    @Test
    void should_replace_the_only_match() {
        ReplaceTextBodyChange replaceTextBodyChange = new ReplaceTextBodyChange("two", "TWO");

        String html = replaceTextBodyChange.apply("<p>one two</p>");

        assertThat(html).isEqualTo("<p>one TWO</p>");
    }

    @Test
    void should_throw_exception_when_text_has_no_match() {
        ReplaceTextBodyChange replaceTextBodyChange = new ReplaceTextBodyChange("a", "b");

        assertThatThrownBy(() -> replaceTextBodyChange.apply("<p>x</p>"))
                .isInstanceOf(NoteEditRejectedException.class)
                .hasMessage(TEXT_MATCH_COUNT_MESSAGE)
                .extracting("arguments")
                .isEqualTo(new Object[]{0});
    }

    @Test
    void should_throw_exception_when_text_has_many_matches() {
        ReplaceTextBodyChange replaceTextBodyChange = new ReplaceTextBodyChange("a", "b");

        assertThatThrownBy(() -> replaceTextBodyChange.apply("<p>a a</p>"))
                .isInstanceOf(NoteEditRejectedException.class)
                .hasMessage(TEXT_MATCH_COUNT_MESSAGE)
                .extracting("arguments")
                .isEqualTo(new Object[]{2});
    }
}

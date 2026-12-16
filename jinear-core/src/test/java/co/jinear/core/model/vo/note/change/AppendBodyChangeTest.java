package co.jinear.core.model.vo.note.change;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.note.NoteAppendPosition;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AppendBodyChangeTest extends BaseTest {

    private static final String CURRENT_HTML = "<p>a</p>";
    private static final String APPENDED_HTML = "<p>b</p>";

    @Test
    void should_append_at_the_end_when_position_is_not_given() {
        AppendBodyChange appendBodyChange = new AppendBodyChange(APPENDED_HTML, null);

        String html = appendBodyChange.apply(CURRENT_HTML);

        assertThat(html).isEqualTo("<p>a</p><p>b</p>");
    }

    @Test
    void should_append_at_the_end_when_position_is_end() {
        AppendBodyChange appendBodyChange = new AppendBodyChange(APPENDED_HTML, NoteAppendPosition.END);

        String html = appendBodyChange.apply(CURRENT_HTML);

        assertThat(html).isEqualTo("<p>a</p><p>b</p>");
    }

    @Test
    void should_prepend_when_position_is_start() {
        AppendBodyChange appendBodyChange = new AppendBodyChange(APPENDED_HTML, NoteAppendPosition.START);

        String html = appendBodyChange.apply(CURRENT_HTML);

        assertThat(html).isEqualTo("<p>b</p><p>a</p>");
    }
}

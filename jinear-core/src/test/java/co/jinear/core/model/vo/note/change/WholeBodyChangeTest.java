package co.jinear.core.model.vo.note.change;

import co.jinear.core.configuration.BaseTest;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class WholeBodyChangeTest extends BaseTest {

    @Test
    void should_replace_the_whole_body() {
        WholeBodyChange wholeBodyChange = new WholeBodyChange("<p>new</p>");

        String html = wholeBodyChange.apply("<p>old</p>");

        assertThat(html).isEqualTo("<p>new</p>");
    }
}

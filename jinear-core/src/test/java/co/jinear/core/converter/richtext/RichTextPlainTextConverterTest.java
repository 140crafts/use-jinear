package co.jinear.core.converter.richtext;

import co.jinear.core.configuration.BaseTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RichTextPlainTextConverterTest extends BaseTest {

    private RichTextPlainTextConverter richTextPlainTextConverter;

    @BeforeEach
    void setUp() {
        richTextPlainTextConverter = new RichTextPlainTextConverter();
    }

    @Test
    void should_turn_blocks_and_list_items_into_lines_and_decode_entities() {
        String html = "<h1>Plan</h1><p>Tom&#39;s <strong>first</strong> step<br>second line</p><ul><li><p>one</p></li><li><p>two &amp; three</p></li></ul>";

        String text = richTextPlainTextConverter.toPlainText(html);

        assertThat(text).isEqualTo("Plan\nTom's first step\nsecond line\n- one\n- two & three");
    }

    @Test
    void should_keep_the_username_of_a_mention() {
        String html = "<p>Hi <span data-account-id=\"01gp94s0sk9q4g8g3m9jpsvd0t\" data-type=\"mention\">&#64;ada</span>, thanks</p>";

        String text = richTextPlainTextConverter.toPlainText(html);

        assertThat(text).isEqualTo("Hi @ada, thanks");
    }

    @Test
    void should_keep_ordered_list_numbers_from_the_start_attribute() {
        String html = "<ol><li><p>first</p></li><li><p>second</p></li></ol><ol start=\"4\"><li><p>fourth</p></li></ol>";

        String text = richTextPlainTextConverter.toPlainText(html);

        assertThat(text).isEqualTo("1. first\n2. second\n4. fourth");
    }

    @Test
    void should_keep_task_item_checked_state_on_one_line() {
        String html = "<ul data-type=\"taskList\">"
                      + "<li data-checked=\"true\" data-type=\"taskItem\"><label><input type=\"checkbox\" checked><span></span></label><div><p>done okapi</p></div></li>"
                      + "<li data-checked=\"false\" data-type=\"taskItem\"><div><p>open okapi</p></div></li></ul>";

        String text = richTextPlainTextConverter.toPlainText(html);

        assertThat(text).isEqualTo("[x] done okapi\n[ ] open okapi");
    }

    @Test
    void should_keep_link_url_once_and_give_nested_lists_their_own_lines() {
        String html = "<p>See <a href=\"https://jinear.co/docs\">the docs</a> and <a href=\"https://jinear.co\">https://jinear.co</a></p>"
                      + "<ul><li><p>outer</p><ul><li><p>inner</p></li></ul></li></ul>";

        String text = richTextPlainTextConverter.toPlainText(html);

        assertThat(text).isEqualTo("See the docs (https://jinear.co/docs) and https://jinear.co\n- outer\n- inner");
    }

    @Test
    void should_turn_each_table_row_into_one_line_with_separated_cells() {
        String html = "<p>Before</p><table><colgroup><col><col></colgroup><tbody>"
                      + "<tr><th colspan=\"1\" rowspan=\"1\"><p>Col A</p></th><th colspan=\"1\" rowspan=\"1\"><p>Col B</p></th></tr>"
                      + "<tr><td><p>a1</p></td><td><p>b1</p></td></tr>"
                      + "<tr><td><p>a2</p></td><td><p>b2</p></td></tr>"
                      + "</tbody></table><p>After</p>";

        String text = richTextPlainTextConverter.toPlainText(html);

        assertThat(text).isEqualTo("Before\nCol A | Col B\na1 | b1\na2 | b2\nAfter");
    }

    @Test
    void should_keep_a_cell_with_several_paragraphs_or_a_link_in_its_row() {
        String html = "<table><tbody><tr>"
                      + "<td><p>first</p><p>second<br>third</p></td>"
                      + "<td><p><a href=\"https://jinear.co/docs\">docs</a></p></td>"
                      + "<td><p></p></td>"
                      + "</tr></tbody></table>";

        String text = richTextPlainTextConverter.toPlainText(html);

        assertThat(text).isEqualTo("first second third | docs (https://jinear.co/docs) |");
    }

    @Test
    void should_give_an_empty_string_for_a_null_body() {
        String text = richTextPlainTextConverter.toPlainText(null);

        assertThat(text).isEmpty();
    }

    @Test
    void should_give_an_empty_string_for_a_blank_body() {
        String text = richTextPlainTextConverter.toPlainText("  ");

        assertThat(text).isEmpty();
    }
}

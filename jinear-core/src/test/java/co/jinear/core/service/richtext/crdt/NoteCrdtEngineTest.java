package co.jinear.core.service.richtext.crdt;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.note.NoteCrdtException;
import co.jinear.core.model.dto.note.NoteContentDto;
import co.jinear.core.model.dto.note.NoteCrdtResultDto;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

class NoteCrdtEngineTest extends BaseTest {

    private static final String EMPTY_DOC = "AAA=";
    private static final JsonMapper JSON_MAPPER = JsonMapper.builderWithJackson2Defaults().build();
    private static final int CONTEXT_COUNT = 2;
    private static final String EMPTY_DOC_STATES = "[\"AAA=\"]";

    private static NoteCrdtContextPool sharedContextPool;

    @Mock
    private NoteCrdtContextPool noteCrdtContextPool;

    private NoteCrdtEngine noteCrdtEngine;

    @BeforeAll
    static void startContextPool() {
        sharedContextPool = new NoteCrdtContextPool();
        warmUpEveryContext();
    }

    @AfterAll
    static void stopContextPool() {
        sharedContextPool.close();
    }

    @BeforeEach
    void setUp() {
        noteCrdtEngine = new NoteCrdtEngine(
                sharedContextPool,
                JSON_MAPPER
        );
    }

    @Test
    void should_create_and_read_title_and_body() {
        List<String> emptyStates = List.of(EMPTY_DOC);
        List<String> states = apply(emptyStates, "<p>Hello <strong>world</strong></p>", "Plan");

        NoteContentDto content = noteCrdtEngine.read(states);

        assertThat(content.getTitle()).isEqualTo("Plan");
        assertThat(content.getHtml()).isEqualTo("<p>Hello <strong>world</strong></p>");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "<h2>Heading</h2><p>text</p>",
            "<p><strong>b</strong> <em>i</em> <u>u</u> <s>s</s> <code>c</code></p>",
            "<p><a target=\"_blank\" rel=\"noopener noreferrer nofollow\" href=\"https://jinear.co\">link</a></p>",
            "<ul><li><p>one</p></li><li><p>two</p></li></ul>",
            "<ol><li><p>one</p></li></ol>",
            "<ul data-type=\"taskList\"><li data-checked=\"true\" data-type=\"taskItem\"><label><input type=\"checkbox\" checked=\"checked\"><span></span></label><div><p>done</p></div></li></ul>",
            "<pre><code class=\"language-java\">int a = 1;</code></pre>",
            "<blockquote><p>quote</p></blockquote>",
            "<hr>",
            "<img src=\"https://jinear.co/a.png\">",
            "<table><tbody><tr><th colspan=\"1\" rowspan=\"1\"><p>h</p></th></tr><tr><td colspan=\"1\" rowspan=\"1\"><p>c</p></td></tr></tbody></table>",
            "<p>a &amp; b &lt; c</p>",
            "<p>Hi <span data-account-id=\"01gp94s0sk9q4g8g3m9jpsvd0t\" data-type=\"mention\">@ada</span>, thanks</p>"
    })
    void should_parse_rendered_body_back_without_any_change(String html) {
        List<String> emptyStates = List.of(EMPTY_DOC);
        List<String> states = apply(emptyStates, html, null);
        NoteContentDto content = noteCrdtEngine.read(states);
        String rendered = content.getHtml();

        NoteCrdtResultDto roundTrip = noteCrdtEngine.edit(states, rendered, null);

        assertThat(roundTrip.isChanged()).isFalse();
    }

    @Test
    void should_keep_a_mention_when_another_part_of_the_note_is_edited() {
        List<String> emptyStates = List.of(EMPTY_DOC);
        String mention = "<span data-type=\"mention\" data-account-id=\"01gp94s0sk9q4g8g3m9jpsvd0t\">@ada</span>";
        List<String> states = apply(emptyStates, "<p>Hi " + mention + "</p><p>one</p>", null);
        List<String> edited = apply(states, "<p>Hi " + mention + "</p><p>two</p>", null);

        NoteContentDto content = noteCrdtEngine.read(edited);

        assertThat(content.getHtml()).isEqualTo("<p>Hi " + mention + "</p><p>two</p>");
    }

    @Test
    void should_remove_scripts_and_event_handlers_at_parse() {
        List<String> emptyStates = List.of(EMPTY_DOC);
        List<String> states = apply(emptyStates, "<p onclick=\"x()\">safe</p><script>x()</script>", null);

        NoteContentDto content = noteCrdtEngine.read(states);

        assertThat(content.getHtml()).isEqualTo("<p>safe</p>");
    }

    @Test
    void should_keep_a_concurrent_change_the_edit_did_not_see() {
        List<String> emptyStates = List.of(EMPTY_DOC);
        List<String> base = apply(emptyStates, "<p>first</p><p>second</p>", "T");
        NoteCrdtResultDto theirs = noteCrdtEngine.edit(base, "<p>first THEIRS</p><p>second</p>", null);
        NoteCrdtResultDto ours = noteCrdtEngine.edit(base, "<p>first</p><p>second OURS</p>", null);
        List<String> withTheirs = plus(base, theirs);
        List<String> merged = plus(withTheirs, ours);

        NoteContentDto content = noteCrdtEngine.read(merged);

        assertThat(content.getHtml()).isEqualTo("<p>first THEIRS</p><p>second OURS</p>");
    }

    @Test
    void should_report_no_change_on_a_note_that_has_deletions() {
        List<String> emptyStates = List.of(EMPTY_DOC);
        List<String> base = apply(emptyStates, "<p>one</p><p>two</p>", null);
        List<String> deleted = apply(base, "<p>one</p>", null);

        NoteCrdtResultDto same = noteCrdtEngine.edit(deleted, "<p>one</p>", null);

        assertThat(same.isChanged()).isFalse();
    }

    @Test
    void should_edit_a_large_note_inside_the_statement_limit() {
        String paragraphs = IntStream.range(0, 2000)
                .mapToObj(index -> "<p>paragraph " + index + "</p>")
                .collect(Collectors.joining());
        List<String> emptyStates = List.of(EMPTY_DOC);
        List<String> states = apply(emptyStates, paragraphs, null);

        NoteCrdtResultDto edited = noteCrdtEngine.edit(states, paragraphs + "<p>end</p>", null);

        assertThat(edited.isChanged()).isTrue();
    }

    @Test
    void should_run_on_many_threads() {
        List<List<String>> statesOfEveryDocument = IntStream.range(0, 8)
                .mapToObj(this::writeSingleParagraph)
                .toList();

        List<CompletableFuture<String>> calls = statesOfEveryDocument.stream()
                .map(this::readHtmlAsync)
                .toList();

        List<String> results = calls.stream()
                .map(CompletableFuture::join)
                .toList();

        List<String> expected = IntStream.range(0, 8)
                .mapToObj(index -> "<p>" + index + "</p>")
                .toList();
        assertThat(results).containsExactlyInAnyOrderElementsOf(expected);
    }

    @Test
    void should_reject_corrupt_state_and_stay_usable() {
        List<String> corruptStates = List.of("//////////8=");
        List<String> emptyStates = List.of(EMPTY_DOC);

        assertThatThrownBy(() -> noteCrdtEngine.read(corruptStates))
                .isInstanceOf(NoteCrdtException.class);

        NoteContentDto content = noteCrdtEngine.read(emptyStates);
        assertThat(content.getTitle()).isEmpty();
    }

    @Test
    void should_send_serialized_states_html_and_title_to_the_edit_function() {
        NoteCrdtEngine engineWithMockedPool = new NoteCrdtEngine(noteCrdtContextPool, JSON_MAPPER);
        List<String> states = List.of(EMPTY_DOC, "AQID");
        when(noteCrdtContextPool.execute("edit", "[\"AAA=\",\"AQID\"]", "<p>x</p>", "Plan"))
                .thenReturn("{\"update\":\"AgI=\",\"html\":\"<p>x</p>\",\"title\":\"Plan\",\"changed\":true,\"extra\":1}");

        NoteCrdtResultDto result = engineWithMockedPool.edit(states, "<p>x</p>", "Plan");

        assertThat(result.getUpdate()).isEqualTo("AgI=");
        assertThat(result.getHtml()).isEqualTo("<p>x</p>");
        assertThat(result.getTitle()).isEqualTo("Plan");
        assertThat(result.isChanged()).isTrue();
    }

    @Test
    void should_throw_exception_when_engine_result_cannot_be_read() {
        NoteCrdtEngine engineWithMockedPool = new NoteCrdtEngine(noteCrdtContextPool, JSON_MAPPER);
        List<String> states = List.of(EMPTY_DOC);
        when(noteCrdtContextPool.execute("read", "[\"AAA=\"]")).thenReturn("not json");

        assertThatThrownBy(() -> engineWithMockedPool.read(states))
                .isInstanceOf(NoteCrdtException.class)
                .hasMessage("note.error.document.read-failed");
    }

    private static void warmUpEveryContext() {
        List<CompletableFuture<String>> warmUps = Stream.generate(NoteCrdtEngineTest::readEmptyDocAsync)
                .limit(CONTEXT_COUNT)
                .toList();
        warmUps.forEach(CompletableFuture::join);
    }

    private static CompletableFuture<String> readEmptyDocAsync() {
        return CompletableFuture.supplyAsync(NoteCrdtEngineTest::readEmptyDoc);
    }

    private static String readEmptyDoc() {
        return sharedContextPool.execute("read", EMPTY_DOC_STATES);
    }

    private List<String> writeSingleParagraph(int index) {
        List<String> emptyStates = List.of(EMPTY_DOC);
        return apply(emptyStates, "<p>" + index + "</p>", null);
    }

    private CompletableFuture<String> readHtmlAsync(List<String> states) {
        return CompletableFuture.supplyAsync(() -> readHtml(states));
    }

    private String readHtml(List<String> states) {
        NoteContentDto content = noteCrdtEngine.read(states);
        return content.getHtml();
    }

    private List<String> apply(List<String> states, String html, String title) {
        NoteCrdtResultDto result = noteCrdtEngine.edit(states, html, title);
        return plus(states, result);
    }

    private List<String> plus(List<String> states, NoteCrdtResultDto result) {
        List<String> next = new ArrayList<>(states);
        next.add(result.getUpdate());
        return next;
    }
}

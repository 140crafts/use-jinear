package co.jinear.core.service.richtext;

import co.jinear.core.configuration.BaseTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.owasp.html.HtmlPolicyBuilder;
import org.owasp.html.PolicyFactory;

import static org.assertj.core.api.Assertions.assertThat;

class HtmlSanitizeServiceTest extends BaseTest {

    private HtmlSanitizeService htmlSanitizeService;

    @BeforeEach
    void setUp() {
        PolicyFactory htmlSanitizerPolicy = new HtmlPolicyBuilder()
                .allowElements("p", "b")
                .toFactory();
        PolicyFactory htmlToPlainTextPolicy = new HtmlPolicyBuilder()
                .toFactory();
        htmlSanitizeService = new HtmlSanitizeService(htmlSanitizerPolicy, htmlToPlainTextPolicy);
    }

    @Test
    void should_sanitize_html_with_the_sanitizer_policy() {
        String sanitized = htmlSanitizeService.sanitizeHTML("<p>Hello <b>world</b></p><script>alert(1)</script>");

        assertThat(sanitized).isEqualTo("<p>Hello <b>world</b></p>");
    }

    @Test
    void should_strip_every_tag_with_the_plain_text_policy() {
        String plainText = htmlSanitizeService.toPlainText("<p>Hello <b>world</b></p>");

        assertThat(plainText).isEqualTo("Hello world");
    }
}

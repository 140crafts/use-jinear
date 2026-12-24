package co.jinear.core.config;

import co.jinear.core.configuration.BaseTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.owasp.html.PolicyFactory;

import static org.assertj.core.api.Assertions.assertThat;

class HtmlSanitizerConfigTest extends BaseTest {

    private PolicyFactory policy;

    @BeforeEach
    void setUp() {
        HtmlSanitizerConfig htmlSanitizerConfig = new HtmlSanitizerConfig();
        policy = htmlSanitizerConfig.htmlSanitizerPolicy();
    }

    @Test
    void should_keep_href_of_an_http_link() {
        String sanitized = policy.sanitize("<p><a href=\"http://localhost:5173/workspace/task/jin-1\">JIN-1</a></p>");

        assertThat(sanitized).contains("href=\"http://localhost:5173/workspace/task/jin-1\"");
    }

    @Test
    void should_keep_href_of_an_https_link() {
        String sanitized = policy.sanitize("<p><a href=\"https://app.jinear.co/workspace/task/jin-1\">JIN-1</a></p>");

        assertThat(sanitized).contains("href=\"https://app.jinear.co/workspace/task/jin-1\"");
    }

    @Test
    void should_remove_href_of_a_javascript_link() {
        String sanitized = policy.sanitize("<p><a href=\"javascript:alert(1)\">x</a></p>");

        assertThat(sanitized).doesNotContain("javascript");
    }

    @Test
    void should_keep_strike_and_underline() {
        String sanitized = policy.sanitize("<p><s>strike</s> <u>under</u></p>");

        assertThat(sanitized).isEqualTo("<p><s>strike</s> <u>under</u></p>");
    }

    @Test
    void should_keep_a_code_language_class() {
        String sanitized = policy.sanitize("<pre><code class=\"language-js\">x</code></pre>");

        assertThat(sanitized).isEqualTo("<pre><code class=\"language-js\">x</code></pre>");
    }

    @Test
    void should_drop_another_code_class() {
        String sanitized = policy.sanitize("<pre><code class=\"evil\">x</code></pre>");

        assertThat(sanitized).isEqualTo("<pre><code>x</code></pre>");
    }

    @Test
    void should_keep_source_of_an_http_image_and_remove_its_handlers() {
        String sanitized = policy.sanitize("<p><img src=\"http://minio.local/a.png\" onerror=\"alert(1)\"></p>");

        assertThat(sanitized).contains("src=\"http://minio.local/a.png\"").doesNotContain("onerror");
    }

    @Test
    void should_remove_a_script() {
        String sanitized = policy.sanitize("<p>text</p><script>alert(1)</script>");

        assertThat(sanitized).isEqualTo("<p>text</p>");
    }

    @Test
    void should_keep_a_mention_with_its_account_id_and_username() {
        String sanitized = policy.sanitize("<p>Hi <span data-account-id=\"01gp94s0sk9q4g8g3m9jpsvd0t\" data-type=\"mention\">ada</span></p>");

        assertThat(sanitized).isEqualTo("<p>Hi <span data-account-id=\"01gp94s0sk9q4g8g3m9jpsvd0t\" data-type=\"mention\">ada</span></p>");
    }

    @Test
    void should_drop_a_mention_account_id_that_is_not_an_account_id() {
        String sanitized = policy.sanitize("<p><span data-account-id=\"x y\" data-type=\"mention\">ada</span></p>");

        assertThat(sanitized).doesNotContain("data-account-id").contains("ada");
    }

    @Test
    void should_drop_every_other_attribute_of_a_span() {
        String sanitized = policy.sanitize("<p><span class=\"evil\" style=\"color:red\" onclick=\"alert(1)\" data-type=\"taskList\">text</span></p>");

        assertThat(sanitized).isEqualTo("<p>text</p>");
    }
}

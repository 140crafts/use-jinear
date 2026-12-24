package co.jinear.core.converter.richtext;

import co.jinear.core.configuration.BaseTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class RichTextMentionConverterTest extends BaseTest {

    private static final String ADA = "<span data-type=\"mention\" data-account-id=\"account-ada\">&#64;ada</span>";
    private static final String BOB = "<span data-type=\"mention\" data-account-id=\"account-bob\">&#64;bob</span>";

    private RichTextMentionConverter richTextMentionConverter;

    @BeforeEach
    void setUp() {
        richTextMentionConverter = new RichTextMentionConverter();
    }

    @Test
    void should_return_every_mentioned_account_once_when_there_was_no_text_before() {
        Set<String> accountIds = retrieveNewMentions(null, "<p>" + ADA + " and " + BOB + " and " + ADA + "</p>");

        assertThat(accountIds).containsExactlyInAnyOrder("account-ada", "account-bob");
    }

    @Test
    void should_return_nobody_when_only_the_text_around_the_mention_changes() {
        Set<String> accountIds = retrieveNewMentions("<p>Hi " + ADA + "</p>", "<p>Hi, " + ADA + "!</p>");

        assertThat(accountIds).isEmpty();
    }

    @Test
    void should_return_only_the_account_whose_mention_is_added() {
        Set<String> accountIds = retrieveNewMentions("<p>" + ADA + "</p>", "<p>" + BOB + "</p><ul><li>" + ADA + "</li></ul>");

        assertThat(accountIds).containsExactly("account-bob");
    }

    @Test
    void should_return_the_account_again_when_it_is_mentioned_one_more_time() {
        Set<String> accountIds = retrieveNewMentions("<p>" + ADA + "</p>", "<p>" + ADA + "</p><p>" + ADA + "</p>");

        assertThat(accountIds).containsExactly("account-ada");
    }

    @Test
    void should_return_nobody_when_a_mention_is_removed() {
        Set<String> accountIds = retrieveNewMentions("<p>" + ADA + ADA + "</p>", "<p>" + ADA + "</p>");

        assertThat(accountIds).isEmpty();
    }

    @Test
    void should_ignore_typed_usernames_and_spans_that_are_not_mentions() {
        Set<String> accountIds = retrieveNewMentions("", "<p>@ada <span data-account-id=\"account-ada\">ada</span> <span data-type=\"mention\">@bob</span></p>");

        assertThat(accountIds).isEmpty();
    }

    private Set<String> retrieveNewMentions(String htmlBefore, String htmlAfter) {
        return richTextMentionConverter.retrieveAccountIdsMentionedMoreTimesThanBefore(htmlBefore, htmlAfter);
    }
}

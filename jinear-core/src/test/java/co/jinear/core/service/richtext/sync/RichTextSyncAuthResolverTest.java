package co.jinear.core.service.richtext.sync;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.entity.richtext.RichText;
import co.jinear.core.model.enumtype.richtext.RichTextType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RichTextSyncAuthResolverTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";

    @Mock
    private RichTextSyncAuthStrategy noteRichTextSyncAuthStrategy;

    private RichTextSyncAuthResolver richTextSyncAuthResolver;

    @BeforeEach
    void setUp() {
        when(noteRichTextSyncAuthStrategy.supports()).thenReturn(RichTextType.NOTE);
        richTextSyncAuthResolver = new RichTextSyncAuthResolver(List.of(noteRichTextSyncAuthStrategy));
    }

    @Test
    void should_delegate_read_check_to_the_strategy_of_the_rich_text_type() {
        RichText richText = buildRichText(RichTextType.NOTE);

        richTextSyncAuthResolver.validateCanRead(ACCOUNT_ID, richText);

        verify(noteRichTextSyncAuthStrategy).validateCanRead(ACCOUNT_ID, richText);
        verify(noteRichTextSyncAuthStrategy, never()).validateCanWrite(ACCOUNT_ID, richText);
    }

    @Test
    void should_delegate_write_check_to_the_strategy_of_the_rich_text_type() {
        RichText richText = buildRichText(RichTextType.NOTE);

        richTextSyncAuthResolver.validateCanWrite(ACCOUNT_ID, richText);

        verify(noteRichTextSyncAuthStrategy).validateCanWrite(ACCOUNT_ID, richText);
        verify(noteRichTextSyncAuthStrategy, never()).validateCanRead(ACCOUNT_ID, richText);
    }

    @Test
    void should_throw_exception_on_read_when_no_strategy_supports_the_rich_text_type() {
        RichText richText = buildRichText(RichTextType.TASK_DETAIL);

        assertThatThrownBy(() -> richTextSyncAuthResolver.validateCanRead(ACCOUNT_ID, richText))
                .isInstanceOf(NoAccessException.class);
    }

    @Test
    void should_throw_exception_on_write_when_no_strategy_supports_the_rich_text_type() {
        RichText richText = buildRichText(RichTextType.TASK_DETAIL);

        assertThatThrownBy(() -> richTextSyncAuthResolver.validateCanWrite(ACCOUNT_ID, richText))
                .isInstanceOf(NoAccessException.class);
    }

    private RichText buildRichText(RichTextType type) {
        RichText richText = new RichText();
        richText.setRichTextId("rich-text-1");
        richText.setType(type);
        return richText;
    }
}

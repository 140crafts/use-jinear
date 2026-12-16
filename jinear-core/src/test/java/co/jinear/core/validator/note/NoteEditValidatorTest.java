package co.jinear.core.validator.note;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.note.NoteEditRejectedException;
import co.jinear.core.model.dto.richtext.RichTextDocumentDto;
import co.jinear.core.model.enumtype.richtext.RichTextFormat;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class NoteEditValidatorTest extends BaseTest {

    private static final String OLD_FORMAT_MESSAGE = "note.error.edit.old-format";

    private NoteEditValidator noteEditValidator;

    @BeforeEach
    void setUp() {
        noteEditValidator = new NoteEditValidator();
    }

    @Test
    void should_allow_editing_a_crdt_document() {
        RichTextDocumentDto document = buildDocument(RichTextFormat.CRDT);

        noteEditValidator.validateEditable(document);
    }

    @Test
    void should_throw_exception_when_document_is_in_legacy_format() {
        RichTextDocumentDto document = buildDocument(RichTextFormat.LEGACY);

        assertThatThrownBy(() -> noteEditValidator.validateEditable(document))
                .isInstanceOf(NoteEditRejectedException.class)
                .hasMessage(OLD_FORMAT_MESSAGE);
    }

    @Test
    void should_throw_exception_when_document_format_is_missing() {
        RichTextDocumentDto document = buildDocument(null);

        assertThatThrownBy(() -> noteEditValidator.validateEditable(document))
                .isInstanceOf(NoteEditRejectedException.class)
                .hasMessage(OLD_FORMAT_MESSAGE);
    }

    private RichTextDocumentDto buildDocument(RichTextFormat format) {
        RichTextDocumentDto document = new RichTextDocumentDto();
        document.setFormat(format);
        return document;
    }
}

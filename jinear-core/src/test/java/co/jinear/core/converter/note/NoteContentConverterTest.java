package co.jinear.core.converter.note;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.note.NoteContentDto;
import co.jinear.core.model.dto.richtext.RichTextDocumentDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class NoteContentConverterTest extends BaseTest {

    private NoteContentConverter noteContentConverter;

    @BeforeEach
    void setUp() {
        noteContentConverter = new NoteContentConverter();
    }

    @Test
    void should_map_stored_html_projection_without_a_title() {
        RichTextDocumentDto document = new RichTextDocumentDto();
        document.setValue("<p>Stored</p>");

        NoteContentDto noteContentDto = noteContentConverter.projection(document);

        assertThat(noteContentDto.getHtml()).isEqualTo("<p>Stored</p>");
        assertThat(noteContentDto.getTitle()).isNull();
    }
}

package co.jinear.core.service.richtext;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.richtext.RichTextConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.richtext.RichTextDto;
import co.jinear.core.model.entity.richtext.RichText;
import co.jinear.core.model.enumtype.richtext.RichTextType;
import co.jinear.core.repository.RichTextRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

class RichTextRetrieveServiceTest extends BaseTest {

    private static final String RICH_TEXT_ID = "rich-text-1";
    private static final String RELATED_OBJECT_ID = "note-1";

    @Mock
    private RichTextRepository richTextRepository;
    @Mock
    private RichTextConverter richTextConverter;

    private RichTextRetrieveService richTextRetrieveService;

    @BeforeEach
    void setUp() {
        richTextRetrieveService = new RichTextRetrieveService(
                richTextRepository,
                richTextConverter
        );
    }

    @Test
    void should_retrieve_active_rich_text_entity() {
        RichText richText = new RichText();
        when(richTextRepository.findByRichTextIdAndPassiveIdIsNull(RICH_TEXT_ID)).thenReturn(Optional.of(richText));

        RichText result = richTextRetrieveService.retrieveEntity(RICH_TEXT_ID);

        assertThat(result).isSameAs(richText);
    }

    @Test
    void should_throw_exception_when_rich_text_entity_does_not_exist() {
        when(richTextRepository.findByRichTextIdAndPassiveIdIsNull(RICH_TEXT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> richTextRetrieveService.retrieveEntity(RICH_TEXT_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_rich_text_including_passive_ones() {
        RichText richText = new RichText();
        richText.setPassiveId("passive-1");
        RichTextDto richTextDto = new RichTextDto();
        when(richTextRepository.findByRichTextId(RICH_TEXT_ID)).thenReturn(Optional.of(richText));
        when(richTextConverter.map(richText)).thenReturn(richTextDto);

        Optional<RichTextDto> result = richTextRetrieveService.retrieveIncludingPassivesOptional(RICH_TEXT_ID);

        assertThat(result).containsSame(richTextDto);
    }

    @Test
    void should_return_empty_optional_when_active_rich_text_does_not_exist() {
        when(richTextRepository.findByRichTextIdAndPassiveIdIsNull(RICH_TEXT_ID)).thenReturn(Optional.empty());

        Optional<RichTextDto> result = richTextRetrieveService.retrieveOptional(RICH_TEXT_ID);

        assertThat(result).isEmpty();
    }

    @Test
    void should_retrieve_active_rich_text() {
        RichText richText = new RichText();
        RichTextDto richTextDto = new RichTextDto();
        when(richTextRepository.findByRichTextIdAndPassiveIdIsNull(RICH_TEXT_ID)).thenReturn(Optional.of(richText));
        when(richTextConverter.map(richText)).thenReturn(richTextDto);

        RichTextDto result = richTextRetrieveService.retrieve(RICH_TEXT_ID);

        assertThat(result).isSameAs(richTextDto);
    }

    @Test
    void should_throw_exception_when_active_rich_text_does_not_exist() {
        when(richTextRepository.findByRichTextIdAndPassiveIdIsNull(RICH_TEXT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> richTextRetrieveService.retrieve(RICH_TEXT_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void should_retrieve_active_rich_text_of_related_object_and_type() {
        RichText richText = new RichText();
        RichTextDto richTextDto = new RichTextDto();
        when(richTextRepository.findByRelatedObjectIdAndTypeAndPassiveIdIsNull(RELATED_OBJECT_ID, RichTextType.NOTE)).thenReturn(Optional.of(richText));
        when(richTextConverter.map(richText)).thenReturn(richTextDto);

        Optional<RichTextDto> result = richTextRetrieveService.retrieveByRelatedObject(RELATED_OBJECT_ID, RichTextType.NOTE);

        assertThat(result).containsSame(richTextDto);
    }
}

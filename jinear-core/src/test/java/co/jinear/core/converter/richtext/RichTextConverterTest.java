package co.jinear.core.converter.richtext;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.richtext.RichTextDto;
import co.jinear.core.model.entity.richtext.RichText;
import co.jinear.core.model.enumtype.richtext.RichTextFormat;
import co.jinear.core.model.enumtype.richtext.RichTextSourceStack;
import co.jinear.core.model.enumtype.richtext.RichTextType;
import co.jinear.core.model.vo.richtext.InitializeRichTextVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class RichTextConverterTest extends BaseTest {

    private static final byte[] YJS_STATE = {1, 2, 3};

    private RichTextConverter richTextConverter;

    @BeforeEach
    void setUp() {
        richTextConverter = Mappers.getMapper(RichTextConverter.class);
    }

    @Test
    void should_map_initialize_vo_to_a_new_legacy_rich_text() {
        InitializeRichTextVo initializeRichTextVo = new InitializeRichTextVo();
        initializeRichTextVo.setRelatedObjectId("note-1");
        initializeRichTextVo.setValue("<p>Hello</p>");
        initializeRichTextVo.setType(RichTextType.NOTE);
        initializeRichTextVo.setCrdtState("AQID");

        RichText richText = richTextConverter.map(initializeRichTextVo);

        assertThat(richText.getRelatedObjectId()).isEqualTo("note-1");
        assertThat(richText.getValue()).isEqualTo("<p>Hello</p>");
        assertThat(richText.getType()).isEqualTo(RichTextType.NOTE);
        assertThat(richText.getRichTextId()).isNull();
        assertThat(richText.getFormat()).isEqualTo(RichTextFormat.LEGACY);
        assertThat(richText.getYjsState()).isNull();
    }

    @Test
    void should_map_rich_text_to_dto_with_a_copy_of_the_snapshot() {
        RichText richText = new RichText();
        richText.setRichTextId("rich-text-1");
        richText.setRelatedObjectId("note-1");
        richText.setValue("<p>Hello</p>");
        richText.setType(RichTextType.NOTE);
        richText.setSourceStack(RichTextSourceStack.TIPTAP);
        richText.setFormat(RichTextFormat.CRDT);
        richText.setYjsState(YJS_STATE);
        richText.setYjsStateSeq(2L);
        richText.setUpdateSeq(4L);

        RichTextDto richTextDto = richTextConverter.map(richText);

        assertThat(richTextDto.getRichTextId()).isEqualTo("rich-text-1");
        assertThat(richTextDto.getRelatedObjectId()).isEqualTo("note-1");
        assertThat(richTextDto.getValue()).isEqualTo("<p>Hello</p>");
        assertThat(richTextDto.getType()).isEqualTo(RichTextType.NOTE);
        assertThat(richTextDto.getSourceStack()).isEqualTo(RichTextSourceStack.TIPTAP);
        assertThat(richTextDto.getFormat()).isEqualTo(RichTextFormat.CRDT);
        assertThat(richTextDto.getYjsState()).isEqualTo(YJS_STATE).isNotSameAs(YJS_STATE);
        assertThat(richTextDto.getYjsStateSeq()).isEqualTo(2L);
        assertThat(richTextDto.getUpdateSeq()).isEqualTo(4L);
    }
}

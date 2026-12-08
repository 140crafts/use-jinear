package co.jinear.core.converter.richtext;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.enumtype.richtext.RichTextFormat;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RichTextFormatConverterTest extends BaseTest {

    private RichTextFormatConverter richTextFormatConverter;

    @BeforeEach
    void setUp() {
        richTextFormatConverter = new RichTextFormatConverter();
    }

    @Test
    void should_store_each_format_as_its_value() {
        Integer legacyValue = richTextFormatConverter.convertToDatabaseColumn(RichTextFormat.LEGACY);
        Integer crdtValue = richTextFormatConverter.convertToDatabaseColumn(RichTextFormat.CRDT);

        assertThat(legacyValue).isZero();
        assertThat(crdtValue).isEqualTo(1);
    }

    @Test
    void should_store_missing_format_as_legacy() {
        Integer value = richTextFormatConverter.convertToDatabaseColumn(null);

        assertThat(value).isZero();
    }

    @Test
    void should_read_each_value_as_its_format() {
        RichTextFormat legacyFormat = richTextFormatConverter.convertToEntityAttribute(0);
        RichTextFormat crdtFormat = richTextFormatConverter.convertToEntityAttribute(1);

        assertThat(legacyFormat).isEqualTo(RichTextFormat.LEGACY);
        assertThat(crdtFormat).isEqualTo(RichTextFormat.CRDT);
    }

    @Test
    void should_read_missing_or_unknown_value_as_legacy() {
        RichTextFormat missingFormat = richTextFormatConverter.convertToEntityAttribute(null);
        RichTextFormat unknownFormat = richTextFormatConverter.convertToEntityAttribute(7);

        assertThat(missingFormat).isEqualTo(RichTextFormat.LEGACY);
        assertThat(unknownFormat).isEqualTo(RichTextFormat.LEGACY);
    }
}

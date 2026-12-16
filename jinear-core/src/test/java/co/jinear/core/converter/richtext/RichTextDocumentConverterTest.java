package co.jinear.core.converter.richtext;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.dto.richtext.RichTextDocumentDto;
import co.jinear.core.model.entity.richtext.RichText;
import co.jinear.core.model.entity.richtext.RichTextUpdate;
import co.jinear.core.model.enumtype.richtext.RichTextFormat;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RichTextDocumentConverterTest extends BaseTest {

    private RichTextDocumentConverter richTextDocumentConverter;

    @BeforeEach
    void setUp() {
        richTextDocumentConverter = new RichTextDocumentConverter();
    }

    @Test
    void should_map_snapshot_first_then_updates_in_order() {
        RichText richText = buildRichText(new byte[]{0, 0});
        RichTextUpdate firstUpdate = buildUpdate(new byte[]{1, 1});
        RichTextUpdate secondUpdate = buildUpdate(new byte[]{2, 2});
        List<RichTextUpdate> updates = List.of(firstUpdate, secondUpdate);

        RichTextDocumentDto document = richTextDocumentConverter.convert(richText, updates);

        assertThat(document.getFormat()).isEqualTo(RichTextFormat.CRDT);
        assertThat(document.getHeadSeq()).isEqualTo(5L);
        assertThat(document.getValue()).isEqualTo("<p>Stored</p>");
        assertThat(document.getStates()).containsExactly("AAA=", "AQE=", "AgI=");
    }

    @Test
    void should_map_only_updates_when_there_is_no_snapshot() {
        RichText richText = buildRichText(null);
        RichTextUpdate richTextUpdate = buildUpdate(new byte[]{1, 1});
        List<RichTextUpdate> updates = List.of(richTextUpdate);

        RichTextDocumentDto document = richTextDocumentConverter.convert(richText, updates);

        assertThat(document.getStates()).containsExactly("AQE=");
    }

    @Test
    void should_map_no_states_for_legacy_rich_text() {
        RichText richText = buildRichText(null);
        richText.setFormat(RichTextFormat.LEGACY);
        List<RichTextUpdate> updates = List.of();

        RichTextDocumentDto document = richTextDocumentConverter.convert(richText, updates);

        assertThat(document.getFormat()).isEqualTo(RichTextFormat.LEGACY);
        assertThat(document.getStates()).isEmpty();
    }

    private RichText buildRichText(byte[] yjsState) {
        RichText richText = new RichText();
        richText.setFormat(RichTextFormat.CRDT);
        richText.setValue("<p>Stored</p>");
        richText.setYjsState(yjsState);
        richText.setYjsStateSeq(3L);
        richText.setUpdateSeq(5L);
        return richText;
    }

    private RichTextUpdate buildUpdate(byte[] updateBytes) {
        RichTextUpdate richTextUpdate = new RichTextUpdate();
        richTextUpdate.setUpdateBytes(updateBytes);
        return richTextUpdate;
    }
}

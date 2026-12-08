package co.jinear.core.converter.richtext;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.request.richtext.AppendRichTextUpdateRequest;
import co.jinear.core.model.vo.richtext.AppendRichTextUpdateVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

class AppendRichTextUpdateVoConverterTest extends BaseTest {

    private AppendRichTextUpdateVoConverter appendRichTextUpdateVoConverter;

    @BeforeEach
    void setUp() {
        appendRichTextUpdateVoConverter = Mappers.getMapper(AppendRichTextUpdateVoConverter.class);
    }

    @Test
    void should_map() {
        AppendRichTextUpdateRequest appendRichTextUpdateRequest = new AppendRichTextUpdateRequest();
        appendRichTextUpdateRequest.setUpdate("AQID");
        appendRichTextUpdateRequest.setHtml("<p>Hello</p>");
        appendRichTextUpdateRequest.setTitle("Roadmap");

        AppendRichTextUpdateVo appendRichTextUpdateVo = appendRichTextUpdateVoConverter.convert(appendRichTextUpdateRequest, "rich-text-1", "account-1", "session-1");

        assertThat(appendRichTextUpdateVo.getUpdate()).isEqualTo("AQID");
        assertThat(appendRichTextUpdateVo.getHtml()).isEqualTo("<p>Hello</p>");
        assertThat(appendRichTextUpdateVo.getTitle()).isEqualTo("Roadmap");
        assertThat(appendRichTextUpdateVo.getRichTextId()).isEqualTo("rich-text-1");
        assertThat(appendRichTextUpdateVo.getAccountId()).isEqualTo("account-1");
        assertThat(appendRichTextUpdateVo.getSessionInfoId()).isEqualTo("session-1");
    }
}

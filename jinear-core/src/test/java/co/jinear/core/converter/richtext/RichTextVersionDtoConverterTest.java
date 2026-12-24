package co.jinear.core.converter.richtext;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.account.PlainAccountProfileDtoConverter;
import co.jinear.core.model.dto.richtext.RichTextVersionDetailDto;
import co.jinear.core.model.dto.richtext.RichTextVersionDto;
import co.jinear.core.model.entity.SessionInfo;
import co.jinear.core.model.entity.account.Account;
import co.jinear.core.model.entity.richtext.RichTextVersion;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;

class RichTextVersionDtoConverterTest extends BaseTest {

    private static final Date CREATED_DATE = new Date(1_700_000_000_000L);

    private RichTextVersionDtoConverter richTextVersionDtoConverter;

    @BeforeEach
    void setUp() {
        PlainAccountProfileDtoConverter plainAccountProfileDtoConverter = Mappers.getMapper(PlainAccountProfileDtoConverter.class);
        richTextVersionDtoConverter = Mappers.getMapper(RichTextVersionDtoConverter.class);
        ReflectionTestUtils.setField(richTextVersionDtoConverter, "plainAccountProfileDtoConverter", plainAccountProfileDtoConverter);
    }

    @Test
    void should_map_version_summary_without_its_content() {
        RichTextVersion richTextVersion = buildVersion();

        RichTextVersionDto richTextVersionDto = richTextVersionDtoConverter.convert(richTextVersion);

        assertThat(richTextVersionDto).isNotInstanceOf(RichTextVersionDetailDto.class);
        assertThat(richTextVersionDto.getRichTextVersionId()).isEqualTo("rich-text-version-1");
        assertThat(richTextVersionDto.getRichTextId()).isEqualTo("rich-text-1");
        assertThat(richTextVersionDto.getAccountId()).isEqualTo("account-1");
        assertThat(richTextVersionDto.getAccount().getAccountId()).isEqualTo("account-1");
        assertThat(richTextVersionDto.getCreatedDate()).isEqualTo(CREATED_DATE);
        assertThat(richTextVersionDto.getViaClientName()).isEqualTo("Claude");
    }

    @Test
    void should_map_version_detail_with_its_content() {
        RichTextVersion richTextVersion = buildVersion();

        RichTextVersionDetailDto richTextVersionDetailDto = richTextVersionDtoConverter.convertDetail(richTextVersion);

        assertThat(richTextVersionDetailDto.getRichTextVersionId()).isEqualTo("rich-text-version-1");
        assertThat(richTextVersionDetailDto.getRichTextId()).isEqualTo("rich-text-1");
        assertThat(richTextVersionDetailDto.getAccountId()).isEqualTo("account-1");
        assertThat(richTextVersionDetailDto.getAccount().getAccountId()).isEqualTo("account-1");
        assertThat(richTextVersionDetailDto.getCreatedDate()).isEqualTo(CREATED_DATE);
        assertThat(richTextVersionDetailDto.getViaClientName()).isEqualTo("Claude");
        assertThat(richTextVersionDetailDto.getHtml()).isEqualTo("<p>Hello</p>");
        assertThat(richTextVersionDetailDto.getTitle()).isEqualTo("Roadmap");
    }

    private RichTextVersion buildVersion() {
        Account account = new Account();
        account.setAccountId("account-1");
        SessionInfo sessionInfo = new SessionInfo();
        sessionInfo.setClientName("Claude");
        RichTextVersion richTextVersion = new RichTextVersion();
        richTextVersion.setRichTextVersionId("rich-text-version-1");
        richTextVersion.setRichTextId("rich-text-1");
        richTextVersion.setAccountId("account-1");
        richTextVersion.setSessionInfoId("session-1");
        richTextVersion.setSessionInfo(sessionInfo);
        richTextVersion.setHtml("<p>Hello</p>");
        richTextVersion.setTitle("Roadmap");
        richTextVersion.setCreatedDate(CREATED_DATE);
        richTextVersion.setAccount(account);
        return richTextVersion;
    }
}

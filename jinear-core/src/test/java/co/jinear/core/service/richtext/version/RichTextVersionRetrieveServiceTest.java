package co.jinear.core.service.richtext.version;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.richtext.RichTextVersionDtoConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.richtext.RichTextVersionDetailDto;
import co.jinear.core.model.dto.richtext.RichTextVersionDto;
import co.jinear.core.model.entity.richtext.RichTextVersion;
import co.jinear.core.repository.richtext.RichTextVersionRepository;
import co.jinear.core.service.session.SessionClientNameService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

class RichTextVersionRetrieveServiceTest extends BaseTest {

    private static final String RICH_TEXT_ID = "rich-text-1";
    private static final String RICH_TEXT_VERSION_ID = "rich-text-version-1";
    private static final String SESSION_INFO_ID = "session-1";
    private static final int PAGE = 3;
    private static final Pageable PAGEABLE = PageRequest.of(PAGE, 50);

    @Mock
    private RichTextVersionRepository richTextVersionRepository;
    @Mock
    private RichTextVersionDtoConverter richTextVersionDtoConverter;
    @Mock
    private SessionClientNameService sessionClientNameService;

    private RichTextVersionRetrieveService richTextVersionRetrieveService;

    @BeforeEach
    void setUp() {
        richTextVersionRetrieveService = new RichTextVersionRetrieveService(
                richTextVersionRepository,
                richTextVersionDtoConverter,
                sessionClientNameService
        );
    }

    @Test
    void should_retrieve_versions_newest_first_in_pages_of_fifty() {
        RichTextVersion richTextVersion = new RichTextVersion();
        richTextVersion.setSessionInfoId(SESSION_INFO_ID);
        RichTextVersionDto richTextVersionDto = new RichTextVersionDto();
        Page<RichTextVersion> versionPage = new PageImpl<>(List.of(richTextVersion), PAGEABLE, 151);
        when(richTextVersionRepository.findAllByRichTextIdAndPassiveIdIsNullOrderByCreatedDateDesc(RICH_TEXT_ID, PAGEABLE)).thenReturn(versionPage);
        when(sessionClientNameService.retrieveClientNamesOfConnectionSessions(List.of(SESSION_INFO_ID))).thenReturn(Map.of(SESSION_INFO_ID, "Claude"));
        when(richTextVersionDtoConverter.convert(richTextVersion)).thenReturn(richTextVersionDto);

        Page<RichTextVersionDto> result = richTextVersionRetrieveService.retrieveVersions(RICH_TEXT_ID, PAGE);

        assertThat(result.getContent()).containsExactly(richTextVersionDto);
        assertThat(result.getTotalElements()).isEqualTo(151L);
        assertThat(richTextVersionDto.getViaClientName()).isEqualTo("Claude");
    }

    @Test
    void should_retrieve_version_detail_of_the_rich_text() {
        RichTextVersion richTextVersion = new RichTextVersion();
        richTextVersion.setSessionInfoId(SESSION_INFO_ID);
        RichTextVersionDetailDto richTextVersionDetailDto = new RichTextVersionDetailDto();
        when(richTextVersionRepository.findByRichTextVersionIdAndRichTextIdAndPassiveIdIsNull(RICH_TEXT_VERSION_ID, RICH_TEXT_ID)).thenReturn(Optional.of(richTextVersion));
        when(sessionClientNameService.retrieveClientNamesOfConnectionSessions(List.of(SESSION_INFO_ID))).thenReturn(Map.of(SESSION_INFO_ID, "Claude"));
        when(richTextVersionDtoConverter.convertDetail(richTextVersion)).thenReturn(richTextVersionDetailDto);

        RichTextVersionDetailDto result = richTextVersionRetrieveService.retrieve(RICH_TEXT_ID, RICH_TEXT_VERSION_ID);

        assertThat(result).isSameAs(richTextVersionDetailDto);
        assertThat(result.getViaClientName()).isEqualTo("Claude");
    }

    @Test
    void should_throw_exception_when_version_does_not_belong_to_the_rich_text() {
        when(richTextVersionRepository.findByRichTextVersionIdAndRichTextIdAndPassiveIdIsNull(RICH_TEXT_VERSION_ID, RICH_TEXT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> richTextVersionRetrieveService.retrieve(RICH_TEXT_ID, RICH_TEXT_VERSION_ID))
                .isInstanceOf(NotFoundException.class);
    }
}

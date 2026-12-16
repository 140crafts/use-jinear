package co.jinear.core.manager.richtext;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.richtext.RichTextVersionDetailDto;
import co.jinear.core.model.dto.richtext.RichTextVersionDto;
import co.jinear.core.model.entity.richtext.RichText;
import co.jinear.core.model.response.richtext.RichTextVersionPaginatedResponse;
import co.jinear.core.model.response.richtext.RichTextVersionResponse;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.richtext.RichTextRetrieveService;
import co.jinear.core.service.richtext.sync.RichTextSyncAuthResolver;
import co.jinear.core.service.richtext.version.RichTextVersionRetrieveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class RichTextVersionManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String RICH_TEXT_ID = "rich-text-1";
    private static final String RICH_TEXT_VERSION_ID = "rich-text-version-1";
    private static final int PAGE = 1;

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private RichTextRetrieveService richTextRetrieveService;
    @Mock
    private RichTextSyncAuthResolver richTextSyncAuthResolver;
    @Mock
    private RichTextVersionRetrieveService richTextVersionRetrieveService;

    private RichTextVersionManager richTextVersionManager;

    @BeforeEach
    void setUp() {
        richTextVersionManager = new RichTextVersionManager(
                sessionInfoService,
                richTextRetrieveService,
                richTextSyncAuthResolver,
                richTextVersionRetrieveService
        );
    }

    @Test
    void should_retrieve_version_page_after_read_access_is_validated() {
        RichText richText = buildRichText();
        RichTextVersionDto richTextVersionDto = new RichTextVersionDto();
        Page<RichTextVersionDto> richTextVersionDtoPage = new PageImpl<>(List.of(richTextVersionDto));
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(richTextRetrieveService.retrieveEntity(RICH_TEXT_ID)).thenReturn(richText);
        when(richTextVersionRetrieveService.retrieveVersions(RICH_TEXT_ID, PAGE)).thenReturn(richTextVersionDtoPage);

        RichTextVersionPaginatedResponse response = richTextVersionManager.retrieveVersions(RICH_TEXT_ID, PAGE);

        assertThat(response.getRichTextVersionDtoPageDto().getContent()).containsExactly(richTextVersionDto);
        InOrder inOrder = Mockito.inOrder(sessionInfoService, richTextRetrieveService, richTextSyncAuthResolver, richTextVersionRetrieveService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(richTextRetrieveService).retrieveEntity(RICH_TEXT_ID);
        inOrder.verify(richTextSyncAuthResolver).validateCanRead(ACCOUNT_ID, richText);
        inOrder.verify(richTextVersionRetrieveService).retrieveVersions(RICH_TEXT_ID, PAGE);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_throw_exception_when_account_can_not_read_version_page() {
        RichText richText = buildRichText();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(richTextRetrieveService.retrieveEntity(RICH_TEXT_ID)).thenReturn(richText);
        doThrow(new NoAccessException()).when(richTextSyncAuthResolver).validateCanRead(ACCOUNT_ID, richText);

        assertThatThrownBy(() -> richTextVersionManager.retrieveVersions(RICH_TEXT_ID, PAGE))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(richTextVersionRetrieveService);
    }

    @Test
    void should_retrieve_version_detail_after_read_access_is_validated() {
        RichText richText = buildRichText();
        RichTextVersionDetailDto richTextVersionDetailDto = new RichTextVersionDetailDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(richTextRetrieveService.retrieveEntity(RICH_TEXT_ID)).thenReturn(richText);
        when(richTextVersionRetrieveService.retrieve(RICH_TEXT_ID, RICH_TEXT_VERSION_ID)).thenReturn(richTextVersionDetailDto);

        RichTextVersionResponse response = richTextVersionManager.retrieveVersion(RICH_TEXT_ID, RICH_TEXT_VERSION_ID);

        assertThat(response.getRichTextVersionDetailDto()).isSameAs(richTextVersionDetailDto);
        InOrder inOrder = Mockito.inOrder(sessionInfoService, richTextRetrieveService, richTextSyncAuthResolver, richTextVersionRetrieveService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(richTextRetrieveService).retrieveEntity(RICH_TEXT_ID);
        inOrder.verify(richTextSyncAuthResolver).validateCanRead(ACCOUNT_ID, richText);
        inOrder.verify(richTextVersionRetrieveService).retrieve(RICH_TEXT_ID, RICH_TEXT_VERSION_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_throw_exception_when_account_can_not_read_version_detail() {
        RichText richText = buildRichText();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(richTextRetrieveService.retrieveEntity(RICH_TEXT_ID)).thenReturn(richText);
        doThrow(new NoAccessException()).when(richTextSyncAuthResolver).validateCanRead(ACCOUNT_ID, richText);

        assertThatThrownBy(() -> richTextVersionManager.retrieveVersion(RICH_TEXT_ID, RICH_TEXT_VERSION_ID))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(richTextVersionRetrieveService);
    }

    private RichText buildRichText() {
        RichText richText = new RichText();
        richText.setRichTextId(RICH_TEXT_ID);
        return richText;
    }
}

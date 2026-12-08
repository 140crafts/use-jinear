package co.jinear.core.service.richtext.version;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.model.entity.richtext.RichTextVersion;
import co.jinear.core.model.enumtype.richtext.RichTextType;
import co.jinear.core.model.vo.richtext.RecordRichTextVersionVo;
import co.jinear.core.repository.richtext.RichTextVersionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import java.util.Date;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class RichTextVersionOperationServiceTest extends BaseTest {

    private static final String RICH_TEXT_ID = "rich-text-1";
    private static final String ACCOUNT_ID = "account-1";
    private static final String SESSION_INFO_ID = "session-1";
    private static final String OTHER_SESSION_INFO_ID = "session-2";
    private static final String OLD_HTML = "<p>old</p>";
    private static final String NEW_HTML = "<p>new</p>";
    private static final String OLD_TITLE = "Old title";
    private static final String NEW_TITLE = "New title";
    private static final long VERSION_WINDOW_MILLIS = 60_000L;

    @Mock
    private RichTextVersionRepository richTextVersionRepository;

    private RichTextVersionOperationService richTextVersionOperationService;

    @BeforeEach
    void setUp() {
        richTextVersionOperationService = new RichTextVersionOperationService(richTextVersionRepository);
    }

    @Test
    void should_not_record_a_version_for_a_rich_text_type_without_versions() {
        RecordRichTextVersionVo recordVo = buildRecordVo(RichTextType.TASK_COMMENT, NEW_HTML, OLD_TITLE);

        richTextVersionOperationService.record(recordVo);

        verifyNoInteractions(richTextVersionRepository);
    }

    @Test
    void should_not_record_a_version_with_the_same_html_and_title_as_the_latest() {
        RichTextVersion latestVersion = buildVersion(OLD_HTML, OLD_TITLE);
        RecordRichTextVersionVo recordVo = buildRecordVo(RichTextType.NOTE, OLD_HTML, OLD_TITLE);
        when(richTextVersionRepository.findFirstByRichTextIdAndPassiveIdIsNullOrderByCreatedDateDesc(RICH_TEXT_ID)).thenReturn(Optional.of(latestVersion));

        richTextVersionOperationService.record(recordVo);

        verify(richTextVersionRepository, never()).save(any(RichTextVersion.class));
    }

    @Test
    void should_overwrite_the_open_version_for_an_edit_in_the_version_window() {
        RichTextVersion openVersion = buildVersion(OLD_HTML, OLD_TITLE);
        RecordRichTextVersionVo recordVo = buildRecordVo(RichTextType.NOTE, NEW_HTML, OLD_TITLE);
        when(richTextVersionRepository.findFirstByRichTextIdAndPassiveIdIsNullOrderByCreatedDateDesc(RICH_TEXT_ID)).thenReturn(Optional.of(openVersion));
        when(richTextVersionRepository.findFirstByRichTextIdAndAccountIdAndSessionInfoIdAndCreatedDateAfterAndPassiveIdIsNullOrderByCreatedDateDesc(eq(RICH_TEXT_ID), eq(ACCOUNT_ID), eq(SESSION_INFO_ID), any(Date.class))).thenReturn(Optional.of(openVersion));
        when(richTextVersionRepository.save(openVersion)).thenReturn(openVersion);

        richTextVersionOperationService.record(recordVo);

        RichTextVersion saved = captureSavedVersion();
        assertThat(saved).isSameAs(openVersion);
        assertThat(saved.getHtml()).isEqualTo(NEW_HTML);
    }

    @Test
    void should_look_for_the_open_version_in_the_last_minute() {
        RecordRichTextVersionVo recordVo = buildRecordVo(RichTextType.NOTE, NEW_HTML, OLD_TITLE);
        when(richTextVersionRepository.findFirstByRichTextIdAndPassiveIdIsNullOrderByCreatedDateDesc(RICH_TEXT_ID)).thenReturn(Optional.empty());
        when(richTextVersionRepository.findFirstByRichTextIdAndAccountIdAndSessionInfoIdAndCreatedDateAfterAndPassiveIdIsNullOrderByCreatedDateDesc(eq(RICH_TEXT_ID), eq(ACCOUNT_ID), eq(SESSION_INFO_ID), any(Date.class))).thenReturn(Optional.empty());
        when(richTextVersionRepository.save(any(RichTextVersion.class))).thenAnswer(invocation -> invocation.getArgument(0));
        long expectedWindowStart = System.currentTimeMillis() - VERSION_WINDOW_MILLIS;

        richTextVersionOperationService.record(recordVo);

        ArgumentCaptor<Date> windowStartCaptor = ArgumentCaptor.forClass(Date.class);
        verify(richTextVersionRepository).findFirstByRichTextIdAndAccountIdAndSessionInfoIdAndCreatedDateAfterAndPassiveIdIsNullOrderByCreatedDateDesc(eq(RICH_TEXT_ID), eq(ACCOUNT_ID), eq(SESSION_INFO_ID), windowStartCaptor.capture());
        Date windowStart = windowStartCaptor.getValue();
        assertThat(windowStart.getTime()).isCloseTo(expectedWindowStart, within(5_000L));
    }

    @Test
    void should_create_a_new_version_for_an_edit_after_the_version_window() {
        RichTextVersion latestVersion = buildVersion(OLD_HTML, OLD_TITLE);
        RecordRichTextVersionVo recordVo = buildRecordVo(RichTextType.NOTE, NEW_HTML, OLD_TITLE);
        when(richTextVersionRepository.findFirstByRichTextIdAndPassiveIdIsNullOrderByCreatedDateDesc(RICH_TEXT_ID)).thenReturn(Optional.of(latestVersion));
        when(richTextVersionRepository.findFirstByRichTextIdAndAccountIdAndSessionInfoIdAndCreatedDateAfterAndPassiveIdIsNullOrderByCreatedDateDesc(eq(RICH_TEXT_ID), eq(ACCOUNT_ID), eq(SESSION_INFO_ID), any(Date.class))).thenReturn(Optional.empty());
        when(richTextVersionRepository.save(any(RichTextVersion.class))).thenAnswer(invocation -> invocation.getArgument(0));

        richTextVersionOperationService.record(recordVo);

        RichTextVersion saved = captureSavedVersion();
        assertThat(saved).isNotSameAs(latestVersion);
        assertThat(saved.getRichTextVersionId()).isNull();
        assertThat(saved.getRichTextId()).isEqualTo(RICH_TEXT_ID);
        assertThat(saved.getAccountId()).isEqualTo(ACCOUNT_ID);
        assertThat(saved.getSessionInfoId()).isEqualTo(SESSION_INFO_ID);
        assertThat(saved.getHtml()).isEqualTo(NEW_HTML);
        assertThat(latestVersion.getHtml()).isEqualTo(OLD_HTML);
    }

    @Test
    void should_create_a_new_version_for_an_edit_from_another_session_in_the_version_window() {
        RichTextVersion latestVersion = buildVersion(OLD_HTML, OLD_TITLE);
        RecordRichTextVersionVo recordVo = buildRecordVo(RichTextType.NOTE, NEW_HTML, OLD_TITLE);
        recordVo.setSessionInfoId(OTHER_SESSION_INFO_ID);
        when(richTextVersionRepository.findFirstByRichTextIdAndPassiveIdIsNullOrderByCreatedDateDesc(RICH_TEXT_ID)).thenReturn(Optional.of(latestVersion));
        when(richTextVersionRepository.findFirstByRichTextIdAndAccountIdAndSessionInfoIdAndCreatedDateAfterAndPassiveIdIsNullOrderByCreatedDateDesc(eq(RICH_TEXT_ID), eq(ACCOUNT_ID), eq(OTHER_SESSION_INFO_ID), any(Date.class))).thenReturn(Optional.empty());
        when(richTextVersionRepository.save(any(RichTextVersion.class))).thenAnswer(invocation -> invocation.getArgument(0));

        richTextVersionOperationService.record(recordVo);

        RichTextVersion saved = captureSavedVersion();
        assertThat(saved).isNotSameAs(latestVersion);
        assertThat(saved.getRichTextVersionId()).isNull();
        assertThat(saved.getSessionInfoId()).isEqualTo(OTHER_SESSION_INFO_ID);
        assertThat(saved.getHtml()).isEqualTo(NEW_HTML);
        assertThat(latestVersion.getHtml()).isEqualTo(OLD_HTML);
        verify(richTextVersionRepository, never()).findFirstByRichTextIdAndAccountIdAndSessionInfoIdAndCreatedDateAfterAndPassiveIdIsNullOrderByCreatedDateDesc(anyString(), anyString(), eq(SESSION_INFO_ID), any(Date.class));
    }

    @Test
    void should_create_the_first_version_on_the_first_edit() {
        RecordRichTextVersionVo recordVo = buildRecordVo(RichTextType.NOTE, NEW_HTML, NEW_TITLE);
        when(richTextVersionRepository.findFirstByRichTextIdAndPassiveIdIsNullOrderByCreatedDateDesc(RICH_TEXT_ID)).thenReturn(Optional.empty());
        when(richTextVersionRepository.findFirstByRichTextIdAndAccountIdAndSessionInfoIdAndCreatedDateAfterAndPassiveIdIsNullOrderByCreatedDateDesc(eq(RICH_TEXT_ID), eq(ACCOUNT_ID), eq(SESSION_INFO_ID), any(Date.class))).thenReturn(Optional.empty());
        when(richTextVersionRepository.save(any(RichTextVersion.class))).thenAnswer(invocation -> invocation.getArgument(0));

        richTextVersionOperationService.record(recordVo);

        RichTextVersion saved = captureSavedVersion();
        assertThat(saved.getHtml()).isEqualTo(NEW_HTML);
        assertThat(saved.getTitle()).isEqualTo(NEW_TITLE);
    }

    @Test
    void should_record_a_title_change_with_the_same_html() {
        RichTextVersion openVersion = buildVersion(OLD_HTML, OLD_TITLE);
        RecordRichTextVersionVo recordVo = buildRecordVo(RichTextType.NOTE, OLD_HTML, NEW_TITLE);
        when(richTextVersionRepository.findFirstByRichTextIdAndPassiveIdIsNullOrderByCreatedDateDesc(RICH_TEXT_ID)).thenReturn(Optional.of(openVersion));
        when(richTextVersionRepository.findFirstByRichTextIdAndAccountIdAndSessionInfoIdAndCreatedDateAfterAndPassiveIdIsNullOrderByCreatedDateDesc(eq(RICH_TEXT_ID), eq(ACCOUNT_ID), eq(SESSION_INFO_ID), any(Date.class))).thenReturn(Optional.of(openVersion));
        when(richTextVersionRepository.save(openVersion)).thenReturn(openVersion);

        richTextVersionOperationService.record(recordVo);

        RichTextVersion saved = captureSavedVersion();
        assertThat(saved.getHtml()).isEqualTo(OLD_HTML);
        assertThat(saved.getTitle()).isEqualTo(NEW_TITLE);
    }

    private RichTextVersion captureSavedVersion() {
        ArgumentCaptor<RichTextVersion> versionCaptor = ArgumentCaptor.forClass(RichTextVersion.class);
        verify(richTextVersionRepository).save(versionCaptor.capture());
        return versionCaptor.getValue();
    }

    private RecordRichTextVersionVo buildRecordVo(RichTextType type, String html, String title) {
        RecordRichTextVersionVo recordVo = new RecordRichTextVersionVo();
        recordVo.setRichTextId(RICH_TEXT_ID);
        recordVo.setType(type);
        recordVo.setAccountId(ACCOUNT_ID);
        recordVo.setSessionInfoId(SESSION_INFO_ID);
        recordVo.setHtml(html);
        recordVo.setTitle(title);
        return recordVo;
    }

    private RichTextVersion buildVersion(String html, String title) {
        RichTextVersion version = new RichTextVersion();
        version.setRichTextVersionId("version-1");
        version.setRichTextId(RICH_TEXT_ID);
        version.setAccountId(ACCOUNT_ID);
        version.setSessionInfoId(SESSION_INFO_ID);
        version.setHtml(html);
        version.setTitle(title);
        return version;
    }
}

package co.jinear.core.service.mention;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.richtext.RichTextMentionConverter;
import co.jinear.core.model.dto.mention.MentionDto;
import co.jinear.core.model.dto.note.NoteDto;
import co.jinear.core.model.enumtype.mention.MentionNotificationState;
import co.jinear.core.model.enumtype.mention.MentionSourceType;
import co.jinear.core.model.vo.mention.InitializeMentionVo;
import co.jinear.core.model.vo.mention.NoteTextChangeVo;
import co.jinear.core.service.note.NoteRetrieveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class NoteMentionTrackServiceTest extends BaseTest {

    private static final String ADA = "account-ada";
    private static final String BOB = "account-bob";
    private static final String CEM = "account-cem";
    private static final String NOTE_ID = "note-1";

    @Mock
    private NoteRetrieveService noteRetrieveService;
    @Mock
    private MentionRetrieveService mentionRetrieveService;
    @Mock
    private MentionOperationService mentionOperationService;

    private NoteMentionTrackService noteMentionTrackService;

    @BeforeEach
    void setUp() {
        noteMentionTrackService = new NoteMentionTrackService(
                new RichTextMentionConverter(),
                noteRetrieveService,
                mentionRetrieveService,
                mentionOperationService
        );
    }

    @Test
    void should_save_a_new_mention_as_pending() {
        givenNoteWithPendingMentionsOf();

        noteMentionTrackService.saveChangedMentionsAsPending(buildChange("<p>Hi</p>", mentionOf(BOB)));

        InitializeMentionVo saved = captureSavedMention();
        assertThat(saved.getWorkspaceId()).isEqualTo("workspace-1");
        assertThat(saved.getSourceType()).isEqualTo(MentionSourceType.NOTE);
        assertThat(saved.getSourceId()).isEqualTo(NOTE_ID);
        assertThat(saved.getMentionedAccountId()).isEqualTo(BOB);
        assertThat(saved.getMentionedByAccountId()).isEqualTo(ADA);
        assertThat(saved.getMentionedBySessionId()).isEqualTo("session-1");
        assertThat(saved.getNotificationState()).isEqualTo(MentionNotificationState.PENDING);
        assertThat(saved.getMentionCountBeforeChange()).isZero();
    }

    @Test
    void should_remember_the_count_before_a_removal_so_that_a_moved_mention_is_not_new() {
        givenNoteWithPendingMentionsOf();

        noteMentionTrackService.saveChangedMentionsAsPending(buildChange(mentionOf(BOB), "<p>Hi</p>"));

        InitializeMentionVo saved = captureSavedMention();
        assertThat(saved.getMentionedAccountId()).isEqualTo(BOB);
        assertThat(saved.getMentionCountBeforeChange()).isEqualTo(1L);
    }

    @Test
    void should_save_only_the_account_that_has_no_pending_mention_yet() {
        givenNoteWithPendingMentionsOf(BOB);

        noteMentionTrackService.saveChangedMentionsAsPending(buildChange(null, mentionOf(BOB) + mentionOf(CEM)));

        InitializeMentionVo saved = captureSavedMention();
        assertThat(saved.getMentionedAccountId()).isEqualTo(CEM);
    }

    @Test
    void should_do_nothing_when_no_mention_changes() {
        noteMentionTrackService.saveChangedMentionsAsPending(buildChange("<p>Hi " + mentionOf(BOB) + "</p>", "<p>Hi, " + mentionOf(BOB) + "</p>"));

        verifyNoInteractions(noteRetrieveService, mentionRetrieveService, mentionOperationService);
    }

    @Test
    void should_skip_a_self_mention() {
        noteMentionTrackService.saveChangedMentionsAsPending(buildChange(null, mentionOf(ADA)));

        verifyNoInteractions(noteRetrieveService, mentionRetrieveService, mentionOperationService);
    }

    private void givenNoteWithPendingMentionsOf(String... accountIds) {
        NoteDto noteDto = new NoteDto();
        noteDto.setNoteId(NOTE_ID);
        noteDto.setWorkspaceId("workspace-1");
        List<MentionDto> pendingMentions = List.of(accountIds)
                .stream()
                .map(this::buildPendingMention)
                .toList();
        when(noteRetrieveService.retrieve(NOTE_ID)).thenReturn(noteDto);
        when(mentionRetrieveService.retrievePendingMentionsOfNote(NOTE_ID)).thenReturn(pendingMentions);
    }

    private MentionDto buildPendingMention(String accountId) {
        MentionDto mentionDto = new MentionDto();
        mentionDto.setMentionedAccountId(accountId);
        return mentionDto;
    }

    private NoteTextChangeVo buildChange(String htmlBefore, String htmlAfter) {
        NoteTextChangeVo noteTextChangeVo = new NoteTextChangeVo();
        noteTextChangeVo.setNoteId(NOTE_ID);
        noteTextChangeVo.setHtmlBefore(htmlBefore);
        noteTextChangeVo.setHtmlAfter(htmlAfter);
        noteTextChangeVo.setChangedByAccountId(ADA);
        noteTextChangeVo.setChangedBySessionId("session-1");
        return noteTextChangeVo;
    }

    private InitializeMentionVo captureSavedMention() {
        ArgumentCaptor<InitializeMentionVo> initializeMentionVoCaptor = ArgumentCaptor.forClass(InitializeMentionVo.class);
        verify(mentionOperationService).initializeMention(initializeMentionVoCaptor.capture());
        return initializeMentionVoCaptor.getValue();
    }

    private String mentionOf(String accountId) {
        return "<span data-type=\"mention\" data-account-id=\"" + accountId + "\">&#64;name</span>";
    }
}

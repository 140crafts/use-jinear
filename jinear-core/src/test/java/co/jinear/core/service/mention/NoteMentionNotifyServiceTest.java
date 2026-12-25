package co.jinear.core.service.mention;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.mention.MentionReachOutVoConverter;
import co.jinear.core.converter.richtext.RichTextMentionConverter;
import co.jinear.core.exception.lock.LockedException;
import co.jinear.core.model.dto.mention.MentionDto;
import co.jinear.core.model.dto.note.NoteContentDto;
import co.jinear.core.model.dto.note.NoteDto;
import co.jinear.core.model.enumtype.lock.LockSourceType;
import co.jinear.core.model.enumtype.mention.MentionNotificationState;
import co.jinear.core.model.vo.mention.MentionReachOutVo;
import co.jinear.core.service.lock.LockService;
import co.jinear.core.service.note.NoteRetrieveService;
import co.jinear.core.service.note.content.NoteContentRetrieveService;
import co.jinear.core.validator.note.NoteAccessValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class NoteMentionNotifyServiceTest extends BaseTest {

    private static final String BOB = "account-bob";
    private static final String CEM = "account-cem";
    private static final String NOTE_ID = "note-1";
    private static final String OTHER_NOTE_ID = "note-2";
    private static final String LOCK_KEY = "pending-note-mentions";

    @Mock
    private LockService lockService;
    @Mock
    private MentionRetrieveService mentionRetrieveService;
    @Mock
    private MentionOperationService mentionOperationService;
    @Mock
    private NoteRetrieveService noteRetrieveService;
    @Mock
    private NoteContentRetrieveService noteContentRetrieveService;
    @Mock
    private NoteAccessValidator noteAccessValidator;
    @Mock
    private MentionReachOutVoConverter mentionReachOutVoConverter;
    @Mock
    private MentionReachOutService mentionReachOutService;

    private NoteMentionNotifyService noteMentionNotifyService;

    @BeforeEach
    void setUp() {
        noteMentionNotifyService = new NoteMentionNotifyService(
                lockService,
                mentionRetrieveService,
                mentionOperationService,
                noteRetrieveService,
                noteContentRetrieveService,
                noteAccessValidator,
                new RichTextMentionConverter(),
                mentionReachOutVoConverter,
                mentionReachOutService
        );
    }

    @Test
    void should_close_the_mention_before_it_notifies_and_then_release_the_lock() {
        MentionDto mentionDto = buildMention("mention-1", NOTE_ID, BOB, 0L);
        NoteDto noteDto = givenNote(NOTE_ID, mentionOf(BOB));
        MentionReachOutVo mentionReachOutVo = new MentionReachOutVo();
        givenPendingMentions(mentionDto);
        when(noteAccessValidator.hasNoteAccess(BOB, noteDto)).thenReturn(true);
        when(mentionReachOutVoConverter.mapNoteMention(mentionDto, noteDto)).thenReturn(mentionReachOutVo);

        noteMentionNotifyService.notifyPendingMentionsOfNotesNotBeingEdited();

        InOrder inOrder = Mockito.inOrder(lockService, mentionOperationService, mentionReachOutService);
        inOrder.verify(lockService).lock(LOCK_KEY, LockSourceType.NOTE_MENTION_NOTIFY);
        inOrder.verify(mentionOperationService).updateNotificationState("mention-1", MentionNotificationState.NOTIFIED);
        inOrder.verify(mentionReachOutService).notifyMentionedAccount(BOB, mentionReachOutVo);
        inOrder.verify(lockService).unlock(LOCK_KEY, LockSourceType.NOTE_MENTION_NOTIFY);
    }

    @Test
    void should_not_notify_when_the_mentioned_account_cannot_open_the_note() {
        NoteDto noteDto = givenNote(NOTE_ID, mentionOf(BOB));
        givenPendingMentions(buildMention("mention-1", NOTE_ID, BOB, 0L));
        when(noteAccessValidator.hasNoteAccess(BOB, noteDto)).thenReturn(false);

        noteMentionNotifyService.notifyPendingMentionsOfNotesNotBeingEdited();

        verify(mentionOperationService).updateNotificationState("mention-1", MentionNotificationState.NO_ACCESS);
        verifyNoInteractions(mentionReachOutService);
    }

    @Test
    void should_not_notify_when_the_note_has_no_more_mentions_than_before_the_change() {
        givenNote(NOTE_ID, mentionOf(CEM));
        givenPendingMentions(buildMention("removed", NOTE_ID, BOB, 0L), buildMention("moved", NOTE_ID, CEM, 1L));

        noteMentionNotifyService.notifyPendingMentionsOfNotesNotBeingEdited();

        verify(mentionOperationService).updateNotificationState("removed", MentionNotificationState.NO_NEW_MENTION);
        verify(mentionOperationService).updateNotificationState("moved", MentionNotificationState.NO_NEW_MENTION);
        verifyNoInteractions(noteAccessValidator, mentionReachOutService);
    }

    @Test
    void should_still_notify_the_other_note_when_one_note_fails() {
        NoteDto noteDto = givenNote(NOTE_ID, mentionOf(BOB));
        givenPendingMentions(buildMention("mention-1", OTHER_NOTE_ID, CEM, 0L), buildMention("mention-2", NOTE_ID, BOB, 0L));
        when(noteRetrieveService.retrieve(OTHER_NOTE_ID)).thenThrow(new IllegalStateException("database is down"));
        when(noteAccessValidator.hasNoteAccess(BOB, noteDto)).thenReturn(true);

        noteMentionNotifyService.notifyPendingMentionsOfNotesNotBeingEdited();

        verify(mentionOperationService).updateNotificationState("mention-2", MentionNotificationState.NOTIFIED);
        verify(mentionReachOutService).notifyMentionedAccount(eq(BOB), any());
    }

    @Test
    void should_not_notify_when_the_mention_cannot_be_closed() {
        NoteDto noteDto = givenNote(NOTE_ID, mentionOf(BOB));
        givenPendingMentions(buildMention("mention-1", NOTE_ID, BOB, 0L));
        when(noteAccessValidator.hasNoteAccess(BOB, noteDto)).thenReturn(true);
        doThrow(new IllegalStateException("database is down")).when(mentionOperationService).updateNotificationState("mention-1", MentionNotificationState.NOTIFIED);

        noteMentionNotifyService.notifyPendingMentionsOfNotesNotBeingEdited();

        verifyNoInteractions(mentionReachOutService);
    }

    @Test
    void should_skip_the_run_when_another_run_holds_the_lock() {
        doThrow(new LockedException(LockSourceType.NOTE_MENTION_NOTIFY, LOCK_KEY)).when(lockService).lock(LOCK_KEY, LockSourceType.NOTE_MENTION_NOTIFY);

        noteMentionNotifyService.notifyPendingMentionsOfNotesNotBeingEdited();

        verifyNoInteractions(mentionRetrieveService);
        verify(lockService, never()).unlock(anyString(), any());
    }

    @Test
    void should_release_the_lock_when_the_pending_mentions_cannot_be_read() {
        when(mentionRetrieveService.retrievePendingMentionsInNotebookNotesLastEditedBefore(any(Date.class))).thenThrow(new IllegalStateException("database is down"));

        assertThatThrownBy(() -> noteMentionNotifyService.notifyPendingMentionsOfNotesNotBeingEdited())
                .isInstanceOf(IllegalStateException.class);

        verify(lockService).unlock(LOCK_KEY, LockSourceType.NOTE_MENTION_NOTIFY);
    }

    private void givenPendingMentions(MentionDto... mentions) {
        when(mentionRetrieveService.retrievePendingMentionsInNotebookNotesLastEditedBefore(any(Date.class))).thenReturn(List.of(mentions));
    }

    private NoteDto givenNote(String noteId, String html) {
        NoteDto noteDto = new NoteDto();
        noteDto.setNoteId(noteId);
        NoteContentDto noteContentDto = new NoteContentDto();
        noteContentDto.setHtml(html);
        when(noteRetrieveService.retrieve(noteId)).thenReturn(noteDto);
        when(noteContentRetrieveService.retrieve(noteDto)).thenReturn(noteContentDto);
        return noteDto;
    }

    private MentionDto buildMention(String mentionId, String noteId, String mentionedAccountId, Long mentionCountBeforeChange) {
        MentionDto mentionDto = new MentionDto();
        mentionDto.setMentionId(mentionId);
        mentionDto.setSourceId(noteId);
        mentionDto.setMentionedAccountId(mentionedAccountId);
        mentionDto.setMentionCountBeforeChange(mentionCountBeforeChange);
        return mentionDto;
    }

    private String mentionOf(String accountId) {
        return "<span data-type=\"mention\" data-account-id=\"" + accountId + "\">&#64;name</span>";
    }
}

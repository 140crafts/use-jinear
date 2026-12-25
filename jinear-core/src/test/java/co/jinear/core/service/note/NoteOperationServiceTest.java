package co.jinear.core.service.note;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.note.NoteDtoConverter;
import co.jinear.core.converter.note.NoteEntityConverter;
import co.jinear.core.converter.note.NoteUrlConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.exception.NotValidException;
import co.jinear.core.model.dto.note.NoteDto;
import co.jinear.core.model.dto.richtext.RichTextDto;
import co.jinear.core.model.dto.workspace.WorkspaceDto;
import co.jinear.core.model.entity.note.Note;
import co.jinear.core.model.enumtype.richtext.RichTextType;
import co.jinear.core.model.vo.note.NoteInitializeVo;
import co.jinear.core.model.vo.note.NoteUpdateVo;
import co.jinear.core.model.vo.richtext.InitializeRichTextVo;
import co.jinear.core.repository.note.NoteRepository;
import co.jinear.core.service.note.notetag.NoteTagAssignmentOperationService;
import co.jinear.core.service.richtext.RichTextInitializeService;
import co.jinear.core.service.workspace.WorkspaceRetrieveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class NoteOperationServiceTest extends BaseTest {

    private static final String NOTE_ID = "note-1";
    private static final String CHILD_NOTE_ID = "note-child";
    private static final String GRANDCHILD_NOTE_ID = "note-grandchild";
    private static final String PARENT_NOTE_ID = "note-parent";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String NOTEBOOK_ID = "notebook-1";
    private static final String TARGET_NOTEBOOK_ID = "notebook-2";
    private static final String RICH_TEXT_ID = "rich-text-1";
    private static final String BODY_STATE = "AAA=";
    private static final String PASSIVE_ID = "passive-1";
    private static final String ACCOUNT_ID = "account-1";
    private static final String SESSION_ID = "session-1";
    private static final String NOTE_URL = "https://app.jinear.test/acme/notebook/notebook-1/note/note-1";

    @Mock
    private NoteRepository noteRepository;
    @Mock
    private NoteEntityConverter noteEntityConverter;
    @Mock
    private NoteRetrieveService noteRetrieveService;
    @Mock
    private RichTextInitializeService richTextInitializeService;
    @Mock
    private NoteTagAssignmentOperationService noteTagAssignmentOperationService;
    @Mock
    private NoteDtoConverter noteDtoConverter;
    @Mock
    private NoteLockService noteLockService;
    @Mock
    private NoteFtsRefreshService noteFtsRefreshService;
    @Mock
    private WorkspaceRetrieveService workspaceRetrieveService;
    @Mock
    private NoteUrlConverter noteUrlConverter;
    @Mock
    private NoteActivityService noteActivityService;

    private NoteOperationService noteOperationService;

    @BeforeEach
    void setUp() {
        noteOperationService = new NoteOperationService(
                noteRepository,
                noteEntityConverter,
                noteRetrieveService,
                richTextInitializeService,
                noteTagAssignmentOperationService,
                noteDtoConverter,
                noteLockService,
                noteFtsRefreshService,
                workspaceRetrieveService,
                noteUrlConverter,
                noteActivityService
        );
    }

    @Test
    void should_initialize_note_with_crdt_body_and_fill_its_url_although_workspace_relation_is_not_loaded() {
        NoteInitializeVo noteInitializeVo = buildInitializeVo(null);
        Note note = buildNote(NOTE_ID, NOTEBOOK_ID, null);
        RichTextDto richTextDto = new RichTextDto();
        richTextDto.setRichTextId(RICH_TEXT_ID);
        NoteDto noteDto = buildNoteDto();
        WorkspaceDto workspaceDto = new WorkspaceDto();
        workspaceDto.setUsername("acme");
        when(noteEntityConverter.convert(noteInitializeVo)).thenReturn(note);
        when(noteRepository.save(note)).thenReturn(note);
        when(richTextInitializeService.initializeRichText(any(InitializeRichTextVo.class))).thenReturn(richTextDto);
        when(noteDtoConverter.convert(note)).thenReturn(noteDto);
        when(workspaceRetrieveService.retrieveWorkspaceWithId(WORKSPACE_ID)).thenReturn(workspaceDto);
        when(noteUrlConverter.noteUrl("acme", NOTEBOOK_ID, NOTE_ID)).thenReturn(NOTE_URL);

        NoteDto result = noteOperationService.initialize(noteInitializeVo);

        assertThat(result.getUrl()).isEqualTo(NOTE_URL);
        assertThat(note.getRichTextId()).isEqualTo(RICH_TEXT_ID);
        ArgumentCaptor<InitializeRichTextVo> initializeRichTextVoCaptor = ArgumentCaptor.forClass(InitializeRichTextVo.class);
        InOrder inOrder = Mockito.inOrder(noteEntityConverter, noteRepository, richTextInitializeService, noteFtsRefreshService, noteDtoConverter);
        inOrder.verify(noteEntityConverter).convert(noteInitializeVo);
        inOrder.verify(noteRepository).save(note);
        inOrder.verify(richTextInitializeService).initializeRichText(initializeRichTextVoCaptor.capture());
        inOrder.verify(noteRepository).save(note);
        inOrder.verify(noteFtsRefreshService).markDirty();
        inOrder.verify(noteDtoConverter).convert(note);
        InitializeRichTextVo initializeRichTextVo = initializeRichTextVoCaptor.getValue();
        assertThat(initializeRichTextVo.getRelatedObjectId()).isEqualTo(NOTE_ID);
        assertThat(initializeRichTextVo.getType()).isEqualTo(RichTextType.NOTE);
        assertThat(initializeRichTextVo.getValue()).isEmpty();
        assertThat(initializeRichTextVo.getCrdtState()).isEqualTo(BODY_STATE);
        verify(noteActivityService).initializeNoteInitializedActivity(ACCOUNT_ID, SESSION_ID, noteDto);
        verifyNoInteractions(noteRetrieveService);
    }

    @Test
    void should_initialize_note_under_a_parent_of_the_same_notebook() {
        NoteInitializeVo noteInitializeVo = buildInitializeVo(PARENT_NOTE_ID);
        Note note = buildNote(NOTE_ID, NOTEBOOK_ID, PARENT_NOTE_ID);
        RichTextDto richTextDto = new RichTextDto();
        richTextDto.setRichTextId(RICH_TEXT_ID);
        NoteDto noteDto = buildNoteDto();
        WorkspaceDto workspaceDto = new WorkspaceDto();
        workspaceDto.setUsername("acme");
        when(noteRetrieveService.existsByNoteIdAndNotebookId(PARENT_NOTE_ID, NOTEBOOK_ID)).thenReturn(true);
        when(noteEntityConverter.convert(noteInitializeVo)).thenReturn(note);
        when(noteRepository.save(note)).thenReturn(note);
        when(richTextInitializeService.initializeRichText(any(InitializeRichTextVo.class))).thenReturn(richTextDto);
        when(noteDtoConverter.convert(note)).thenReturn(noteDto);
        when(workspaceRetrieveService.retrieveWorkspaceWithId(WORKSPACE_ID)).thenReturn(workspaceDto);
        when(noteUrlConverter.noteUrl("acme", NOTEBOOK_ID, NOTE_ID)).thenReturn(NOTE_URL);

        NoteDto result = noteOperationService.initialize(noteInitializeVo);

        assertThat(result).isSameAs(noteDto);
        verify(noteRepository, times(2)).save(note);
    }

    @Test
    void should_throw_exception_when_parent_note_is_not_in_the_notebook_of_the_new_note() {
        NoteInitializeVo noteInitializeVo = buildInitializeVo(PARENT_NOTE_ID);
        when(noteRetrieveService.existsByNoteIdAndNotebookId(PARENT_NOTE_ID, NOTEBOOK_ID)).thenReturn(false);

        assertThatThrownBy(() -> noteOperationService.initialize(noteInitializeVo))
                .isInstanceOf(NotValidException.class);

        verifyNoInteractions(noteEntityConverter, noteRepository, richTextInitializeService, noteFtsRefreshService, noteActivityService);
    }

    @Test
    void should_update_title_under_note_lock_and_mark_search_index_dirty() {
        NoteUpdateVo noteUpdateVo = new NoteUpdateVo(NOTE_ID, "New title", ACCOUNT_ID, SESSION_ID);
        Note note = buildNote(NOTE_ID, NOTEBOOK_ID, null);
        note.setTitle("Old title");
        NoteDto noteDtoBeforeUpdate = buildNoteDto();
        when(noteRetrieveService.retrieveEntity(NOTE_ID)).thenReturn(note);
        when(noteDtoConverter.convert(note)).thenReturn(noteDtoBeforeUpdate);

        noteOperationService.update(noteUpdateVo);

        assertThat(note.getTitle()).isEqualTo("New title");
        verify(noteActivityService).initializeNoteTitleChangedActivity(ACCOUNT_ID, SESSION_ID, noteDtoBeforeUpdate, "New title");
        InOrder inOrder = Mockito.inOrder(noteLockService, noteRetrieveService, noteRepository, noteFtsRefreshService);
        inOrder.verify(noteLockService).lockForUpdate(NOTE_ID);
        inOrder.verify(noteRetrieveService).retrieveEntity(NOTE_ID);
        inOrder.verify(noteRepository).save(note);
        inOrder.verify(noteFtsRefreshService).markDirty();
        inOrder.verify(noteLockService).unLockForUpdate(NOTE_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_keep_title_when_new_title_is_not_given() {
        NoteUpdateVo noteUpdateVo = new NoteUpdateVo(NOTE_ID, null, ACCOUNT_ID, SESSION_ID);
        Note note = buildNote(NOTE_ID, NOTEBOOK_ID, null);
        note.setTitle("Old title");
        when(noteRetrieveService.retrieveEntity(NOTE_ID)).thenReturn(note);

        noteOperationService.update(noteUpdateVo);

        assertThat(note.getTitle()).isEqualTo("Old title");
        verify(noteRepository).save(note);
    }

    @Test
    void should_release_note_lock_when_updated_note_is_not_found() {
        NoteUpdateVo noteUpdateVo = new NoteUpdateVo(NOTE_ID, "New title", ACCOUNT_ID, SESSION_ID);
        when(noteRetrieveService.retrieveEntity(NOTE_ID)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> noteOperationService.update(noteUpdateVo))
                .isInstanceOf(NotFoundException.class);

        verify(noteLockService).unLockForUpdate(NOTE_ID);
        verifyNoInteractions(noteRepository, noteFtsRefreshService, noteActivityService);
    }

    @Test
    void should_not_change_anything_when_note_is_already_in_the_target_notebook() {
        Note note = buildNote(NOTE_ID, TARGET_NOTEBOOK_ID, PARENT_NOTE_ID);
        when(noteRetrieveService.retrieveEntity(NOTE_ID)).thenReturn(note);

        noteOperationService.changeNotebook(NOTE_ID, TARGET_NOTEBOOK_ID, ACCOUNT_ID, SESSION_ID);

        assertThat(note.getParentNoteId()).isEqualTo(PARENT_NOTE_ID);
        verifyNoInteractions(noteRepository, noteActivityService);
    }

    @Test
    void should_move_note_with_all_its_descendants_to_the_root_of_the_target_notebook() {
        Note note = buildNote(NOTE_ID, NOTEBOOK_ID, PARENT_NOTE_ID);
        Note child = buildNote(CHILD_NOTE_ID, NOTEBOOK_ID, NOTE_ID);
        Note grandchild = buildNote(GRANDCHILD_NOTE_ID, NOTEBOOK_ID, CHILD_NOTE_ID);
        NoteDto noteDtoBeforeChange = buildNoteDto();
        when(noteRetrieveService.retrieveEntity(NOTE_ID)).thenReturn(note);
        when(noteDtoConverter.convert(note)).thenReturn(noteDtoBeforeChange);
        when(noteRepository.findByNoteIdAndPassiveIdIsNull(NOTE_ID)).thenReturn(Optional.of(note));
        when(noteRepository.findByNoteIdAndPassiveIdIsNull(CHILD_NOTE_ID)).thenReturn(Optional.of(child));
        when(noteRepository.findByNoteIdAndPassiveIdIsNull(GRANDCHILD_NOTE_ID)).thenReturn(Optional.of(grandchild));
        when(noteRepository.findAllByParentNoteIdAndPassiveIdIsNull(NOTE_ID)).thenReturn(List.of(child));
        when(noteRepository.findAllByParentNoteIdAndPassiveIdIsNull(CHILD_NOTE_ID)).thenReturn(List.of(grandchild));
        when(noteRepository.findAllByParentNoteIdAndPassiveIdIsNull(GRANDCHILD_NOTE_ID)).thenReturn(List.of());

        noteOperationService.changeNotebook(NOTE_ID, TARGET_NOTEBOOK_ID, ACCOUNT_ID, SESSION_ID);

        assertThat(note.getNotebookId()).isEqualTo(TARGET_NOTEBOOK_ID);
        assertThat(note.getParentNoteId()).isNull();
        assertThat(child.getNotebookId()).isEqualTo(TARGET_NOTEBOOK_ID);
        assertThat(child.getParentNoteId()).isEqualTo(NOTE_ID);
        assertThat(grandchild.getNotebookId()).isEqualTo(TARGET_NOTEBOOK_ID);
        assertThat(grandchild.getParentNoteId()).isEqualTo(CHILD_NOTE_ID);
        verify(noteRepository).save(note);
        verify(noteRepository).save(child);
        verify(noteRepository).save(grandchild);
        verify(noteActivityService).initializeNoteNotebookChangedActivity(ACCOUNT_ID, SESSION_ID, noteDtoBeforeChange, TARGET_NOTEBOOK_ID);
    }

    @Test
    void should_move_note_to_the_root_of_its_notebook_when_parent_is_not_given() {
        Note note = buildNote(NOTE_ID, NOTEBOOK_ID, PARENT_NOTE_ID);
        NoteDto noteDtoBeforeMove = buildNoteDto();
        when(noteRetrieveService.retrieveEntity(NOTE_ID)).thenReturn(note);
        when(noteDtoConverter.convert(note)).thenReturn(noteDtoBeforeMove);

        noteOperationService.moveTo(NOTE_ID, null, ACCOUNT_ID, SESSION_ID);

        assertThat(note.getParentNoteId()).isNull();
        verify(noteActivityService).initializeNoteParentNoteChangedActivity(ACCOUNT_ID, SESSION_ID, noteDtoBeforeMove, null);
        InOrder inOrder = Mockito.inOrder(noteLockService, noteRetrieveService, noteRepository);
        inOrder.verify(noteLockService).lockForUpdate(NOTE_ID);
        inOrder.verify(noteRetrieveService).retrieveEntity(NOTE_ID);
        inOrder.verify(noteRepository).save(note);
        inOrder.verify(noteLockService).unLockForUpdate(NOTE_ID);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_move_note_under_a_parent_of_the_same_notebook_when_no_cycle_is_created() {
        Note note = buildNote(NOTE_ID, NOTEBOOK_ID, null);
        List<Object[]> parentPath = List.of(
                new Object[]{"note-root", null, "Root"},
                new Object[]{PARENT_NOTE_ID, "note-root", "Parent"}
        );
        when(noteRetrieveService.retrieveEntity(NOTE_ID)).thenReturn(note);
        when(noteRetrieveService.existsByNoteIdAndNotebookId(PARENT_NOTE_ID, NOTEBOOK_ID)).thenReturn(true);
        when(noteRepository.findNotePath(PARENT_NOTE_ID)).thenReturn(parentPath);

        noteOperationService.moveTo(NOTE_ID, PARENT_NOTE_ID, ACCOUNT_ID, SESSION_ID);

        assertThat(note.getParentNoteId()).isEqualTo(PARENT_NOTE_ID);
        verify(noteRepository).save(note);
        verify(noteLockService).unLockForUpdate(NOTE_ID);
    }

    @Test
    void should_throw_exception_when_new_parent_is_in_another_notebook() {
        Note note = buildNote(NOTE_ID, NOTEBOOK_ID, null);
        when(noteRetrieveService.retrieveEntity(NOTE_ID)).thenReturn(note);
        when(noteRetrieveService.existsByNoteIdAndNotebookId(PARENT_NOTE_ID, NOTEBOOK_ID)).thenReturn(false);

        assertThatThrownBy(() -> noteOperationService.moveTo(NOTE_ID, PARENT_NOTE_ID, ACCOUNT_ID, SESSION_ID))
                .isInstanceOf(NotValidException.class);

        assertThat(note.getParentNoteId()).isNull();
        verify(noteRepository, never()).save(any(Note.class));
        verifyNoInteractions(noteActivityService);
        verify(noteLockService).unLockForUpdate(NOTE_ID);
    }

    @Test
    void should_throw_exception_when_note_is_moved_under_itself() {
        Note note = buildNote(NOTE_ID, NOTEBOOK_ID, null);
        when(noteRetrieveService.retrieveEntity(NOTE_ID)).thenReturn(note);
        when(noteRetrieveService.existsByNoteIdAndNotebookId(NOTE_ID, NOTEBOOK_ID)).thenReturn(true);

        assertThatThrownBy(() -> noteOperationService.moveTo(NOTE_ID, NOTE_ID, ACCOUNT_ID, SESSION_ID))
                .isInstanceOf(NotValidException.class);

        verify(noteRepository, never()).findNotePath(NOTE_ID);
        verify(noteRepository, never()).save(any(Note.class));
        verifyNoInteractions(noteActivityService);
        verify(noteLockService).unLockForUpdate(NOTE_ID);
    }

    @Test
    void should_throw_exception_when_note_is_moved_under_its_own_descendant() {
        Note note = buildNote(NOTE_ID, NOTEBOOK_ID, null);
        List<Object[]> grandchildPath = List.of(
                new Object[]{NOTE_ID, null, "Root"},
                new Object[]{CHILD_NOTE_ID, NOTE_ID, "Child"},
                new Object[]{GRANDCHILD_NOTE_ID, CHILD_NOTE_ID, "Grandchild"}
        );
        when(noteRetrieveService.retrieveEntity(NOTE_ID)).thenReturn(note);
        when(noteRetrieveService.existsByNoteIdAndNotebookId(GRANDCHILD_NOTE_ID, NOTEBOOK_ID)).thenReturn(true);
        when(noteRepository.findNotePath(GRANDCHILD_NOTE_ID)).thenReturn(grandchildPath);

        assertThatThrownBy(() -> noteOperationService.moveTo(NOTE_ID, GRANDCHILD_NOTE_ID, ACCOUNT_ID, SESSION_ID))
                .isInstanceOf(NotValidException.class);

        assertThat(note.getParentNoteId()).isNull();
        verify(noteRepository, never()).save(any(Note.class));
        verifyNoInteractions(noteActivityService);
        verify(noteLockService).unLockForUpdate(NOTE_ID);
    }

    @Test
    void should_passivize_note_with_its_descendants_and_their_tag_assignments() {
        Note note = buildNote(NOTE_ID, NOTEBOOK_ID, null);
        Note child = buildNote(CHILD_NOTE_ID, NOTEBOOK_ID, NOTE_ID);
        NoteDto noteDtoBeforeDelete = buildNoteDto();
        when(noteRepository.findByNoteIdAndPassiveIdIsNull(NOTE_ID)).thenReturn(Optional.of(note));
        when(noteDtoConverter.convert(note)).thenReturn(noteDtoBeforeDelete);
        when(noteRepository.findByNoteIdAndPassiveIdIsNull(CHILD_NOTE_ID)).thenReturn(Optional.of(child));
        when(noteRepository.findAllByParentNoteIdAndPassiveIdIsNull(NOTE_ID)).thenReturn(List.of(child));
        when(noteRepository.findAllByParentNoteIdAndPassiveIdIsNull(CHILD_NOTE_ID)).thenReturn(List.of());

        noteOperationService.delete(NOTE_ID, PASSIVE_ID, ACCOUNT_ID, SESSION_ID);

        assertThat(note.getPassiveId()).isEqualTo(PASSIVE_ID);
        assertThat(child.getPassiveId()).isEqualTo(PASSIVE_ID);
        InOrder inOrder = Mockito.inOrder(noteRepository, noteTagAssignmentOperationService, noteFtsRefreshService);
        inOrder.verify(noteRepository).save(note);
        inOrder.verify(noteTagAssignmentOperationService).removeAllByNote(NOTE_ID, PASSIVE_ID);
        inOrder.verify(noteRepository).save(child);
        inOrder.verify(noteTagAssignmentOperationService).removeAllByNote(CHILD_NOTE_ID, PASSIVE_ID);
        inOrder.verify(noteFtsRefreshService).markDirty();
        verify(noteActivityService).initializeNoteDeletedActivity(ACCOUNT_ID, SESSION_ID, noteDtoBeforeDelete);
    }

    @Test
    void should_only_mark_search_index_dirty_when_deleted_note_is_already_passive() {
        when(noteRepository.findByNoteIdAndPassiveIdIsNull(NOTE_ID)).thenReturn(Optional.empty());

        noteOperationService.delete(NOTE_ID, PASSIVE_ID, ACCOUNT_ID, SESSION_ID);

        verify(noteRepository, never()).save(any(Note.class));
        verifyNoInteractions(noteTagAssignmentOperationService, noteActivityService);
        verify(noteFtsRefreshService).markDirty();
    }

    @Test
    void should_passivize_every_note_and_tag_assignment_of_a_notebook() {
        noteOperationService.deleteAllByNotebook(NOTEBOOK_ID, PASSIVE_ID);

        InOrder inOrder = Mockito.inOrder(noteTagAssignmentOperationService, noteRepository, noteFtsRefreshService);
        inOrder.verify(noteTagAssignmentOperationService).removeAllByNotebook(NOTEBOOK_ID, PASSIVE_ID);
        inOrder.verify(noteRepository).passivizeAllByNotebookId(NOTEBOOK_ID, PASSIVE_ID);
        inOrder.verify(noteFtsRefreshService).markDirty();
        inOrder.verifyNoMoreInteractions();
    }

    private NoteInitializeVo buildInitializeVo(String parentNoteId) {
        NoteInitializeVo noteInitializeVo = new NoteInitializeVo();
        noteInitializeVo.setWorkspaceId(WORKSPACE_ID);
        noteInitializeVo.setNotebookId(NOTEBOOK_ID);
        noteInitializeVo.setOwnerId(ACCOUNT_ID);
        noteInitializeVo.setOwnerSessionId(SESSION_ID);
        noteInitializeVo.setParentNoteId(parentNoteId);
        noteInitializeVo.setBodyState(BODY_STATE);
        return noteInitializeVo;
    }

    private Note buildNote(String noteId, String notebookId, String parentNoteId) {
        Note note = new Note();
        note.setNoteId(noteId);
        note.setWorkspaceId(WORKSPACE_ID);
        note.setNotebookId(notebookId);
        note.setParentNoteId(parentNoteId);
        return note;
    }

    private NoteDto buildNoteDto() {
        NoteDto noteDto = new NoteDto();
        noteDto.setNoteId(NOTE_ID);
        noteDto.setWorkspaceId(WORKSPACE_ID);
        noteDto.setNotebookId(NOTEBOOK_ID);
        return noteDto;
    }
}

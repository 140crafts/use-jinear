package co.jinear.core.service.note;

import co.jinear.core.converter.note.NoteDtoConverter;
import co.jinear.core.converter.note.NoteEntityConverter;
import co.jinear.core.converter.note.NoteUrlConverter;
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
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class NoteOperationService {

    private final NoteRepository noteRepository;
    private final NoteEntityConverter noteEntityConverter;
    private final NoteRetrieveService noteRetrieveService;
    private final RichTextInitializeService richTextInitializeService;
    private final NoteTagAssignmentOperationService noteTagAssignmentOperationService;
    private final NoteDtoConverter noteDtoConverter;
    private final NoteLockService noteLockService;
    private final NoteFtsRefreshService noteFtsRefreshService;
    private final WorkspaceRetrieveService workspaceRetrieveService;
    private final NoteUrlConverter noteUrlConverter;
    private final NoteActivityService noteActivityService;

    @Transactional
    public NoteDto initialize(NoteInitializeVo noteInitializeVo) {
        log.info("Initialize note has started. noteInitializeVo: {}", noteInitializeVo);
        validateParentNoteIsWithinSameNotebook(noteInitializeVo.getParentNoteId(), noteInitializeVo.getNotebookId());
        Note note = noteEntityConverter.convert(noteInitializeVo);
        Note initialized = noteRepository.save(note);
        String richTextId = initializeRichTextBody(initialized.getNoteId(), noteInitializeVo.getBodyState());
        initialized.setRichTextId(richTextId);
        Note saved = noteRepository.save(initialized);
        noteFtsRefreshService.markDirty();
        NoteDto noteDto = noteDtoConverter.convert(saved);
        fillCreatedNoteUrl(noteDto);
        noteActivityService.initializeNoteInitializedActivity(noteInitializeVo.getOwnerId(), noteInitializeVo.getOwnerSessionId(), noteDto);
        return noteDto;
    }

    public void update(NoteUpdateVo noteUpdateVo) {
        log.info("Update note has started. noteUpdateVo: {}", noteUpdateVo);
        noteLockService.lockForUpdate(noteUpdateVo.getNoteId());
        try {
            Note note = noteRetrieveService.retrieveEntity(noteUpdateVo.getNoteId());
            NoteDto noteDtoBeforeUpdate = noteDtoConverter.convert(note);
            Optional.of(noteUpdateVo).map(NoteUpdateVo::getTitle).ifPresent(note::setTitle);
            noteRepository.save(note);
            noteFtsRefreshService.markDirty();
            noteActivityService.initializeNoteTitleChangedActivity(noteUpdateVo.getPerformedBy(), noteUpdateVo.getPerformedBySessionId(), noteDtoBeforeUpdate, note.getTitle());
        } finally {
            noteLockService.unLockForUpdate(noteUpdateVo.getNoteId());
        }
    }

    @Transactional
    public void changeNotebook(String noteId, String notebookId, String performedBy, String performedBySessionId) {
        log.info("Change note notebook has started. noteId: {}, notebookId: {}", noteId, notebookId);
        Note note = noteRetrieveService.retrieveEntity(noteId);
        if (notebookId.equals(note.getNotebookId())) {
            return;
        }
        NoteDto noteDtoBeforeChange = noteDtoConverter.convert(note);
        note.setParentNoteId(null);
        Deque<String> queue = new ArrayDeque<>();
        queue.add(noteId);
        while (!queue.isEmpty()) {
            String currentId = queue.poll();
            noteRepository.findByNoteIdAndPassiveIdIsNull(currentId)
                    .ifPresent(current -> {
                        current.setNotebookId(notebookId);
                        noteRepository.save(current);
                        noteRepository.findAllByParentNoteIdAndPassiveIdIsNull(current.getNoteId())
                                .forEach(child -> queue.add(child.getNoteId()));
                    });
        }
        noteActivityService.initializeNoteNotebookChangedActivity(performedBy, performedBySessionId, noteDtoBeforeChange, notebookId);
    }

    public void moveTo(String noteId, String parentNoteId, String performedBy, String performedBySessionId) {
        log.info("Move note has started. noteId: {}, parentNoteId: {}", noteId, parentNoteId);
        noteLockService.lockForUpdate(noteId);
        try {
            Note note = noteRetrieveService.retrieveEntity(noteId);
            if (Objects.nonNull(parentNoteId)) {
                validateParentNoteIsWithinSameNotebook(parentNoteId, note.getNotebookId());
                validateNotCreatingCycle(noteId, parentNoteId);
            }
            NoteDto noteDtoBeforeMove = noteDtoConverter.convert(note);
            note.setParentNoteId(parentNoteId);
            noteRepository.save(note);
            noteActivityService.initializeNoteParentNoteChangedActivity(performedBy, performedBySessionId, noteDtoBeforeMove, parentNoteId);
        } finally {
            noteLockService.unLockForUpdate(noteId);
        }
    }

    @Transactional
    public void delete(String noteId, String passiveId, String performedBy, String performedBySessionId) {
        log.info("Delete note has started. noteId: {}, passiveId: {}", noteId, passiveId);
        Optional<NoteDto> noteDtoBeforeDelete = noteRepository.findByNoteIdAndPassiveIdIsNull(noteId).map(noteDtoConverter::convert);
        Deque<String> queue = new ArrayDeque<>();
        queue.add(noteId);
        while (!queue.isEmpty()) {
            String currentId = queue.poll();
            noteRepository.findByNoteIdAndPassiveIdIsNull(currentId)
                    .ifPresent(note -> {
                        note.setPassiveId(passiveId);
                        noteRepository.save(note);
                        noteTagAssignmentOperationService.removeAllByNote(note.getNoteId(), passiveId);
                        noteRepository.findAllByParentNoteIdAndPassiveIdIsNull(note.getNoteId())
                                .forEach(child -> queue.add(child.getNoteId()));
                    });
        }
        noteFtsRefreshService.markDirty();
        noteDtoBeforeDelete.ifPresent(noteDto -> noteActivityService.initializeNoteDeletedActivity(performedBy, performedBySessionId, noteDto));
    }

    @Transactional
    public void deleteAllByNotebook(String notebookId, String passiveId) {
        log.info("Delete all notes by notebook has started. notebookId: {}, passiveId: {}", notebookId, passiveId);
        noteTagAssignmentOperationService.removeAllByNotebook(notebookId, passiveId);
        noteRepository.passivizeAllByNotebookId(notebookId, passiveId);
        noteFtsRefreshService.markDirty();
    }

    private void fillCreatedNoteUrl(NoteDto noteDto) {
        // The saved Note is the instance this request created, so its workspace relation is still null.
        WorkspaceDto workspace = workspaceRetrieveService.retrieveWorkspaceWithId(noteDto.getWorkspaceId());
        String url = noteUrlConverter.noteUrl(workspace.getUsername(), noteDto.getNotebookId(), noteDto.getNoteId());
        noteDto.setUrl(url);
    }

    private String initializeRichTextBody(String noteId, String bodyState) {
        InitializeRichTextVo initializeRichTextVo = new InitializeRichTextVo();
        initializeRichTextVo.setRelatedObjectId(noteId);
        initializeRichTextVo.setType(RichTextType.NOTE);
        initializeRichTextVo.setValue("");
        initializeRichTextVo.setCrdtState(bodyState);
        RichTextDto richTextDto = richTextInitializeService.initializeRichText(initializeRichTextVo);
        return richTextDto.getRichTextId();
    }

    private void validateParentNoteIsWithinSameNotebook(String parentNoteId, String notebookId) {
        if (Objects.nonNull(parentNoteId) && !noteRetrieveService.existsByNoteIdAndNotebookId(parentNoteId, notebookId)) {
            log.info("Parent note is not within the same notebook. parentNoteId: {}, notebookId: {}", parentNoteId, notebookId);
            throw new NotValidException();
        }
    }

    private void validateNotCreatingCycle(String noteId, String parentNoteId) {
        if (noteId.equals(parentNoteId)) {
            throw new NotValidException();
        }
        List<Object[]> parentPath = noteRepository.findNotePath(parentNoteId);
        boolean noteIsAncestorOfParent = parentPath.stream()
                .anyMatch(row -> noteId.equals(row[0]));
        if (noteIsAncestorOfParent) {
            log.info("Move would create a cycle. noteId: {}, parentNoteId: {}", noteId, parentNoteId);
            throw new NotValidException();
        }
    }
}

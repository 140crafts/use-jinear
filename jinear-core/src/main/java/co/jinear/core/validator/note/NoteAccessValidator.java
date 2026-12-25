package co.jinear.core.validator.note;

import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.note.NoteDto;
import co.jinear.core.model.dto.notebook.NotebookDto;
import co.jinear.core.service.note.notebook.NotebookRetrieveService;
import co.jinear.core.validator.notebook.NotebookAccessValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class NoteAccessValidator {

    private final WorkspaceValidator workspaceValidator;
    private final NotebookRetrieveService notebookRetrieveService;
    private final NotebookAccessValidator notebookAccessValidator;

    public void validateCanCreate(String accountId, String workspaceId, String notebookId) {
        workspaceValidator.validateHasAccess(accountId, workspaceId);
        if (Objects.nonNull(notebookId)) {
            validateNotebookInWorkspace(accountId, workspaceId, notebookId);
        }
    }

    public void validateCanRead(String accountId, String workspaceId, NoteDto note) {
        workspaceValidator.validateHasAccess(accountId, workspaceId);
        validateNoteAccess(accountId, workspaceId, note);
    }

    public void validateCanEdit(String accountId, String workspaceId, NoteDto note) {
        workspaceValidator.validateHasAccess(accountId, workspaceId);
        validateNoteAccess(accountId, workspaceId, note);
    }

    public boolean hasNoteAccess(String accountId, NoteDto note) {
        return workspaceValidator.isAccountWorkspaceMember(accountId, note.getWorkspaceId())
                && isNoteOwnerOrCanReadNotebook(accountId, note);
    }

    public List<NoteDto> filterReadable(String accountId, String workspaceId, List<NoteDto> notes) {
        Set<String> readableNotebookIds = retrieveReadableNotebookIds(accountId, workspaceId, notes);
        return notes.stream()
                .filter(note -> isReadable(accountId, workspaceId, note, readableNotebookIds))
                .toList();
    }

    private boolean isNoteOwnerOrCanReadNotebook(String accountId, NoteDto note) {
        return accountId.equalsIgnoreCase(note.getOwnerId())
                || (Objects.nonNull(note.getNotebookId()) && canReadNotebook(accountId, note.getWorkspaceId(), note.getNotebookId()));
    }

    private Set<String> retrieveReadableNotebookIds(String accountId, String workspaceId, List<NoteDto> notes) {
        return notes.stream()
                .map(NoteDto::getNotebookId)
                .filter(Objects::nonNull)
                .distinct()
                .filter(notebookId -> canReadNotebook(accountId, workspaceId, notebookId))
                .collect(Collectors.toSet());
    }

    private boolean canReadNotebook(String accountId, String workspaceId, String notebookId) {
        return notebookRetrieveService.retrieveOptional(notebookId)
                .filter(notebook -> workspaceId.equalsIgnoreCase(notebook.getWorkspaceId()))
                .map(notebook -> notebookAccessValidator.hasAccess(accountId, notebook))
                .orElse(Boolean.FALSE);
    }

    private boolean isReadable(String accountId, String workspaceId, NoteDto note, Set<String> readableNotebookIds) {
        if (!workspaceId.equalsIgnoreCase(note.getWorkspaceId())) {
            return false;
        }
        if (accountId.equalsIgnoreCase(note.getOwnerId())) {
            return true;
        }
        return Objects.nonNull(note.getNotebookId()) && readableNotebookIds.contains(note.getNotebookId());
    }

    private void validateNoteAccess(String accountId, String workspaceId, NoteDto note) {
        if (!workspaceId.equalsIgnoreCase(note.getWorkspaceId())) {
            throw new NoAccessException();
        }
        if (!accountId.equalsIgnoreCase(note.getOwnerId())) {
            validateNonOwnerAccess(accountId, workspaceId, note);
        }
    }

    private void validateNonOwnerAccess(String accountId, String workspaceId, NoteDto note) {
        if (Objects.isNull(note.getNotebookId())) {
            log.info("Someone other than draft note owner trying to access/modify. accountId: {}, workspaceId: {}, noteId: {}", accountId, workspaceId, note.getNoteId());
            throw new NoAccessException();
        }
        validateNotebookInWorkspace(accountId, workspaceId, note.getNotebookId());
    }

    private void validateNotebookInWorkspace(String accountId, String workspaceId, String notebookId) {
        NotebookDto notebook = notebookRetrieveService.retrieve(notebookId);
        if (!workspaceId.equalsIgnoreCase(notebook.getWorkspaceId())) {
            throw new NoAccessException();
        }
        notebookAccessValidator.validateHasAccess(accountId, notebook);
    }
}

package co.jinear.core.service.note.notetag;

import co.jinear.core.model.dto.note.NoteDto;
import co.jinear.core.model.entity.note.NoteTagAssignment;
import co.jinear.core.repository.notetag.NoteTagAssignmentRepository;
import co.jinear.core.service.passive.PassiveService;
import co.jinear.core.system.NormalizeHelper;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class NoteTagAssignmentOperationService {

    private final NoteTagAssignmentRepository noteTagAssignmentRepository;
    private final PassiveService passiveService;
    private final NoteTagActivityService noteTagActivityService;

    public void assign(NoteDto noteDto, String noteTagId, String performedBy, String performedBySessionId) {
        String noteId = noteDto.getNoteId();
        log.info("Assign note tag has started. noteId: {}, noteTagId: {}", noteId, noteTagId);
        if (noteTagAssignmentRepository.existsByNoteIdAndNoteTagIdAndPassiveIdIsNull(noteId, noteTagId)) {
            log.info("Note tag is already assigned. Skipping. noteId: {}, noteTagId: {}", noteId, noteTagId);
            return;
        }
        NoteTagAssignment assignment = new NoteTagAssignment();
        assignment.setNoteId(noteId);
        assignment.setNoteTagId(noteTagId);
        noteTagAssignmentRepository.save(assignment);
        noteTagActivityService.initializeNoteTagAssignedActivity(performedBy, performedBySessionId, noteDto, noteTagId);
    }

    public void unassign(NoteDto noteDto, String noteTagId, String passiveId, String performedBy, String performedBySessionId) {
        String noteId = noteDto.getNoteId();
        log.info("Unassign note tag has started. noteId: {}, noteTagId: {}, passiveId: {}", noteId, noteTagId, passiveId);
        Optional<NoteTagAssignment> activeAssignment = noteTagAssignmentRepository.findFirstByNoteIdAndNoteTagIdAndPassiveIdIsNull(noteId, noteTagId);
        activeAssignment.ifPresent(assignment -> remove(assignment, passiveId, noteDto, performedBy, performedBySessionId));
    }

    @Transactional
    public String updateAs(NoteDto noteDto, List<String> noteTagIds, String performedBy, String performedBySessionId) {
        String noteId = noteDto.getNoteId();
        log.info("Update note tag assignments as has started. noteId: {}, noteTagIds: {}", noteId, NormalizeHelper.listToString(noteTagIds));
        List<NoteTagAssignment> currentAssignments = noteTagAssignmentRepository.findAllByNoteIdAndPassiveIdIsNull(noteId);
        String passiveId = removeMissing(currentAssignments, noteTagIds, noteDto, performedBy, performedBySessionId);
        assignNew(noteDto, currentAssignments, noteTagIds, performedBy, performedBySessionId);
        return passiveId;
    }

    private String removeMissing(List<NoteTagAssignment> currentAssignments, List<String> noteTagIds, NoteDto noteDto, String performedBy, String performedBySessionId) {
        List<NoteTagAssignment> assignmentsToBeRemoved = currentAssignments.stream()
                .filter(assignment -> !noteTagIds.contains(assignment.getNoteTagId()))
                .toList();
        String passiveId = assignmentsToBeRemoved.isEmpty() ? null : passiveService.createUserActionPassive();
        assignmentsToBeRemoved.forEach(assignment -> remove(assignment, passiveId, noteDto, performedBy, performedBySessionId));
        return passiveId;
    }

    private void remove(NoteTagAssignment assignment, String passiveId, NoteDto noteDto, String performedBy, String performedBySessionId) {
        assignment.setPassiveId(passiveId);
        noteTagAssignmentRepository.save(assignment);
        noteTagActivityService.initializeNoteTagUnassignedActivity(performedBy, performedBySessionId, noteDto, assignment.getNoteTagId());
    }

    private void assignNew(NoteDto noteDto, List<NoteTagAssignment> currentAssignments, List<String> noteTagIds, String performedBy, String performedBySessionId) {
        List<String> alreadyAssignedTagIds = currentAssignments.stream().map(NoteTagAssignment::getNoteTagId).toList();
        noteTagIds.stream()
                .filter(noteTagId -> !alreadyAssignedTagIds.contains(noteTagId))
                .forEach(noteTagId -> assign(noteDto, noteTagId, performedBy, performedBySessionId));
    }

    @Transactional
    public void removeAllByNote(String noteId, String passiveId) {
        log.info("Remove all tag assignments by note has started. noteId: {}, passiveId: {}", noteId, passiveId);
        noteTagAssignmentRepository.passivizeAllByNoteId(noteId, passiveId);
    }

    @Transactional
    public void removeAllByTag(String noteTagId, String passiveId) {
        log.info("Remove all tag assignments by tag has started. noteTagId: {}, passiveId: {}", noteTagId, passiveId);
        noteTagAssignmentRepository.passivizeAllByNoteTagId(noteTagId, passiveId);
    }

    @Transactional
    public void removeAllByNotebook(String notebookId, String passiveId) {
        log.info("Remove all tag assignments by notebook has started. notebookId: {}, passiveId: {}", notebookId, passiveId);
        noteTagAssignmentRepository.passivizeAllByNotebookId(notebookId, passiveId);
    }
}

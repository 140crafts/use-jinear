package co.jinear.core.service.note.notetag;

import co.jinear.core.converter.notetag.NoteTagDtoConverter;
import co.jinear.core.converter.notetag.NoteTagEntityConverter;
import co.jinear.core.model.dto.notetag.NoteTagDto;
import co.jinear.core.model.entity.note.NoteTag;
import co.jinear.core.model.vo.notetag.NoteTagInitializeVo;
import co.jinear.core.model.vo.notetag.NoteTagUpdateVo;
import co.jinear.core.repository.notetag.NoteTagRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class NoteTagOperationService {

    private final NoteTagRepository noteTagRepository;
    private final NoteTagRetrieveService noteTagRetrieveService;
    private final NoteTagEntityConverter noteTagEntityConverter;
    private final NoteTagAssignmentOperationService noteTagAssignmentOperationService;
    private final NoteTagDtoConverter noteTagDtoConverter;
    private final NoteTagActivityService noteTagActivityService;

    public String initialize(NoteTagInitializeVo noteTagInitializeVo) {
        log.info("Initialize note tag has started. noteTagInitializeVo: {}", noteTagInitializeVo);
        NoteTag noteTag = noteTagEntityConverter.convert(noteTagInitializeVo);
        NoteTag saved = noteTagRepository.save(noteTag);
        NoteTagDto noteTagDto = noteTagDtoConverter.convert(saved);
        noteTagActivityService.initializeNoteTagInitializedActivity(noteTagInitializeVo.getPerformedBy(), noteTagInitializeVo.getPerformedBySessionId(), noteTagDto);
        return saved.getNoteTagId();
    }

    public void update(NoteTagUpdateVo noteTagUpdateVo) {
        log.info("Update note tag has started. noteTagUpdateVo: {}", noteTagUpdateVo);
        NoteTag noteTag = noteTagRetrieveService.retrieveEntity(noteTagUpdateVo.getNoteTagId());
        NoteTagDto noteTagDtoBeforeUpdate = noteTagDtoConverter.convert(noteTag);
        noteTag.setName(noteTagUpdateVo.getName());
        noteTag.setColor(noteTagUpdateVo.getColor());
        noteTagRepository.save(noteTag);
        NoteTagDto noteTagDtoAfterUpdate = noteTagDtoConverter.convert(noteTag);
        noteTagActivityService.initializeNoteTagNameAndColorChangedActivities(noteTagUpdateVo.getPerformedBy(), noteTagUpdateVo.getPerformedBySessionId(), noteTagDtoBeforeUpdate, noteTagDtoAfterUpdate);
    }

    @Transactional
    public void delete(String noteTagId, String passiveId, String performedBy, String performedBySessionId) {
        log.info("Delete note tag has started. noteTagId: {}, passiveId: {}", noteTagId, passiveId);
        noteTagAssignmentOperationService.removeAllByTag(noteTagId, passiveId);
        NoteTag noteTag = noteTagRetrieveService.retrieveEntity(noteTagId);
        NoteTagDto noteTagDtoBeforeDelete = noteTagDtoConverter.convert(noteTag);
        noteTag.setPassiveId(passiveId);
        noteTagRepository.save(noteTag);
        noteTagActivityService.initializeNoteTagDeletedActivity(performedBy, performedBySessionId, noteTagDtoBeforeDelete);
    }

    @Transactional
    public void deleteAllByNotebook(String notebookId, String passiveId) {
        log.info("Delete all note tags by notebook has started. notebookId: {}, passiveId: {}", notebookId, passiveId);
        noteTagRepository.passivizeAllByNotebookId(notebookId, passiveId);
    }
}

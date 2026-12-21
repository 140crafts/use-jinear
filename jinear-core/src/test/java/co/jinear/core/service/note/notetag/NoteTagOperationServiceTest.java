package co.jinear.core.service.note.notetag;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.notetag.NoteTagDtoConverter;
import co.jinear.core.converter.notetag.NoteTagEntityConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.notetag.NoteTagDto;
import co.jinear.core.model.entity.note.NoteTag;
import co.jinear.core.model.vo.notetag.NoteTagInitializeVo;
import co.jinear.core.model.vo.notetag.NoteTagUpdateVo;
import co.jinear.core.repository.notetag.NoteTagRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class NoteTagOperationServiceTest extends BaseTest {

    private static final String NOTE_TAG_ID = "note-tag-1";
    private static final String NOTEBOOK_ID = "notebook-1";
    private static final String PASSIVE_ID = "passive-1";
    private static final String ACCOUNT_ID = "account-1";
    private static final String SESSION_ID = "session-1";

    @Mock
    private NoteTagRepository noteTagRepository;
    @Mock
    private NoteTagRetrieveService noteTagRetrieveService;
    @Mock
    private NoteTagEntityConverter noteTagEntityConverter;
    @Mock
    private NoteTagAssignmentOperationService noteTagAssignmentOperationService;
    @Mock
    private NoteTagDtoConverter noteTagDtoConverter;
    @Mock
    private NoteTagActivityService noteTagActivityService;

    private NoteTagOperationService noteTagOperationService;

    @BeforeEach
    void setUp() {
        noteTagOperationService = new NoteTagOperationService(
                noteTagRepository,
                noteTagRetrieveService,
                noteTagEntityConverter,
                noteTagAssignmentOperationService,
                noteTagDtoConverter,
                noteTagActivityService
        );
    }

    @Test
    void should_save_converted_note_tag_initialize_its_activity_and_return_its_id() {
        NoteTagInitializeVo noteTagInitializeVo = new NoteTagInitializeVo();
        noteTagInitializeVo.setPerformedBy(ACCOUNT_ID);
        noteTagInitializeVo.setPerformedBySessionId(SESSION_ID);
        NoteTag noteTag = new NoteTag();
        NoteTag saved = new NoteTag();
        saved.setNoteTagId(NOTE_TAG_ID);
        NoteTagDto savedNoteTagDto = new NoteTagDto();
        when(noteTagEntityConverter.convert(noteTagInitializeVo)).thenReturn(noteTag);
        when(noteTagRepository.save(noteTag)).thenReturn(saved);
        when(noteTagDtoConverter.convert(saved)).thenReturn(savedNoteTagDto);

        String noteTagId = noteTagOperationService.initialize(noteTagInitializeVo);

        assertThat(noteTagId).isEqualTo(NOTE_TAG_ID);
        verify(noteTagActivityService).initializeNoteTagInitializedActivity(ACCOUNT_ID, SESSION_ID, savedNoteTagDto);
    }

    @Test
    void should_update_name_and_color_and_initialize_activities_with_tag_before_and_after_update() {
        NoteTagUpdateVo noteTagUpdateVo = new NoteTagUpdateVo();
        noteTagUpdateVo.setNoteTagId(NOTE_TAG_ID);
        noteTagUpdateVo.setName("critical");
        noteTagUpdateVo.setColor("C92A2A");
        noteTagUpdateVo.setPerformedBy(ACCOUNT_ID);
        noteTagUpdateVo.setPerformedBySessionId(SESSION_ID);
        NoteTag noteTag = new NoteTag();
        noteTag.setName("urgent");
        noteTag.setColor("F76707");
        NoteTagDto noteTagDtoBeforeUpdate = new NoteTagDto();
        NoteTagDto noteTagDtoAfterUpdate = new NoteTagDto();
        when(noteTagRetrieveService.retrieveEntity(NOTE_TAG_ID)).thenReturn(noteTag);
        when(noteTagDtoConverter.convert(noteTag)).thenReturn(noteTagDtoBeforeUpdate, noteTagDtoAfterUpdate);

        noteTagOperationService.update(noteTagUpdateVo);

        assertThat(noteTag.getName()).isEqualTo("critical");
        assertThat(noteTag.getColor()).isEqualTo("C92A2A");
        verify(noteTagRepository).save(noteTag);
        verify(noteTagActivityService).initializeNoteTagNameAndColorChangedActivities(ACCOUNT_ID, SESSION_ID, noteTagDtoBeforeUpdate, noteTagDtoAfterUpdate);
    }

    @Test
    void should_throw_exception_when_updated_tag_does_not_exist() {
        NoteTagUpdateVo noteTagUpdateVo = new NoteTagUpdateVo();
        noteTagUpdateVo.setNoteTagId(NOTE_TAG_ID);
        when(noteTagRetrieveService.retrieveEntity(NOTE_TAG_ID)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> noteTagOperationService.update(noteTagUpdateVo))
                .isInstanceOf(NotFoundException.class);

        verify(noteTagRepository, never()).save(any(NoteTag.class));
        verifyNoInteractions(noteTagActivityService);
    }

    @Test
    void should_passivize_tag_assignments_then_the_tag() {
        NoteTag noteTag = new NoteTag();
        NoteTagDto noteTagDtoBeforeDelete = new NoteTagDto();
        when(noteTagRetrieveService.retrieveEntity(NOTE_TAG_ID)).thenReturn(noteTag);
        when(noteTagDtoConverter.convert(noteTag)).thenReturn(noteTagDtoBeforeDelete);

        noteTagOperationService.delete(NOTE_TAG_ID, PASSIVE_ID, ACCOUNT_ID, SESSION_ID);

        assertThat(noteTag.getPassiveId()).isEqualTo(PASSIVE_ID);
        InOrder inOrder = Mockito.inOrder(noteTagAssignmentOperationService, noteTagRetrieveService, noteTagRepository);
        inOrder.verify(noteTagAssignmentOperationService).removeAllByTag(NOTE_TAG_ID, PASSIVE_ID);
        inOrder.verify(noteTagRetrieveService).retrieveEntity(NOTE_TAG_ID);
        inOrder.verify(noteTagRepository).save(noteTag);
        inOrder.verifyNoMoreInteractions();
        verify(noteTagActivityService).initializeNoteTagDeletedActivity(ACCOUNT_ID, SESSION_ID, noteTagDtoBeforeDelete);
    }

    @Test
    void should_not_initialize_any_activity_when_every_tag_of_a_notebook_is_passivized() {
        noteTagOperationService.deleteAllByNotebook(NOTEBOOK_ID, PASSIVE_ID);

        verifyNoInteractions(noteTagActivityService);
    }

    @Test
    void should_passivize_every_tag_of_a_notebook() {
        noteTagOperationService.deleteAllByNotebook(NOTEBOOK_ID, PASSIVE_ID);

        verify(noteTagRepository).passivizeAllByNotebookId(NOTEBOOK_ID, PASSIVE_ID);
    }
}

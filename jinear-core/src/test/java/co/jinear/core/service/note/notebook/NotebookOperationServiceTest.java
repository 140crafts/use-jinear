package co.jinear.core.service.note.notebook;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.notebook.NotebookDtoConverter;
import co.jinear.core.converter.notebook.NotebookEntityConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.notebook.NotebookDto;
import co.jinear.core.model.entity.note.Notebook;
import co.jinear.core.model.enumtype.notebook.NotebookVisibilityType;
import co.jinear.core.model.vo.notebook.NotebookInitializeVo;
import co.jinear.core.model.vo.notebook.NotebookUpdateVo;
import co.jinear.core.repository.notebook.NotebookRepository;
import co.jinear.core.service.note.NoteOperationService;
import co.jinear.core.service.note.notetag.NoteTagOperationService;
import co.jinear.core.service.passive.PassiveService;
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

class NotebookOperationServiceTest extends BaseTest {

    private static final String NOTEBOOK_ID = "notebook-1";
    private static final String PASSIVE_ID = "passive-1";
    private static final String ACCOUNT_ID = "account-1";
    private static final String SESSION_ID = "session-1";

    @Mock
    private NotebookRepository notebookRepository;
    @Mock
    private NotebookRetrieveService notebookRetrieveService;
    @Mock
    private NotebookEntityConverter notebookEntityConverter;
    @Mock
    private NotebookMemberOperationService notebookMemberOperationService;
    @Mock
    private NoteOperationService noteOperationService;
    @Mock
    private NoteTagOperationService noteTagOperationService;
    @Mock
    private PassiveService passiveService;
    @Mock
    private NotebookDtoConverter notebookDtoConverter;
    @Mock
    private NotebookActivityService notebookActivityService;

    private NotebookOperationService notebookOperationService;

    @BeforeEach
    void setUp() {
        notebookOperationService = new NotebookOperationService(
                notebookRepository,
                notebookRetrieveService,
                notebookEntityConverter,
                notebookMemberOperationService,
                noteOperationService,
                noteTagOperationService,
                passiveService,
                notebookDtoConverter,
                notebookActivityService
        );
    }

    @Test
    void should_save_converted_notebook_initialize_its_activity_and_return_its_id() {
        NotebookInitializeVo notebookInitializeVo = new NotebookInitializeVo();
        notebookInitializeVo.setOwnerId(ACCOUNT_ID);
        notebookInitializeVo.setOwnerSessionId(SESSION_ID);
        Notebook notebook = new Notebook();
        Notebook saved = buildNotebook(NotebookVisibilityType.SHARED);
        NotebookDto savedNotebookDto = new NotebookDto();
        when(notebookEntityConverter.convert(notebookInitializeVo)).thenReturn(notebook);
        when(notebookRepository.save(notebook)).thenReturn(saved);
        when(notebookDtoConverter.convert(saved)).thenReturn(savedNotebookDto);

        String notebookId = notebookOperationService.initialize(notebookInitializeVo);

        assertThat(notebookId).isEqualTo(NOTEBOOK_ID);
        verify(notebookActivityService).initializeNotebookInitializedActivity(ACCOUNT_ID, SESSION_ID, savedNotebookDto);
    }

    @Test
    void should_update_title_description_and_visibility_and_initialize_activities_with_notebook_before_and_after_update() {
        NotebookUpdateVo notebookUpdateVo = buildUpdateVo(NotebookVisibilityType.PRIVATE);
        Notebook notebook = buildNotebook(NotebookVisibilityType.SHARED);
        NotebookDto notebookDtoBeforeUpdate = new NotebookDto();
        NotebookDto notebookDtoAfterUpdate = new NotebookDto();
        when(notebookRetrieveService.retrieveEntity(NOTEBOOK_ID)).thenReturn(notebook);
        when(notebookDtoConverter.convert(notebook)).thenReturn(notebookDtoBeforeUpdate, notebookDtoAfterUpdate);

        notebookOperationService.update(notebookUpdateVo);

        assertThat(notebook.getTitle()).isEqualTo("New title");
        assertThat(notebook.getDescription()).isEqualTo("New description");
        assertThat(notebook.getVisibility()).isEqualTo(NotebookVisibilityType.PRIVATE);
        verify(notebookRepository).save(notebook);
        verify(notebookActivityService).initializeNotebookTitleDescriptionAndVisibilityChangedActivities(ACCOUNT_ID, SESSION_ID, notebookDtoBeforeUpdate, notebookDtoAfterUpdate);
    }

    @Test
    void should_keep_visibility_when_new_visibility_is_not_given() {
        NotebookUpdateVo notebookUpdateVo = buildUpdateVo(null);
        Notebook notebook = buildNotebook(NotebookVisibilityType.SHARED);
        when(notebookRetrieveService.retrieveEntity(NOTEBOOK_ID)).thenReturn(notebook);

        notebookOperationService.update(notebookUpdateVo);

        assertThat(notebook.getTitle()).isEqualTo("New title");
        assertThat(notebook.getVisibility()).isEqualTo(NotebookVisibilityType.SHARED);
        verify(notebookRepository).save(notebook);
    }

    @Test
    void should_throw_exception_when_updated_notebook_does_not_exist() {
        NotebookUpdateVo notebookUpdateVo = buildUpdateVo(null);
        when(notebookRetrieveService.retrieveEntity(NOTEBOOK_ID)).thenThrow(new NotFoundException());

        assertThatThrownBy(() -> notebookOperationService.update(notebookUpdateVo))
                .isInstanceOf(NotFoundException.class);

        verify(notebookRepository, never()).save(any(Notebook.class));
        verifyNoInteractions(notebookActivityService);
    }

    @Test
    void should_passivize_members_notes_tags_and_the_notebook_with_one_passive() {
        Notebook notebook = buildNotebook(NotebookVisibilityType.SHARED);
        NotebookDto notebookDtoBeforeDelete = new NotebookDto();
        when(passiveService.createUserActionPassive()).thenReturn(PASSIVE_ID);
        when(notebookRetrieveService.retrieveEntity(NOTEBOOK_ID)).thenReturn(notebook);
        when(notebookDtoConverter.convert(notebook)).thenReturn(notebookDtoBeforeDelete);

        String passiveId = notebookOperationService.delete(NOTEBOOK_ID, ACCOUNT_ID, SESSION_ID);

        assertThat(passiveId).isEqualTo(PASSIVE_ID);
        assertThat(notebook.getPassiveId()).isEqualTo(PASSIVE_ID);
        InOrder inOrder = Mockito.inOrder(passiveService, notebookMemberOperationService, noteOperationService, noteTagOperationService, notebookRetrieveService, notebookRepository);
        inOrder.verify(passiveService).createUserActionPassive();
        inOrder.verify(notebookMemberOperationService).removeAllMembers(NOTEBOOK_ID, PASSIVE_ID);
        inOrder.verify(noteOperationService).deleteAllByNotebook(NOTEBOOK_ID, PASSIVE_ID);
        inOrder.verify(noteTagOperationService).deleteAllByNotebook(NOTEBOOK_ID, PASSIVE_ID);
        inOrder.verify(notebookRetrieveService).retrieveEntity(NOTEBOOK_ID);
        inOrder.verify(notebookRepository).save(notebook);
        inOrder.verifyNoMoreInteractions();
        verify(notebookActivityService).initializeNotebookDeletedActivity(ACCOUNT_ID, SESSION_ID, notebookDtoBeforeDelete);
    }

    private NotebookUpdateVo buildUpdateVo(NotebookVisibilityType visibility) {
        NotebookUpdateVo notebookUpdateVo = new NotebookUpdateVo();
        notebookUpdateVo.setNotebookId(NOTEBOOK_ID);
        notebookUpdateVo.setTitle("New title");
        notebookUpdateVo.setDescription("New description");
        notebookUpdateVo.setVisibility(visibility);
        notebookUpdateVo.setPerformedBy(ACCOUNT_ID);
        notebookUpdateVo.setPerformedBySessionId(SESSION_ID);
        return notebookUpdateVo;
    }

    private Notebook buildNotebook(NotebookVisibilityType visibility) {
        Notebook notebook = new Notebook();
        notebook.setNotebookId(NOTEBOOK_ID);
        notebook.setTitle("Old title");
        notebook.setDescription("Old description");
        notebook.setVisibility(visibility);
        return notebook;
    }
}

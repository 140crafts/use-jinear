package co.jinear.core.manager.note;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.note.NoteFilterRequestToVoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.note.NoteDto;
import co.jinear.core.model.dto.note.NotePathDto;
import co.jinear.core.model.dto.notebook.NotebookDto;
import co.jinear.core.model.request.note.NoteFilterRequest;
import co.jinear.core.model.response.note.NotePaginatedResponse;
import co.jinear.core.model.vo.note.NoteFilterVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.note.NoteFilterService;
import co.jinear.core.service.note.NoteRetrieveService;
import co.jinear.core.service.note.notebook.NotebookRetrieveService;
import co.jinear.core.validator.note.NoteAccessValidator;
import co.jinear.core.validator.notebook.NotebookAccessValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class NoteFilterManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String NOTEBOOK_ID = "notebook-1";
    private static final String FIRST_NOTE_ID = "note-1";
    private static final String SECOND_NOTE_ID = "note-2";

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private NotebookRetrieveService notebookRetrieveService;
    @Mock
    private NotebookAccessValidator notebookAccessValidator;
    @Mock
    private NoteAccessValidator noteAccessValidator;
    @Mock
    private NoteFilterRequestToVoConverter noteFilterRequestToVoConverter;
    @Mock
    private NoteFilterService noteFilterService;
    @Mock
    private NoteRetrieveService noteRetrieveService;

    private NoteFilterManager noteFilterManager;

    @BeforeEach
    void setUp() {
        noteFilterManager = new NoteFilterManager(
                sessionInfoService,
                workspaceValidator,
                notebookRetrieveService,
                notebookAccessValidator,
                noteAccessValidator,
                noteFilterRequestToVoConverter,
                noteFilterService,
                noteRetrieveService
        );
    }

    @Test
    void should_filter_notebook_notes_after_workspace_and_notebook_access_are_validated() {
        NoteFilterRequest request = buildRequest(NOTEBOOK_ID, Boolean.FALSE);
        NotebookDto notebookDto = new NotebookDto();
        NoteFilterVo noteFilterVo = new NoteFilterVo();
        NoteDto noteDto = buildNote(FIRST_NOTE_ID);
        Page<NoteDto> noteDtoPage = new PageImpl<>(List.of(noteDto));
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(notebookRetrieveService.retrieve(NOTEBOOK_ID)).thenReturn(notebookDto);
        when(noteFilterRequestToVoConverter.map(request, ACCOUNT_ID)).thenReturn(noteFilterVo);
        when(noteFilterService.filter(noteFilterVo)).thenReturn(noteDtoPage);

        NotePaginatedResponse response = noteFilterManager.filter(request);

        assertThat(response.getNoteDtoPageDto().getContent()).containsExactly(noteDto);
        assertThat(noteDto.getPath()).isNull();
        InOrder inOrder = Mockito.inOrder(sessionInfoService, workspaceValidator, notebookRetrieveService, notebookAccessValidator, noteFilterRequestToVoConverter, noteFilterService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(notebookRetrieveService).retrieve(NOTEBOOK_ID);
        inOrder.verify(notebookAccessValidator).validateHasAccess(ACCOUNT_ID, notebookDto);
        inOrder.verify(noteFilterRequestToVoConverter).map(request, ACCOUNT_ID);
        inOrder.verify(noteFilterService).filter(noteFilterVo);
        inOrder.verifyNoMoreInteractions();
        verifyNoInteractions(noteRetrieveService);
    }

    @Test
    void should_filter_without_notebook_access_check_when_notebook_is_not_given() {
        NoteFilterRequest request = buildRequest(null, null);
        NoteFilterVo noteFilterVo = new NoteFilterVo();
        Page<NoteDto> noteDtoPage = new PageImpl<>(List.of());
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(noteFilterRequestToVoConverter.map(request, ACCOUNT_ID)).thenReturn(noteFilterVo);
        when(noteFilterService.filter(noteFilterVo)).thenReturn(noteDtoPage);

        NotePaginatedResponse response = noteFilterManager.filter(request);

        assertThat(response.getNoteDtoPageDto().getContent()).isEmpty();
        verifyNoInteractions(notebookRetrieveService, notebookAccessValidator, noteRetrieveService);
    }

    @Test
    void should_set_path_of_every_note_when_path_is_requested() {
        NoteFilterRequest request = buildRequest(NOTEBOOK_ID, Boolean.TRUE);
        NotebookDto notebookDto = new NotebookDto();
        NoteFilterVo noteFilterVo = new NoteFilterVo();
        NoteDto firstNoteDto = buildNote(FIRST_NOTE_ID);
        NoteDto secondNoteDto = buildNote(SECOND_NOTE_ID);
        Page<NoteDto> noteDtoPage = new PageImpl<>(List.of(firstNoteDto, secondNoteDto));
        NotePathDto firstNotePathDto = NotePathDto.builder().noteId(FIRST_NOTE_ID).fullPath("Roadmap").build();
        NotePathDto secondNotePathDto = NotePathDto.builder().noteId(SECOND_NOTE_ID).fullPath("Roadmap / Q1").build();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(notebookRetrieveService.retrieve(NOTEBOOK_ID)).thenReturn(notebookDto);
        when(noteFilterRequestToVoConverter.map(request, ACCOUNT_ID)).thenReturn(noteFilterVo);
        when(noteFilterService.filter(noteFilterVo)).thenReturn(noteDtoPage);
        when(noteRetrieveService.retrieveNotePath(FIRST_NOTE_ID)).thenReturn(firstNotePathDto);
        when(noteRetrieveService.retrieveNotePath(SECOND_NOTE_ID)).thenReturn(secondNotePathDto);

        NotePaginatedResponse response = noteFilterManager.filter(request);

        assertThat(response.getNoteDtoPageDto().getContent()).containsExactly(firstNoteDto, secondNoteDto);
        assertThat(firstNoteDto.getPath()).isSameAs(firstNotePathDto);
        assertThat(secondNoteDto.getPath()).isSameAs(secondNotePathDto);
    }

    @Test
    void should_throw_exception_when_account_has_no_workspace_access() {
        NoteFilterRequest request = buildRequest(NOTEBOOK_ID, Boolean.FALSE);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new BusinessException()).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> noteFilterManager.filter(request))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(notebookRetrieveService, noteFilterRequestToVoConverter, noteFilterService);
    }

    @Test
    void should_throw_exception_when_account_has_no_notebook_access() {
        NoteFilterRequest request = buildRequest(NOTEBOOK_ID, Boolean.FALSE);
        NotebookDto notebookDto = new NotebookDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(notebookRetrieveService.retrieve(NOTEBOOK_ID)).thenReturn(notebookDto);
        doThrow(new NoAccessException()).when(notebookAccessValidator).validateHasAccess(ACCOUNT_ID, notebookDto);

        assertThatThrownBy(() -> noteFilterManager.filter(request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(noteFilterRequestToVoConverter, noteFilterService);
    }

    @Test
    void should_validate_read_access_of_the_requested_note_before_filtering() {
        NoteFilterRequest request = buildRequest(null, Boolean.FALSE);
        request.setNoteId(FIRST_NOTE_ID);
        NoteDto requestedNoteDto = buildNote(FIRST_NOTE_ID);
        Optional<NoteDto> requestedNote = Optional.of(requestedNoteDto);
        NoteFilterVo noteFilterVo = new NoteFilterVo();
        Page<NoteDto> noteDtoPage = new PageImpl<>(List.of(requestedNoteDto));
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(noteRetrieveService.retrieveOptional(FIRST_NOTE_ID)).thenReturn(requestedNote);
        when(noteFilterRequestToVoConverter.map(request, ACCOUNT_ID)).thenReturn(noteFilterVo);
        when(noteFilterService.filter(noteFilterVo)).thenReturn(noteDtoPage);

        NotePaginatedResponse response = noteFilterManager.filter(request);

        assertThat(response.getNoteDtoPageDto().getContent()).containsExactly(requestedNoteDto);
        InOrder inOrder = Mockito.inOrder(noteAccessValidator, noteFilterService);
        inOrder.verify(noteAccessValidator).validateCanRead(ACCOUNT_ID, WORKSPACE_ID, requestedNoteDto);
        inOrder.verify(noteFilterService).filter(noteFilterVo);
    }

    @Test
    void should_not_filter_when_account_cannot_read_the_requested_note() {
        NoteFilterRequest request = buildRequest(null, Boolean.FALSE);
        request.setNoteId(FIRST_NOTE_ID);
        NoteDto requestedNoteDto = buildNote(FIRST_NOTE_ID);
        Optional<NoteDto> requestedNote = Optional.of(requestedNoteDto);
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(noteRetrieveService.retrieveOptional(FIRST_NOTE_ID)).thenReturn(requestedNote);
        doThrow(new NoAccessException()).when(noteAccessValidator).validateCanRead(ACCOUNT_ID, WORKSPACE_ID, requestedNoteDto);

        assertThatThrownBy(() -> noteFilterManager.filter(request))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(noteFilterRequestToVoConverter, noteFilterService);
    }

    @Test
    void should_filter_without_note_access_check_when_requested_note_does_not_exist() {
        NoteFilterRequest request = buildRequest(null, Boolean.FALSE);
        request.setNoteId(FIRST_NOTE_ID);
        NoteFilterVo noteFilterVo = new NoteFilterVo();
        Page<NoteDto> noteDtoPage = new PageImpl<>(List.of());
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(noteRetrieveService.retrieveOptional(FIRST_NOTE_ID)).thenReturn(Optional.empty());
        when(noteFilterRequestToVoConverter.map(request, ACCOUNT_ID)).thenReturn(noteFilterVo);
        when(noteFilterService.filter(noteFilterVo)).thenReturn(noteDtoPage);

        NotePaginatedResponse response = noteFilterManager.filter(request);

        assertThat(response.getNoteDtoPageDto().getContent()).isEmpty();
        verifyNoInteractions(noteAccessValidator);
        verify(noteFilterService).filter(noteFilterVo);
    }

    private NoteFilterRequest buildRequest(String notebookId, Boolean includePath) {
        NoteFilterRequest request = new NoteFilterRequest();
        request.setWorkspaceId(WORKSPACE_ID);
        request.setNotebookId(notebookId);
        request.setIncludePath(includePath);
        return request;
    }

    private NoteDto buildNote(String noteId) {
        NoteDto noteDto = new NoteDto();
        noteDto.setNoteId(noteId);
        return noteDto;
    }
}

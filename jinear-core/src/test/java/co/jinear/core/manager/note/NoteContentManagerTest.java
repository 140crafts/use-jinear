package co.jinear.core.manager.note;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.note.NoteCreateVoConverter;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.note.NoteContentDto;
import co.jinear.core.model.dto.note.NoteDto;
import co.jinear.core.model.dto.note.NoteEditResultDto;
import co.jinear.core.model.vo.note.NoteCreateVo;
import co.jinear.core.model.vo.note.NoteEditVo;
import co.jinear.core.model.vo.note.NoteInitializeVo;
import co.jinear.core.model.vo.note.change.NoteBodyChange;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.note.NoteOperationService;
import co.jinear.core.service.note.NoteRetrieveService;
import co.jinear.core.service.note.content.NoteContentEditService;
import co.jinear.core.service.note.content.NoteContentRetrieveService;
import co.jinear.core.validator.note.NoteAccessValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class NoteContentManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String SESSION_ID = "session-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String NOTEBOOK_ID = "notebook-1";
    private static final String NOTE_ID = "note-1";
    private static final String EMPTY_DOC_STATE = "AAA=";

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private NoteRetrieveService noteRetrieveService;
    @Mock
    private NoteOperationService noteOperationService;
    @Mock
    private NoteContentRetrieveService noteContentRetrieveService;
    @Mock
    private NoteContentEditService noteContentEditService;
    @Mock
    private NoteAccessValidator noteAccessValidator;
    @Mock
    private NoteCreateVoConverter noteCreateVoConverter;

    private NoteContentManager noteContentManager;

    @BeforeEach
    void setUp() {
        noteContentManager = new NoteContentManager(
                sessionInfoService,
                noteRetrieveService,
                noteOperationService,
                noteContentRetrieveService,
                noteContentEditService,
                noteAccessValidator,
                noteCreateVoConverter
        );
    }

    @Test
    void should_retrieve_note_content() {
        NoteDto noteDto = buildNote();
        NoteContentDto noteContentDto = new NoteContentDto();
        when(noteContentRetrieveService.retrieve(noteDto)).thenReturn(noteContentDto);

        NoteContentDto result = noteContentManager.retrieve(noteDto);

        assertThat(result).isSameAs(noteContentDto);
    }

    @Test
    void should_create_empty_note_then_write_title_and_whole_body() {
        NoteCreateVo noteCreateVo = buildCreateVo("<p>Body</p>");
        NoteInitializeVo noteInitializeVo = new NoteInitializeVo();
        NoteDto noteDto = buildNote();
        NoteEditResultDto noteEditResultDto = new NoteEditResultDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(noteCreateVoConverter.convert(noteCreateVo, ACCOUNT_ID, SESSION_ID, EMPTY_DOC_STATE)).thenReturn(noteInitializeVo);
        when(noteOperationService.initialize(noteInitializeVo)).thenReturn(noteDto);
        when(noteContentEditService.edit(eq(ACCOUNT_ID), eq(SESSION_ID), eq(noteDto), any(NoteEditVo.class))).thenReturn(noteEditResultDto);

        NoteEditResultDto result = noteContentManager.create(noteCreateVo);

        assertThat(result).isSameAs(noteEditResultDto);
        ArgumentCaptor<NoteEditVo> noteEditVoCaptor = ArgumentCaptor.forClass(NoteEditVo.class);
        InOrder inOrder = Mockito.inOrder(sessionInfoService, noteAccessValidator, noteCreateVoConverter, noteOperationService, noteContentEditService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(sessionInfoService).currentAccountSessionId();
        inOrder.verify(noteAccessValidator).validateCanCreate(ACCOUNT_ID, WORKSPACE_ID, NOTEBOOK_ID);
        inOrder.verify(noteCreateVoConverter).convert(noteCreateVo, ACCOUNT_ID, SESSION_ID, EMPTY_DOC_STATE);
        inOrder.verify(noteOperationService).initialize(noteInitializeVo);
        inOrder.verify(noteContentEditService).edit(eq(ACCOUNT_ID), eq(SESSION_ID), eq(noteDto), noteEditVoCaptor.capture());
        inOrder.verifyNoMoreInteractions();
        NoteEditVo noteEditVo = noteEditVoCaptor.getValue();
        assertThat(noteEditVo.getWorkspaceId()).isEqualTo(WORKSPACE_ID);
        assertThat(noteEditVo.getNoteId()).isEqualTo(NOTE_ID);
        assertThat(noteEditVo.getTitle()).isEqualTo("Roadmap");
        NoteBodyChange bodyChange = noteEditVo.getBodyChange();
        assertThat(bodyChange.apply("<p>Old</p>")).isEqualTo("<p>Body</p>");
    }

    @Test
    void should_create_note_without_body_change_when_body_is_not_given() {
        NoteCreateVo noteCreateVo = buildCreateVo(null);
        NoteInitializeVo noteInitializeVo = new NoteInitializeVo();
        NoteDto noteDto = buildNote();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(noteCreateVoConverter.convert(noteCreateVo, ACCOUNT_ID, SESSION_ID, EMPTY_DOC_STATE)).thenReturn(noteInitializeVo);
        when(noteOperationService.initialize(noteInitializeVo)).thenReturn(noteDto);

        noteContentManager.create(noteCreateVo);

        ArgumentCaptor<NoteEditVo> noteEditVoCaptor = ArgumentCaptor.forClass(NoteEditVo.class);
        verify(noteContentEditService).edit(eq(ACCOUNT_ID), eq(SESSION_ID), eq(noteDto), noteEditVoCaptor.capture());
        NoteEditVo noteEditVo = noteEditVoCaptor.getValue();
        assertThat(noteEditVo.getTitle()).isEqualTo("Roadmap");
        assertThat(noteEditVo.getBodyChange()).isNull();
    }

    @Test
    void should_throw_exception_when_account_can_not_create_note() {
        NoteCreateVo noteCreateVo = buildCreateVo("<p>Body</p>");
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        doThrow(new NoAccessException()).when(noteAccessValidator).validateCanCreate(ACCOUNT_ID, WORKSPACE_ID, NOTEBOOK_ID);

        assertThatThrownBy(() -> noteContentManager.create(noteCreateVo))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(noteCreateVoConverter, noteOperationService, noteContentEditService);
    }

    @Test
    void should_edit_note_after_edit_access_is_validated() {
        NoteEditVo noteEditVo = new NoteEditVo();
        noteEditVo.setWorkspaceId(WORKSPACE_ID);
        noteEditVo.setNoteId(NOTE_ID);
        NoteDto noteDto = buildNote();
        NoteEditResultDto noteEditResultDto = new NoteEditResultDto();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(noteRetrieveService.retrieve(NOTE_ID)).thenReturn(noteDto);
        when(noteContentEditService.edit(ACCOUNT_ID, SESSION_ID, noteDto, noteEditVo)).thenReturn(noteEditResultDto);

        NoteEditResultDto result = noteContentManager.edit(noteEditVo);

        assertThat(result).isSameAs(noteEditResultDto);
        InOrder inOrder = Mockito.inOrder(sessionInfoService, noteRetrieveService, noteAccessValidator, noteContentEditService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(sessionInfoService).currentAccountSessionId();
        inOrder.verify(noteRetrieveService).retrieve(NOTE_ID);
        inOrder.verify(noteAccessValidator).validateCanEdit(ACCOUNT_ID, WORKSPACE_ID, noteDto);
        inOrder.verify(noteContentEditService).edit(ACCOUNT_ID, SESSION_ID, noteDto, noteEditVo);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_throw_exception_when_account_can_not_edit_note() {
        NoteEditVo noteEditVo = new NoteEditVo();
        noteEditVo.setWorkspaceId(WORKSPACE_ID);
        noteEditVo.setNoteId(NOTE_ID);
        NoteDto noteDto = buildNote();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
        when(noteRetrieveService.retrieve(NOTE_ID)).thenReturn(noteDto);
        doThrow(new NoAccessException()).when(noteAccessValidator).validateCanEdit(ACCOUNT_ID, WORKSPACE_ID, noteDto);

        assertThatThrownBy(() -> noteContentManager.edit(noteEditVo))
                .isInstanceOf(NoAccessException.class);

        verifyNoInteractions(noteContentEditService);
    }

    private NoteCreateVo buildCreateVo(String body) {
        NoteCreateVo noteCreateVo = new NoteCreateVo();
        noteCreateVo.setWorkspaceId(WORKSPACE_ID);
        noteCreateVo.setNotebookId(NOTEBOOK_ID);
        noteCreateVo.setTitle("Roadmap");
        noteCreateVo.setBody(body);
        return noteCreateVo;
    }

    private NoteDto buildNote() {
        NoteDto noteDto = new NoteDto();
        noteDto.setNoteId(NOTE_ID);
        noteDto.setWorkspaceId(WORKSPACE_ID);
        noteDto.setNotebookId(NOTEBOOK_ID);
        return noteDto;
    }
}

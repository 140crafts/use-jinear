package co.jinear.core.manager.note;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.note.NoteListRequestToVoConverter;
import co.jinear.core.converter.note.NoteSearchRequestToVoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.note.NoteDto;
import co.jinear.core.model.request.note.NoteListRequest;
import co.jinear.core.model.request.note.NoteSearchRequest;
import co.jinear.core.model.response.note.NotePaginatedResponse;
import co.jinear.core.model.vo.note.NoteFtsSearchVo;
import co.jinear.core.model.vo.note.NoteListVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.note.NoteSearchService;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class NoteSearchManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final int PAGE = 2;

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private NoteSearchService noteSearchService;
    @Mock
    private NoteSearchRequestToVoConverter noteSearchRequestToVoConverter;
    @Mock
    private NoteListRequestToVoConverter noteListRequestToVoConverter;

    private NoteSearchManager noteSearchManager;

    @BeforeEach
    void setUp() {
        noteSearchManager = new NoteSearchManager(
                sessionInfoService,
                workspaceValidator,
                noteSearchService,
                noteSearchRequestToVoConverter,
                noteListRequestToVoConverter
        );
    }

    @Test
    void should_search_notes_with_the_caller_and_the_workspace_admin_flag() {
        NoteSearchRequest request = new NoteSearchRequest();
        request.setQuery("plan");
        NoteFtsSearchVo noteFtsSearchVo = new NoteFtsSearchVo();
        NoteDto noteDto = new NoteDto();
        Page<NoteDto> noteDtoPage = new PageImpl<>(List.of(noteDto));
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(workspaceValidator.isWorkspaceAdminOrOwner(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(true);
        when(noteSearchRequestToVoConverter.map(request, WORKSPACE_ID, ACCOUNT_ID, true, PAGE)).thenReturn(noteFtsSearchVo);
        when(noteSearchService.search(noteFtsSearchVo)).thenReturn(noteDtoPage);

        NotePaginatedResponse response = noteSearchManager.searchNotes(WORKSPACE_ID, request, PAGE);

        assertThat(response.getNoteDtoPageDto().getContent()).containsExactly(noteDto);
        InOrder inOrder = Mockito.inOrder(sessionInfoService, workspaceValidator, noteSearchRequestToVoConverter, noteSearchService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(workspaceValidator).isWorkspaceAdminOrOwner(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(noteSearchRequestToVoConverter).map(request, WORKSPACE_ID, ACCOUNT_ID, true, PAGE);
        inOrder.verify(noteSearchService).search(noteFtsSearchVo);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_throw_exception_when_account_has_no_workspace_access_on_search() {
        NoteSearchRequest request = new NoteSearchRequest();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new BusinessException()).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> noteSearchManager.searchNotes(WORKSPACE_ID, request, PAGE))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(noteSearchRequestToVoConverter, noteSearchService);
    }

    @Test
    void should_list_accessible_notes_with_the_caller_and_the_workspace_admin_flag() {
        NoteListRequest request = new NoteListRequest();
        NoteListVo noteListVo = new NoteListVo();
        NoteDto noteDto = new NoteDto();
        Page<NoteDto> noteDtoPage = new PageImpl<>(List.of(noteDto));
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(workspaceValidator.isWorkspaceAdminOrOwner(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(false);
        when(noteListRequestToVoConverter.map(request, WORKSPACE_ID, ACCOUNT_ID, false, PAGE)).thenReturn(noteListVo);
        when(noteSearchService.listAccessible(noteListVo)).thenReturn(noteDtoPage);

        NotePaginatedResponse response = noteSearchManager.listNotes(WORKSPACE_ID, request, PAGE);

        assertThat(response.getNoteDtoPageDto().getContent()).containsExactly(noteDto);
        InOrder inOrder = Mockito.inOrder(sessionInfoService, workspaceValidator, noteListRequestToVoConverter, noteSearchService);
        inOrder.verify(sessionInfoService).currentAccountId();
        inOrder.verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(workspaceValidator).isWorkspaceAdminOrOwner(ACCOUNT_ID, WORKSPACE_ID);
        inOrder.verify(noteListRequestToVoConverter).map(request, WORKSPACE_ID, ACCOUNT_ID, false, PAGE);
        inOrder.verify(noteSearchService).listAccessible(noteListVo);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void should_throw_exception_when_account_has_no_workspace_access_on_list() {
        NoteListRequest request = new NoteListRequest();
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        doThrow(new BusinessException()).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> noteSearchManager.listNotes(WORKSPACE_ID, request, PAGE))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(noteListRequestToVoConverter, noteSearchService);
    }
}

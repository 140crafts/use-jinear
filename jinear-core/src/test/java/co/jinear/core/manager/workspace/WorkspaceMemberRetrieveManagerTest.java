package co.jinear.core.manager.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.workspace.WorkspaceDto;
import co.jinear.core.model.dto.workspace.WorkspaceMemberDto;
import co.jinear.core.model.response.workspace.WorkspaceMemberListingBaseResponse;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.workspace.WorkspaceRetrieveService;
import co.jinear.core.service.workspace.member.WorkspaceMemberListingService;
import co.jinear.core.service.workspace.member.WorkspaceMemberService;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class WorkspaceMemberRetrieveManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final int PAGE = 2;
    private static final int PAGE_SIZE = 250;

    @Mock
    private WorkspaceRetrieveService workspaceRetrieveService;
    @Mock
    private WorkspaceMemberService workspaceMemberService;
    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private WorkspaceMemberListingService workspaceMemberListingService;
    @Mock
    private WorkspaceValidator workspaceValidator;

    private WorkspaceMemberRetrieveManager workspaceMemberRetrieveManager;

    @BeforeEach
    void setUp() {
        workspaceMemberRetrieveManager = new WorkspaceMemberRetrieveManager(
                workspaceRetrieveService,
                workspaceMemberService,
                sessionInfoService,
                workspaceMemberListingService,
                workspaceValidator
        );
    }

    @Test
    void should_retrieve_detailed_member_page_when_account_is_workspace_member() {
        WorkspaceDto workspaceDto = buildWorkspaceDto();
        WorkspaceMemberDto workspaceMemberDto = new WorkspaceMemberDto();
        Page<WorkspaceMemberDto> workspaceMemberDtoPage = new PageImpl<>(List.of(workspaceMemberDto));
        PageRequest pageRequest = PageRequest.of(PAGE, PAGE_SIZE);
        when(sessionInfoService.currentAccountIdInclAnonymous()).thenReturn(ACCOUNT_ID);
        when(workspaceRetrieveService.retrieveWorkspaceWithId(WORKSPACE_ID)).thenReturn(workspaceDto);
        when(workspaceMemberService.isAccountWorkspaceMember(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Boolean.TRUE);
        when(workspaceMemberListingService.retrieveWorkspaceMembersDetailed(WORKSPACE_ID, pageRequest)).thenReturn(workspaceMemberDtoPage);

        WorkspaceMemberListingBaseResponse response = workspaceMemberRetrieveManager.retrieveWorkspaceMembers(WORKSPACE_ID, PAGE);

        assertThat(response.getWorkspaceMemberDtoPage().getContent()).containsExactly(workspaceMemberDto);
        verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, workspaceDto);
        verify(workspaceMemberListingService, never()).retrieveWorkspaceMembers(anyString(), any(PageRequest.class));
    }

    @Test
    void should_retrieve_plain_member_page_when_account_is_not_workspace_member() {
        WorkspaceDto workspaceDto = buildWorkspaceDto();
        WorkspaceMemberDto workspaceMemberDto = new WorkspaceMemberDto();
        Page<WorkspaceMemberDto> workspaceMemberDtoPage = new PageImpl<>(List.of(workspaceMemberDto));
        PageRequest pageRequest = PageRequest.of(PAGE, PAGE_SIZE);
        when(sessionInfoService.currentAccountIdInclAnonymous()).thenReturn(ACCOUNT_ID);
        when(workspaceRetrieveService.retrieveWorkspaceWithId(WORKSPACE_ID)).thenReturn(workspaceDto);
        when(workspaceMemberService.isAccountWorkspaceMember(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(Boolean.FALSE);
        when(workspaceMemberListingService.retrieveWorkspaceMembers(WORKSPACE_ID, pageRequest)).thenReturn(workspaceMemberDtoPage);

        WorkspaceMemberListingBaseResponse response = workspaceMemberRetrieveManager.retrieveWorkspaceMembers(WORKSPACE_ID, PAGE);

        assertThat(response.getWorkspaceMemberDtoPage().getContent()).containsExactly(workspaceMemberDto);
        verify(workspaceMemberListingService, never()).retrieveWorkspaceMembersDetailed(anyString(), any(PageRequest.class));
    }

    @Test
    void should_throw_exception_when_account_has_no_workspace_access() {
        WorkspaceDto workspaceDto = buildWorkspaceDto();
        when(sessionInfoService.currentAccountIdInclAnonymous()).thenReturn(ACCOUNT_ID);
        when(workspaceRetrieveService.retrieveWorkspaceWithId(WORKSPACE_ID)).thenReturn(workspaceDto);
        doThrow(new BusinessException("workspace.not-a-member")).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, workspaceDto);

        assertThatThrownBy(() -> workspaceMemberRetrieveManager.retrieveWorkspaceMembers(WORKSPACE_ID, PAGE))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(workspaceMemberService, workspaceMemberListingService);
    }

    private WorkspaceDto buildWorkspaceDto() {
        WorkspaceDto workspaceDto = new WorkspaceDto();
        workspaceDto.setWorkspaceId(WORKSPACE_ID);
        return workspaceDto;
    }
}

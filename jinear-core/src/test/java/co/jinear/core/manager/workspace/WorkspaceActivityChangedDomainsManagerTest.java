package co.jinear.core.manager.workspace;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.workspace.WorkspaceActivitySearchVoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.dto.workspace.WorkspaceActivityChangedDomainsDto;
import co.jinear.core.model.response.workspace.WorkspaceActivityChangedDomainsResponse;
import co.jinear.core.model.vo.workspace.WorkspaceActivitySearchVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.project.member.ProjectMemberRetrieveService;
import co.jinear.core.service.workspace.activity.WorkspaceActivitySearchService;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class WorkspaceActivityChangedDomainsManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String SESSION_ID = "session-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String CURSOR = "1767261600000";

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private ProjectMemberRetrieveService projectMemberRetrieveService;
    @Mock
    private WorkspaceActivitySearchService workspaceActivitySearchService;
    @Mock
    private WorkspaceActivitySearchVoConverter workspaceActivitySearchVoConverter;

    private WorkspaceActivityChangedDomainsManager workspaceActivityChangedDomainsManager;

    @BeforeEach
    void setUp() {
        workspaceActivityChangedDomainsManager = new WorkspaceActivityChangedDomainsManager(
                sessionInfoService,
                workspaceValidator,
                projectMemberRetrieveService,
                workspaceActivitySearchService,
                workspaceActivitySearchVoConverter
        );
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
        when(sessionInfoService.currentAccountSessionId()).thenReturn(SESSION_ID);
    }

    @Test
    void should_return_changed_domains_of_search_from_the_perspective_of_current_account_without_its_own_session() {
        List<ProjectMemberDto> projectMembershipsOfAccount = List.of(new ProjectMemberDto());
        WorkspaceActivitySearchVo workspaceActivitySearchVo = new WorkspaceActivitySearchVo();
        WorkspaceActivityChangedDomainsDto workspaceActivityChangedDomainsDto = new WorkspaceActivityChangedDomainsDto();
        when(workspaceValidator.isWorkspaceAdminOrOwner(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(true);
        when(projectMemberRetrieveService.retrieveAllProjectMembershipsOfAnAccount(ACCOUNT_ID, WORKSPACE_ID)).thenReturn(projectMembershipsOfAccount);
        when(workspaceActivitySearchVoConverter.convert(WORKSPACE_ID, ACCOUNT_ID, true, projectMembershipsOfAccount, SESSION_ID)).thenReturn(workspaceActivitySearchVo);
        when(workspaceActivitySearchService.retrieveChangedDomainsAfterCursor(workspaceActivitySearchVo, CURSOR)).thenReturn(workspaceActivityChangedDomainsDto);

        WorkspaceActivityChangedDomainsResponse response = workspaceActivityChangedDomainsManager.retrieveChangedDomains(WORKSPACE_ID, CURSOR);

        assertThat(response.getWorkspaceActivityChangedDomainsDto()).isSameAs(workspaceActivityChangedDomainsDto);
        verify(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);
    }

    @Test
    void should_throw_exception_without_search_when_account_is_not_in_workspace() {
        doThrow(new BusinessException("workspace.not-a-member")).when(workspaceValidator).validateHasAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> workspaceActivityChangedDomainsManager.retrieveChangedDomains(WORKSPACE_ID, CURSOR))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(projectMemberRetrieveService, workspaceActivitySearchVoConverter, workspaceActivitySearchService);
    }
}

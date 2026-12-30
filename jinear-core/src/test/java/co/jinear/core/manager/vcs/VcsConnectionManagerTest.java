package co.jinear.core.manager.vcs;

import co.jinear.core.configuration.BaseTest;
import co.jinear.core.converter.vcs.VcsConnectionInitializeVoConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.exception.NoAccessException;
import co.jinear.core.model.dto.vcs.VcsConnectionDto;
import co.jinear.core.model.enumtype.vcs.VcsProvider;
import co.jinear.core.model.enumtype.vcs.VcsTokenWriteAccess;
import co.jinear.core.model.request.vcs.VcsConnectionInitializeRequest;
import co.jinear.core.model.response.vcs.VcsConnectionResponse;
import co.jinear.core.model.vo.vcs.VcsConnectionInitializeVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.vcs.VcsConnectionOperationService;
import co.jinear.core.service.vcs.VcsConnectionRetrieveService;
import co.jinear.core.service.vcs.client.VcsProviderClient;
import co.jinear.core.service.vcs.client.VcsProviderClientFactory;
import co.jinear.core.validator.vcs.VcsAccessTokenValidator;
import co.jinear.core.validator.vcs.VcsBaseUrlValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class VcsConnectionManagerTest extends BaseTest {

    private static final String ACCOUNT_ID = "account-1";
    private static final String WORKSPACE_ID = "workspace-1";
    private static final String HOSTED_GITHUB = "https://github.com";
    private static final String ACCESS_TOKEN = "ghp_token";

    @Mock
    private SessionInfoService sessionInfoService;
    @Mock
    private WorkspaceValidator workspaceValidator;
    @Mock
    private VcsBaseUrlValidator vcsBaseUrlValidator;
    @Mock
    private VcsAccessTokenValidator vcsAccessTokenValidator;
    @Spy
    private VcsConnectionInitializeVoConverter vcsConnectionInitializeVoConverter;
    @Mock
    private VcsProviderClientFactory vcsProviderClientFactory;
    @Mock
    private VcsProviderClient vcsProviderClient;
    @Mock
    private VcsConnectionRetrieveService vcsConnectionRetrieveService;
    @Mock
    private VcsConnectionOperationService vcsConnectionOperationService;
    @InjectMocks
    private VcsConnectionManager vcsConnectionManager;

    @BeforeEach
    void setUp() {
        when(sessionInfoService.currentAccountId()).thenReturn(ACCOUNT_ID);
    }

    @Test
    void should_save_the_connection_with_the_write_access_that_the_provider_told() {
        VcsConnectionDto vcsConnectionDto = new VcsConnectionDto();
        when(vcsProviderClientFactory.getClient(VcsProvider.GITHUB)).thenReturn(vcsProviderClient);
        when(vcsProviderClient.validateTokenAndRetrieveWriteAccess(HOSTED_GITHUB, ACCESS_TOKEN)).thenReturn(VcsTokenWriteAccess.CAN_WRITE);
        when(vcsConnectionOperationService.initialize(argThat(this::isConnectionThatCanWrite))).thenReturn(vcsConnectionDto);

        VcsConnectionResponse response = vcsConnectionManager.validateTokenAndInitializeConnection(WORKSPACE_ID, buildRequest());

        assertThat(response.getVcsConnectionDto()).isSameAs(vcsConnectionDto);
    }

    @Test
    void should_not_save_a_connection_when_the_provider_refuses_the_token() {
        when(vcsProviderClientFactory.getClient(VcsProvider.GITHUB)).thenReturn(vcsProviderClient);
        when(vcsProviderClient.validateTokenAndRetrieveWriteAccess(any(), any())).thenThrow(new BusinessException("vcs.connection.token-refused"));
        VcsConnectionInitializeRequest request = buildRequest();

        assertThatThrownBy(() -> vcsConnectionManager.validateTokenAndInitializeConnection(WORKSPACE_ID, request))
                .isInstanceOf(BusinessException.class);
        verifyNoInteractions(vcsConnectionOperationService);
    }

    @Test
    void should_not_call_the_provider_for_an_account_that_is_not_an_admin() {
        doThrow(new NoAccessException()).when(workspaceValidator).validateHasAdminAccess(ACCOUNT_ID, WORKSPACE_ID);
        VcsConnectionInitializeRequest request = buildRequest();

        assertThatThrownBy(() -> vcsConnectionManager.validateTokenAndInitializeConnection(WORKSPACE_ID, request))
                .isInstanceOf(NoAccessException.class);
        verifyNoInteractions(vcsProviderClientFactory, vcsConnectionOperationService);
    }

    @Test
    void should_not_list_or_remove_for_an_account_that_is_not_an_admin() {
        doThrow(new NoAccessException()).when(workspaceValidator).validateHasAdminAccess(ACCOUNT_ID, WORKSPACE_ID);

        assertThatThrownBy(() -> vcsConnectionManager.retrieveConnectionsOfWorkspace(WORKSPACE_ID))
                .isInstanceOf(NoAccessException.class);
        assertThatThrownBy(() -> vcsConnectionManager.removeConnection(WORKSPACE_ID, "connection-1"))
                .isInstanceOf(NoAccessException.class);
        verifyNoInteractions(vcsConnectionRetrieveService, vcsConnectionOperationService);
    }

    private boolean isConnectionThatCanWrite(VcsConnectionInitializeVo vcsConnectionInitializeVo) {
        return WORKSPACE_ID.equals(vcsConnectionInitializeVo.getWorkspaceId())
                && HOSTED_GITHUB.equals(vcsConnectionInitializeVo.getBaseUrl())
                && ACCESS_TOKEN.equals(vcsConnectionInitializeVo.getAccessToken())
                && VcsTokenWriteAccess.CAN_WRITE.equals(vcsConnectionInitializeVo.getTokenWriteAccess());
    }

    private VcsConnectionInitializeRequest buildRequest() {
        VcsConnectionInitializeRequest request = new VcsConnectionInitializeRequest();
        request.setProvider(VcsProvider.GITHUB);
        request.setAccessToken(ACCESS_TOKEN);
        return request;
    }
}

package co.jinear.core.manager.vcs;

import co.jinear.core.converter.vcs.VcsConnectionInitializeVoConverter;
import co.jinear.core.model.dto.vcs.VcsConnectionDto;
import co.jinear.core.model.enumtype.vcs.VcsTokenWriteAccess;
import co.jinear.core.model.request.vcs.VcsConnectionInitializeRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.vcs.VcsConnectionListingResponse;
import co.jinear.core.model.response.vcs.VcsConnectionResponse;
import co.jinear.core.model.vo.vcs.VcsConnectionInitializeVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.vcs.VcsConnectionOperationService;
import co.jinear.core.service.vcs.VcsConnectionRetrieveService;
import co.jinear.core.service.vcs.client.VcsProviderClientFactory;
import co.jinear.core.validator.vcs.VcsAccessTokenValidator;
import co.jinear.core.validator.vcs.VcsBaseUrlValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class VcsConnectionManager {

    private final SessionInfoService sessionInfoService;
    private final WorkspaceValidator workspaceValidator;
    private final VcsBaseUrlValidator vcsBaseUrlValidator;
    private final VcsAccessTokenValidator vcsAccessTokenValidator;
    private final VcsConnectionInitializeVoConverter vcsConnectionInitializeVoConverter;
    private final VcsProviderClientFactory vcsProviderClientFactory;
    private final VcsConnectionRetrieveService vcsConnectionRetrieveService;
    private final VcsConnectionOperationService vcsConnectionOperationService;

    public VcsConnectionListingResponse retrieveConnectionsOfWorkspace(String workspaceId) {
        String currentAccountId = sessionInfoService.currentAccountId();
        workspaceValidator.validateHasAdminAccess(currentAccountId, workspaceId);
        log.info("Retrieve vcs connections of workspace has started. currentAccountId: {}, workspaceId: {}", currentAccountId, workspaceId);
        List<VcsConnectionDto> vcsConnectionDtos = vcsConnectionRetrieveService.retrieveConnectionsOfWorkspace(workspaceId);
        return mapResponse(vcsConnectionDtos);
    }

    public VcsConnectionResponse validateTokenAndInitializeConnection(String workspaceId, VcsConnectionInitializeRequest vcsConnectionInitializeRequest) {
        String currentAccountId = sessionInfoService.currentAccountId();
        workspaceValidator.validateHasAdminAccess(currentAccountId, workspaceId);
        log.info("Initialize vcs connection has started. currentAccountId: {}, workspaceId: {}, request: {}", currentAccountId, workspaceId, vcsConnectionInitializeRequest);
        VcsConnectionInitializeVo vcsConnectionInitializeVo = vcsConnectionInitializeVoConverter.convert(workspaceId, vcsConnectionInitializeRequest);
        String baseUrl = vcsConnectionInitializeVo.getBaseUrl();
        String accessToken = vcsConnectionInitializeVo.getAccessToken();
        vcsBaseUrlValidator.validateBaseUrl(baseUrl);
        vcsAccessTokenValidator.validateFormat(accessToken);
        VcsTokenWriteAccess tokenWriteAccess = vcsProviderClientFactory.getClient(vcsConnectionInitializeVo.getProvider())
                .validateTokenAndRetrieveWriteAccess(baseUrl, accessToken);
        vcsConnectionInitializeVo.setTokenWriteAccess(tokenWriteAccess);
        VcsConnectionDto vcsConnectionDto = vcsConnectionOperationService.initialize(vcsConnectionInitializeVo);
        return mapResponse(vcsConnectionDto);
    }

    public BaseResponse removeConnection(String workspaceId, String vcsConnectionId) {
        String currentAccountId = sessionInfoService.currentAccountId();
        workspaceValidator.validateHasAdminAccess(currentAccountId, workspaceId);
        log.info("Remove vcs connection has started. currentAccountId: {}, workspaceId: {}, vcsConnectionId: {}", currentAccountId, workspaceId, vcsConnectionId);
        vcsConnectionOperationService.removeConnectionAndDeleteAccessToken(workspaceId, vcsConnectionId, currentAccountId);
        return new BaseResponse();
    }

    private VcsConnectionListingResponse mapResponse(List<VcsConnectionDto> vcsConnectionDtos) {
        VcsConnectionListingResponse vcsConnectionListingResponse = new VcsConnectionListingResponse();
        vcsConnectionListingResponse.setVcsConnectionDtoList(vcsConnectionDtos);
        return vcsConnectionListingResponse;
    }

    private VcsConnectionResponse mapResponse(VcsConnectionDto vcsConnectionDto) {
        VcsConnectionResponse vcsConnectionResponse = new VcsConnectionResponse();
        vcsConnectionResponse.setVcsConnectionDto(vcsConnectionDto);
        return vcsConnectionResponse;
    }
}

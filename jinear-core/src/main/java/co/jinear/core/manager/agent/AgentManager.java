package co.jinear.core.manager.agent;

import co.jinear.core.model.dto.agent.AgentCredentialDto;
import co.jinear.core.model.dto.agent.AgentDto;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.enumtype.media.FileType;
import co.jinear.core.model.enumtype.media.MediaOwnerType;
import co.jinear.core.model.enumtype.media.MediaVisibilityType;
import co.jinear.core.model.request.agent.AgentInitializeRequest;
import co.jinear.core.model.response.BaseResponse;
import co.jinear.core.model.response.agent.AgentCredentialResponse;
import co.jinear.core.model.response.agent.AgentListingResponse;
import co.jinear.core.model.vo.agent.AgentInitializeVo;
import co.jinear.core.model.vo.media.InitializeMediaVo;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.agent.AgentInitializeService;
import co.jinear.core.service.agent.AgentRetrieveService;
import co.jinear.core.service.agent.AgentRevokeService;
import co.jinear.core.service.agent.AgentTokenService;
import co.jinear.core.service.media.MediaOperationService;
import co.jinear.core.service.media.MediaValidator;
import co.jinear.core.validator.agent.AgentScopeValidator;
import co.jinear.core.validator.oauth.OauthEnabledValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Slf4j
@Service
@RequiredArgsConstructor
public class AgentManager {

    private final SessionInfoService sessionInfoService;
    private final WorkspaceValidator workspaceValidator;
    private final OauthEnabledValidator oauthEnabledValidator;
    private final AgentScopeValidator agentScopeValidator;
    private final AgentInitializeService agentInitializeService;
    private final AgentRetrieveService agentRetrieveService;
    private final AgentTokenService agentTokenService;
    private final AgentRevokeService agentRevokeService;
    private final MediaValidator mediaValidator;
    private final MediaOperationService mediaOperationService;

    public AgentCredentialResponse initializeAgent(String workspaceId, AgentInitializeRequest agentInitializeRequest) {
        String currentAccountId = sessionInfoService.currentAccountId();
        workspaceValidator.validateHasAdminAccess(currentAccountId, workspaceId);
        oauthEnabledValidator.validateOauthIsEnabled();
        agentScopeValidator.validateScopesCanBeGrantedToAgent(agentInitializeRequest.getScopes());
        AgentInitializeVo agentInitializeVo = new AgentInitializeVo();
        agentInitializeVo.setWorkspaceId(workspaceId);
        agentInitializeVo.setOwnerAccountId(currentAccountId);
        agentInitializeVo.setName(agentInitializeRequest.getName().trim());
        agentInitializeVo.setScopes(agentInitializeRequest.getScopes());
        LocaleType locale = sessionInfoService.currentAccountLocale().orElse(LocaleType.EN);
        AgentCredentialDto agentCredentialDto = agentInitializeService.initializeAgentWithToken(agentInitializeVo, locale);
        return credentialResponseOf(agentCredentialDto);
    }

    public AgentListingResponse retrieveAgentsInWorkspace(String workspaceId) {
        String currentAccountId = sessionInfoService.currentAccountId();
        workspaceValidator.validateHasAdminAccess(currentAccountId, workspaceId);
        AgentListingResponse agentListingResponse = new AgentListingResponse();
        agentListingResponse.setAgentDtoList(agentRetrieveService.retrieveAllInWorkspace(workspaceId));
        return agentListingResponse;
    }

    public AgentCredentialResponse regenerateToken(String agentId) {
        AgentDto agentDto = retrieveAgentAndValidateAdminAccess(agentId);
        oauthEnabledValidator.validateOauthIsEnabled();
        return credentialResponseOf(agentTokenService.regenerateTokenWithSetupCode(agentDto.getAgentId()));
    }

    public BaseResponse revokeAgent(String agentId) {
        AgentDto agentDto = retrieveAgentAndValidateAdminAccess(agentId);
        agentRevokeService.revoke(agentDto.getAgentId(), sessionInfoService.currentAccountId());
        return new BaseResponse();
    }

    public BaseResponse changeAgentProfilePicture(String agentId, MultipartFile file) {
        AgentDto agentDto = retrieveAgentAndValidateAdminAccess(agentId);
        mediaValidator.validateImageTypeAndSize(file);
        mediaValidator.validateForSafeImage(file);
        InitializeMediaVo initializeMediaVo = new InitializeMediaVo();
        initializeMediaVo.setOwnerId(agentDto.getAccountId());
        initializeMediaVo.setRelatedObjectId(agentDto.getAccountId());
        initializeMediaVo.setFile(file);
        initializeMediaVo.setFileType(FileType.PROFILE_PIC);
        initializeMediaVo.setMediaOwnerType(MediaOwnerType.USER);
        initializeMediaVo.setVisibility(MediaVisibilityType.PUBLIC);
        mediaOperationService.initializeMediaAndDeletePreviousOfSameFileType(initializeMediaVo);
        return new BaseResponse();
    }

    private AgentDto retrieveAgentAndValidateAdminAccess(String agentId) {
        String currentAccountId = sessionInfoService.currentAccountId();
        AgentDto agentDto = agentRetrieveService.retrieve(agentId);
        workspaceValidator.validateHasAdminAccess(currentAccountId, agentDto.getWorkspaceId());
        return agentDto;
    }

    private AgentCredentialResponse credentialResponseOf(AgentCredentialDto agentCredentialDto) {
        AgentCredentialResponse agentCredentialResponse = new AgentCredentialResponse();
        agentCredentialResponse.setAgentCredentialDto(agentCredentialDto);
        return agentCredentialResponse;
    }
}

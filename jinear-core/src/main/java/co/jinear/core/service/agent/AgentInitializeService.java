package co.jinear.core.service.agent;

import co.jinear.core.model.dto.account.AccountDto;
import co.jinear.core.model.dto.agent.AgentCredentialDto;
import co.jinear.core.model.dto.oauth.OauthConnectionDto;
import co.jinear.core.model.entity.agent.Agent;
import co.jinear.core.model.enumtype.localestring.LocaleType;
import co.jinear.core.model.enumtype.workspace.WorkspaceAccountRoleType;
import co.jinear.core.model.vo.agent.AgentInitializeVo;
import co.jinear.core.model.vo.workspace.InitializeWorkspaceMemberVo;
import co.jinear.core.repository.agent.AgentRepository;
import co.jinear.core.service.account.AccountInitializeService;
import co.jinear.core.service.oauth.provider.OauthConnectionService;
import co.jinear.core.service.workspace.member.WorkspaceMemberService;
import co.jinear.core.system.agent.AgentTokenHelper;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class AgentInitializeService {

    public static final String AGENT_OAUTH_CLIENT_ID = "jinear-agent";

    private final AgentRepository agentRepository;
    private final AccountInitializeService accountInitializeService;
    private final WorkspaceMemberService workspaceMemberService;
    private final OauthConnectionService oauthConnectionService;
    private final AgentTokenHelper agentTokenHelper;
    private final AgentTokenService agentTokenService;

    @Transactional
    public AgentCredentialDto initializeAgentWithToken(AgentInitializeVo agentInitializeVo, LocaleType locale) {
        log.info("Agent initialize has started. agentInitializeVo: {}", agentInitializeVo);
        AccountDto agentAccount = accountInitializeService.initializeAgentAccount(agentInitializeVo.getName(), locale);
        addAgentToWorkspace(agentAccount.getAccountId(), agentInitializeVo.getWorkspaceId());
        OauthConnectionDto connection = oauthConnectionService.grant(agentAccount.getAccountId(), AGENT_OAUTH_CLIENT_ID,
                AGENT_OAUTH_CLIENT_ID, agentInitializeVo.getScopes());
        String token = agentTokenHelper.generateToken();
        Agent agent = new Agent();
        agent.setAccountId(agentAccount.getAccountId());
        agent.setWorkspaceId(agentInitializeVo.getWorkspaceId());
        agent.setOwnerAccountId(agentInitializeVo.getOwnerAccountId());
        agent.setName(agentInitializeVo.getName());
        agent.setOauthConnectionId(connection.getOauthConnectionId());
        agent.setHashedToken(agentTokenHelper.hash(token));
        Agent saved = agentRepository.save(agent);
        log.info("Agent initialize has ended. agentId: {}, accountId: {}", saved.getAgentId(), saved.getAccountId());
        return agentTokenService.buildCredentialWithSetupCode(saved.getAgentId(), saved.getAccountId(), token);
    }

    private void addAgentToWorkspace(String agentAccountId, String workspaceId) {
        InitializeWorkspaceMemberVo initializeWorkspaceMemberVo = new InitializeWorkspaceMemberVo();
        initializeWorkspaceMemberVo.setAccountId(agentAccountId);
        initializeWorkspaceMemberVo.setWorkspaceId(workspaceId);
        initializeWorkspaceMemberVo.setRole(WorkspaceAccountRoleType.MEMBER);
        workspaceMemberService.initializeWorkspaceMember(initializeWorkspaceMemberVo);
    }
}

package co.jinear.core.validator.agent;

import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.enumtype.oauth.OauthScope;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.Set;

@Component
public class AgentScopeValidator {

    public void validateScopesCanBeGrantedToAgent(Set<String> scopes) {
        boolean everyScopeCanBeGranted = scopes.stream().allMatch(this::canBeGrantedToAgent);
        if (!everyScopeCanBeGranted) {
            throw new BusinessException("agent.scope-not-allowed");
        }
    }

    private boolean canBeGrantedToAgent(String scope) {
        Optional<OauthScope> oauthScope = OauthScope.ofValue(scope);
        return oauthScope.isPresent() && !OauthScope.OFFLINE_ACCESS.equals(oauthScope.get());
    }
}

package co.jinear.core.validator.agent;

import co.jinear.core.exception.BusinessException;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AgentScopeValidatorTest {

    private final AgentScopeValidator agentScopeValidator = new AgentScopeValidator();

    @Test
    void should_accept_known_scopes() {
        assertThatCode(() -> agentScopeValidator.validateScopesCanBeGrantedToAgent(Set.of("workspace:read", "tasks:write", "files:write")))
                .doesNotThrowAnyException();
    }

    @Test
    void should_refuse_offline_access() {
        assertThatThrownBy(() -> agentScopeValidator.validateScopesCanBeGrantedToAgent(Set.of("tasks:read", "offline_access")))
                .isInstanceOf(BusinessException.class)
                .hasMessage("agent.scope-not-allowed");
    }

    @Test
    void should_refuse_an_unknown_scope() {
        assertThatThrownBy(() -> agentScopeValidator.validateScopesCanBeGrantedToAgent(Set.of("tasks:read", "admin")))
                .isInstanceOf(BusinessException.class)
                .hasMessage("agent.scope-not-allowed");
    }
}

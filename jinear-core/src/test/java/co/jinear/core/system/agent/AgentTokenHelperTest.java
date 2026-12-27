package co.jinear.core.system.agent;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AgentTokenHelperTest {

    private final AgentTokenHelper agentTokenHelper = new AgentTokenHelper();

    @Test
    void should_generate_a_prefixed_token_that_differs_each_time() {
        String firstToken = agentTokenHelper.generateToken();
        String secondToken = agentTokenHelper.generateToken();

        assertThat(firstToken).startsWith("jna_").hasSize(47);
        assertThat(firstToken.substring(4)).matches("[A-Za-z0-9_-]+");
        assertThat(firstToken).isNotEqualTo(secondToken);
    }

    @Test
    void should_hash_a_token_with_sha_256_in_hex() {
        assertThat(agentTokenHelper.hash("jna_abc"))
                .isEqualTo("faabae139de442a06c98fa469f987179bdb1f44352903c4ea782d27879b59468");
        assertThat(agentTokenHelper.hash("jna_abc")).isNotEqualTo(agentTokenHelper.hash("jna_abd"));
    }

    @Test
    void should_recognize_only_tokens_with_the_agent_prefix() {
        assertThat(agentTokenHelper.isAgentToken("jna_abc")).isTrue();
        assertThat(agentTokenHelper.isAgentToken("eyJhbGciOiJIUzUxMiJ9.x.y")).isFalse();
        assertThat(agentTokenHelper.isAgentToken(null)).isFalse();
    }
}

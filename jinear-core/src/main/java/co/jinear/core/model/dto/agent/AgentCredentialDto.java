package co.jinear.core.model.dto.agent;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString(onlyExplicitlyIncluded = true)
public class AgentCredentialDto {
    @ToString.Include
    private String agentId;
    @ToString.Include
    private String accountId;
    private String token;
    private String setupCode;
}

package co.jinear.core.model.dto.agent;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
public class AgentLoginDto {
    private String agentId;
    private String accountId;
    private String workspaceId;
    private String name;
    @ToString.Exclude
    private String token;
}

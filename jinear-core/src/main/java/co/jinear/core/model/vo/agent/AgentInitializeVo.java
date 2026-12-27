package co.jinear.core.model.vo.agent;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Set;

@Getter
@Setter
@ToString
public class AgentInitializeVo {
    private String workspaceId;
    private String ownerAccountId;
    private String name;
    private Set<String> scopes;
}

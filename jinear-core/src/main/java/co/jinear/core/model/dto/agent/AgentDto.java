package co.jinear.core.model.dto.agent;

import co.jinear.core.model.dto.BaseDto;
import co.jinear.core.model.dto.account.PlainAccountProfileDto;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;
import java.util.List;

@Getter
@Setter
@ToString
public class AgentDto extends BaseDto {
    private String agentId;
    private String accountId;
    private String workspaceId;
    private String ownerAccountId;
    private String name;
    private String oauthConnectionId;
    private PlainAccountProfileDto account;
    private List<String> grantedScopes;
    private Date lastUsedAt;
}

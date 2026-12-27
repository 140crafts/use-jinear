package co.jinear.core.model.entity.agent;

import co.jinear.core.model.entity.BaseEntity;
import co.jinear.core.model.entity.account.Account;
import co.jinear.core.model.entity.oauth.OauthConnection;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.GenericGenerator;

@Getter
@Setter
@Entity
@Table(name = "agent")
public class Agent extends BaseEntity {

    @Id
    @GeneratedValue(generator = "ULID")
    @GenericGenerator(
            name = "ULID",
            strategy = "co.jinear.core.config.idgenerator.ULIDIdGenerator")
    @Column(name = "agent_id")
    private String agentId;

    @Column(name = "account_id")
    private String accountId;

    @Column(name = "workspace_id")
    private String workspaceId;

    @Column(name = "owner_account_id")
    private String ownerAccountId;

    @Column(name = "name")
    private String name;

    @Column(name = "hashed_token")
    private String hashedToken;

    @Column(name = "oauth_connection_id")
    private String oauthConnectionId;

    @ManyToOne
    @JoinColumn(name = "account_id", insertable = false, updatable = false)
    private Account account;

    @ManyToOne
    @JoinColumn(name = "oauth_connection_id", insertable = false, updatable = false)
    private OauthConnection oauthConnection;
}

package co.jinear.core.model.entity;

import co.jinear.core.converter.auth.SessionEndReasonConverter;
import co.jinear.core.model.enumtype.auth.ProviderType;
import co.jinear.core.model.enumtype.auth.SessionEndReason;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.GenericGenerator;

import java.util.Date;

@Getter
@Setter
@Entity
@Table(name = "session_info")
public class SessionInfo extends BaseEntity {

    @Id
    @GeneratedValue(generator = "ULID")
    @GenericGenerator(
            name = "ULID",
            strategy = "co.jinear.core.config.idgenerator.ULIDIdGenerator")
    @Column(name = "session_info_id")
    private String sessionInfoId;

    @Column(name = "account_id")
    private String accountId;

    @Enumerated(EnumType.STRING)
    @Column(name = "provider")
    private ProviderType provider;

    @Column(name = "remote_addr")
    private String remoteAddr;

    @Column(name = "user_agent", length = 512)
    private String userAgent;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "last_active_at")
    private Date lastActiveAt;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "expires_at")
    private Date expiresAt;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "ended_at")
    private Date endedAt;

    @Convert(converter = SessionEndReasonConverter.class)
    @Column(name = "end_reason")
    private SessionEndReason endReason;

    @Column(name = "oauth_connection_id")
    private String oauthConnectionId;

    @Column(name = "client_name")
    private String clientName;
}

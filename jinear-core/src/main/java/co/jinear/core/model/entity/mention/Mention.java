package co.jinear.core.model.entity.mention;

import co.jinear.core.converter.mention.MentionNotificationStateConverter;
import co.jinear.core.converter.mention.MentionSourceTypeConverter;
import co.jinear.core.model.entity.BaseEntity;
import co.jinear.core.model.enumtype.mention.MentionNotificationState;
import co.jinear.core.model.enumtype.mention.MentionSourceType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.GenericGenerator;

@Getter
@Setter
@Entity
@Table(name = "mention")
public class Mention extends BaseEntity {

    @Id
    @GeneratedValue(generator = "ULID")
    @GenericGenerator(name = "ULID", strategy = "co.jinear.core.config.idgenerator.ULIDIdGenerator")
    @Column(name = "mention_id")
    private String mentionId;

    @Column(name = "workspace_id")
    private String workspaceId;

    @Convert(converter = MentionSourceTypeConverter.class)
    @Column(name = "source_type")
    private MentionSourceType sourceType;

    @Column(name = "source_id")
    private String sourceId;

    @Column(name = "mentioned_account_id")
    private String mentionedAccountId;

    @Column(name = "mentioned_by_account_id")
    private String mentionedByAccountId;

    @Column(name = "mentioned_by_session_id")
    private String mentionedBySessionId;

    @Convert(converter = MentionNotificationStateConverter.class)
    @Column(name = "notification_state")
    private MentionNotificationState notificationState;

    @Column(name = "mention_count_before_change")
    private Long mentionCountBeforeChange;
}

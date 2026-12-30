package co.jinear.core.model.entity.task;

import co.jinear.core.converter.workspace.WorkspaceActivityTypeConverter;
import co.jinear.core.model.entity.BaseEntity;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.GenericGenerator;

@Getter
@Setter
@Entity
@Table(name = "pending_task_notification")
public class PendingTaskNotification extends BaseEntity {

    @Id
    @GeneratedValue(generator = "ULID")
    @GenericGenerator(name = "ULID", strategy = "co.jinear.core.config.idgenerator.ULIDIdGenerator")
    @Column(name = "pending_task_notification_id")
    private String pendingTaskNotificationId;

    @Column(name = "task_id")
    private String taskId;

    @Column(name = "account_id")
    private String accountId;

    @Convert(converter = WorkspaceActivityTypeConverter.class)
    @Column(name = "workspace_activity_type")
    private WorkspaceActivityType workspaceActivityType;

    @Column(name = "custom_field_name")
    private String customFieldName;

    @Column(name = "performing_account_session_id")
    private String performingAccountSessionId;
}

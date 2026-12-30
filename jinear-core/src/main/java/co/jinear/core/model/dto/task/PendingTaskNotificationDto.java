package co.jinear.core.model.dto.task;

import co.jinear.core.model.dto.BaseDto;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.checkerframework.checker.nullness.qual.Nullable;

@Getter
@Setter
@ToString
public class PendingTaskNotificationDto extends BaseDto {

    private String pendingTaskNotificationId;
    private String taskId;
    private String accountId;
    private WorkspaceActivityType workspaceActivityType;
    @Nullable
    private String customFieldName;
    @Nullable
    private String performingAccountSessionId;
}

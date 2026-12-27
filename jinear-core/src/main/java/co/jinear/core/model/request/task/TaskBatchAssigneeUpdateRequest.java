package co.jinear.core.model.request.task;

import co.jinear.core.model.request.BaseRequest;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.util.List;

@Getter
@Setter
@ToString(callSuper = true)
public class TaskBatchAssigneeUpdateRequest extends BaseRequest {

    @NotBlank
    private String workspaceId;

    @NotEmpty
    @Size(max = 100)
    private List<@NotBlank String> taskIds;

    @Nullable
    private String assigneeId;
}

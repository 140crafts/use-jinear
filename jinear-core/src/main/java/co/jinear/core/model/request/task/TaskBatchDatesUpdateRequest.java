package co.jinear.core.model.request.task;

import co.jinear.core.model.request.BaseRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

@Getter
@Setter
@ToString(callSuper = true)
public class TaskBatchDatesUpdateRequest extends BaseRequest {

    @NotBlank
    private String workspaceId;

    @NotEmpty
    @Size(max = 250)
    private List<@Valid @NotNull TaskIdWithDatesUpdateRequest> datesOfTasks;
}

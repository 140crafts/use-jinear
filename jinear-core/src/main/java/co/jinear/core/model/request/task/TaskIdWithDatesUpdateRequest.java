package co.jinear.core.model.request.task;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString(callSuper = true)
public class TaskIdWithDatesUpdateRequest extends TaskDateUpdateRequest {

    @NotBlank
    private String taskId;
}

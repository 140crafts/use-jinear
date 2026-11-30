package co.jinear.core.model.request.task.customfield;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString(callSuper = true)
public class TaskInitializeCustomFieldValueRequest extends TaskCustomFieldValueRequest {

    @NotBlank
    private String taskCustomFieldId;
}

package co.jinear.core.model.request.task.customfield;

import co.jinear.core.model.request.BaseRequest;
import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

@Getter
@Setter
@ToString
public class TaskCustomFieldOptionReorderRequest extends BaseRequest {

    @NotEmpty
    private List<String> orderedTaskCustomFieldOptionIds;
}

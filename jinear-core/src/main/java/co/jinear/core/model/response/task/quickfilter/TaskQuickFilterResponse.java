package co.jinear.core.model.response.task.quickfilter;

import co.jinear.core.model.dto.task.quickfilter.TaskQuickFilterDto;
import co.jinear.core.model.response.BaseResponse;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TaskQuickFilterResponse extends BaseResponse {

    @JsonProperty("data")
    private TaskQuickFilterDto taskQuickFilterDto;
}

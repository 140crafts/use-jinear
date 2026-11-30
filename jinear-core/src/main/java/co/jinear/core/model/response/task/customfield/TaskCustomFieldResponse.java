package co.jinear.core.model.response.task.customfield;

import co.jinear.core.model.dto.task.customfield.TaskCustomFieldDto;
import co.jinear.core.model.response.BaseResponse;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TaskCustomFieldResponse extends BaseResponse {

    @JsonProperty("data")
    private TaskCustomFieldDto taskCustomFieldDto;
}

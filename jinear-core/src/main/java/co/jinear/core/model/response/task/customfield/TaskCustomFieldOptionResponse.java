package co.jinear.core.model.response.task.customfield;

import co.jinear.core.model.dto.task.customfield.TaskCustomFieldOptionDto;
import co.jinear.core.model.response.BaseResponse;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TaskCustomFieldOptionResponse extends BaseResponse {

    @JsonProperty("data")
    private TaskCustomFieldOptionDto taskCustomFieldOptionDto;
}

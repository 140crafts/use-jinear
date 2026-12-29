package co.jinear.core.model.response.task.quickfilter;

import co.jinear.core.model.dto.task.quickfilter.TaskQuickFilterDto;
import co.jinear.core.model.response.BaseResponse;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class TaskQuickFilterListingResponse extends BaseResponse {

    @JsonProperty("data")
    private List<TaskQuickFilterDto> taskQuickFilterDtoList;
}

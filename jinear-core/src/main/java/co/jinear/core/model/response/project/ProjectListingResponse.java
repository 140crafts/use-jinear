package co.jinear.core.model.response.project;

import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.response.BaseResponse;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class ProjectListingResponse extends BaseResponse {

    @JsonProperty("data")
    private List<ProjectDto> projectDtoList;
}

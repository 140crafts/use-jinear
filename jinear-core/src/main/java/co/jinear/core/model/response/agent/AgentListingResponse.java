package co.jinear.core.model.response.agent;

import co.jinear.core.model.dto.agent.AgentDto;
import co.jinear.core.model.response.BaseResponse;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class AgentListingResponse extends BaseResponse {

    @JsonProperty("data")
    private List<AgentDto> agentDtoList;
}

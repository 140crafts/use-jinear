package co.jinear.core.model.response.agent;

import co.jinear.core.model.dto.agent.AgentCredentialDto;
import co.jinear.core.model.response.BaseResponse;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AgentCredentialResponse extends BaseResponse {

    @JsonProperty("data")
    private AgentCredentialDto agentCredentialDto;
}

package co.jinear.core.model.vo.agent;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class AgentSetupCodePayloadVo {

    @JsonProperty("v")
    private final Integer version;

    @JsonProperty("url")
    private final String url;

    @JsonProperty("token")
    private final String token;
}

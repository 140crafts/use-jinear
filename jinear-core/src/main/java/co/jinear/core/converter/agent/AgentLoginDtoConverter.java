package co.jinear.core.converter.agent;

import co.jinear.core.model.dto.agent.AgentLoginDto;
import co.jinear.core.model.entity.agent.Agent;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface AgentLoginDtoConverter {

    AgentLoginDto map(Agent agent, String token);
}

package co.jinear.core.converter.agent;

import co.jinear.core.converter.account.PlainAccountProfileDtoConverter;
import co.jinear.core.model.dto.agent.AgentDto;
import co.jinear.core.model.entity.agent.Agent;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

@Mapper(componentModel = "spring", uses = PlainAccountProfileDtoConverter.class)
public interface AgentDtoConverter {

    @Mapping(source = "oauthConnection.grantedScopes", target = "grantedScopes", qualifiedByName = "splitScopes")
    @Mapping(source = "oauthConnection.lastUsedAt", target = "lastUsedAt")
    AgentDto map(Agent agent);

    @Named("splitScopes")
    default List<String> splitScopes(String grantedScopes) {
        if (Objects.isNull(grantedScopes) || grantedScopes.isBlank()) {
            return List.of();
        }
        return Arrays.stream(grantedScopes.trim().split("\\s+")).toList();
    }
}

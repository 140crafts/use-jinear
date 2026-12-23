package co.jinear.core.converter.auth;

import co.jinear.core.model.dto.session.AccountSessionDto;
import co.jinear.core.model.entity.SessionInfo;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface AccountSessionDtoConverter {

    @Mapping(target = "currentSession", expression = "java(sessionInfo.getSessionInfoId().equals(currentSessionInfoId))")
    AccountSessionDto convert(SessionInfo sessionInfo, String currentSessionInfoId);
}

package co.jinear.core.converter.agent;

import co.jinear.core.model.request.agent.AgentInitializeRequest;
import co.jinear.core.model.vo.agent.AgentInitializeVo;
import co.jinear.core.model.vo.media.InitializeMediaVo;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.springframework.web.multipart.MultipartFile;

@Mapper(componentModel = "spring")
public interface AgentVoConverter {

    @Mapping(source = "agentInitializeRequest.name", target = "name", qualifiedByName = "trimName")
    AgentInitializeVo map(AgentInitializeRequest agentInitializeRequest, String workspaceId, String ownerAccountId);

    @Mapping(source = "agentAccountId", target = "ownerId")
    @Mapping(source = "agentAccountId", target = "relatedObjectId")
    @Mapping(source = "file", target = "file")
    @Mapping(target = "fileType", constant = "PROFILE_PIC")
    @Mapping(target = "mediaOwnerType", constant = "USER")
    @Mapping(target = "visibility", constant = "PUBLIC")
    @Mapping(target = "ownershipStatus", ignore = true)
    InitializeMediaVo mapToProfilePicture(String agentAccountId, MultipartFile file);

    @Named("trimName")
    default String trimName(String name) {
        return name.trim();
    }
}

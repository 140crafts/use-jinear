package co.jinear.core.converter.vcs;

import co.jinear.core.model.dto.vcs.VcsConnectionDto;
import co.jinear.core.model.entity.vcs.VcsConnection;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface VcsConnectionDtoConverter {

    VcsConnectionDto convert(VcsConnection vcsConnection);
}

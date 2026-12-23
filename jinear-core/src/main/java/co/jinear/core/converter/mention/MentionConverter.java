package co.jinear.core.converter.mention;

import co.jinear.core.model.dto.mention.MentionDto;
import co.jinear.core.model.entity.mention.Mention;
import co.jinear.core.model.vo.mention.InitializeMentionVo;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface MentionConverter {

    Mention map(InitializeMentionVo initializeMentionVo);

    MentionDto map(Mention mention);
}

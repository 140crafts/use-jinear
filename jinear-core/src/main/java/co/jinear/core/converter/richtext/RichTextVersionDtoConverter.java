package co.jinear.core.converter.richtext;

import co.jinear.core.converter.account.PlainAccountProfileDtoConverter;
import co.jinear.core.model.dto.richtext.RichTextVersionDetailDto;
import co.jinear.core.model.dto.richtext.RichTextVersionDto;
import co.jinear.core.model.entity.richtext.RichTextVersion;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring", uses = {PlainAccountProfileDtoConverter.class})
public interface RichTextVersionDtoConverter {

    @Mapping(source = "sessionInfo.clientName", target = "viaClientName")
    RichTextVersionDto convert(RichTextVersion richTextVersion);

    @Mapping(source = "sessionInfo.clientName", target = "viaClientName")
    RichTextVersionDetailDto convertDetail(RichTextVersion richTextVersion);
}

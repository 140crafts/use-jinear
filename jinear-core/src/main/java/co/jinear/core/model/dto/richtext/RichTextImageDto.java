package co.jinear.core.model.dto.richtext;

import co.jinear.core.model.dto.media.AccessibleMediaDto;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.checkerframework.checker.nullness.qual.Nullable;

@Getter
@Setter
@ToString
public class RichTextImageDto {
    private AccessibleMediaDto media;
    private String uploadedByAccountId;
    @Nullable
    private String ownerRichTextId;
}

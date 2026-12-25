package co.jinear.core.model.request.task.customfield;

import co.jinear.core.model.enumtype.icon.AppIconEnumType;
import co.jinear.core.model.request.BaseRequest;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.checkerframework.checker.nullness.qual.Nullable;

@Getter
@Setter
@ToString
public class TaskCustomFieldUpdateRequest extends BaseRequest {

    @NotBlank
    @Size(max = 255)
    private String name;

    @Nullable
    @Size(max = 1024)
    private String description;

    @Nullable
    private Boolean membersCanAddOptions;

    @Nullable
    @Min(0)
    @Max(6)
    private Integer maxDecimalPlaces;

    @Nullable
    private Boolean required;

    @Nullable
    private Boolean showOnCard;

    @Nullable
    private AppIconEnumType icon;

    @Nullable
    @Size(max = 6)
    private String iconColor;
}

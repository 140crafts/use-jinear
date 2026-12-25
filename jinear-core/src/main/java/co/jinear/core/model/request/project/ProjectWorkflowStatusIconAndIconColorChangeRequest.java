package co.jinear.core.model.request.project;

import co.jinear.core.model.enumtype.icon.AppIconEnumType;
import co.jinear.core.model.request.BaseRequest;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.checkerframework.checker.nullness.qual.Nullable;

@Getter
@Setter
public class ProjectWorkflowStatusIconAndIconColorChangeRequest extends BaseRequest {
    @Nullable
    private AppIconEnumType icon;
    @Nullable
    @Size(max = 6)
    private String iconColor;
}

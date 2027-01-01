package co.jinear.core.model.dto.task.quickfilter;

import co.jinear.core.model.dto.BaseDto;
import co.jinear.core.model.enumtype.task.TaskQuickFilterType;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.checkerframework.checker.nullness.qual.Nullable;

@Getter
@Setter
@ToString(callSuper = true)
public class TaskQuickFilterDto extends BaseDto {

    private String taskQuickFilterId;
    private String workspaceId;
    private String projectId;
    @Nullable
    private String name;
    private TaskQuickFilterType quickFilterType;
    private Integer order;
    private Boolean isHidden;
    private TaskQuickFilterCriteriaDto criteria;
}

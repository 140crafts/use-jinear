package co.jinear.core.model.request.task.quickfilter;

import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
import co.jinear.core.model.enumtype.task.TaskQuickFilterRelativeTimespan;
import co.jinear.core.model.request.BaseRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.time.ZonedDateTime;
import java.util.List;

@Getter
@Setter
@ToString
public class TaskQuickFilterCriteriaRequest extends BaseRequest {

    @Nullable
    @Size(max = 250)
    private List<@NotBlank String> topicIds;

    @Nullable
    @Size(max = 250)
    private List<@NotBlank String> ownerIds;

    @Nullable
    private Boolean ownersIncludeCurrentAccount;

    @Nullable
    @Size(max = 250)
    private List<@NotBlank String> assigneeIds;

    @Nullable
    private Boolean assigneesIncludeCurrentAccount;

    @Nullable
    @Size(max = 250)
    private List<@NotBlank String> collaboratorIds;

    @Nullable
    private Boolean collaboratorsIncludeCurrentAccount;

    @Nullable
    @Size(max = 250)
    private List<@NotBlank String> workflowStatusIds;

    @Nullable
    @Size(max = 5)
    private List<@NotNull ProjectWorkflowStateGroup> workflowStateGroups;

    @Nullable
    private TaskQuickFilterRelativeTimespan relativeTimespan;

    @Nullable
    private ZonedDateTime timespanStart;

    @Nullable
    private ZonedDateTime timespanEnd;

    @Nullable
    @Size(max = 50)
    private List<@NotNull @Valid TaskQuickFilterCustomFieldFilterRequest> customFieldFilters;
}

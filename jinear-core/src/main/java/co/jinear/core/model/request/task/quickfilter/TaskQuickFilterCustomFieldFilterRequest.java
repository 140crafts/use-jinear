package co.jinear.core.model.request.task.quickfilter;

import co.jinear.core.model.request.task.customfield.TaskCustomFieldFilterRequest;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.checkerframework.checker.nullness.qual.Nullable;

@Getter
@Setter
@ToString(callSuper = true)
public class TaskQuickFilterCustomFieldFilterRequest extends TaskCustomFieldFilterRequest {

    @Nullable
    private Boolean accountsIncludeCurrentAccount;
}

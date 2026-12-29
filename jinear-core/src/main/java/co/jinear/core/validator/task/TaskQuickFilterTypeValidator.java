package co.jinear.core.validator.task;

import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.enumtype.task.TaskQuickFilterType;
import org.springframework.stereotype.Component;

@Component
public class TaskQuickFilterTypeValidator {

    private static final String DEFAULT_CANNOT_BE_CHANGED_MESSAGE_KEY = "task.quick-filter.default-cannot-be-changed";

    public void validateIsUserDefined(TaskQuickFilterType quickFilterType) {
        if (!TaskQuickFilterType.USER_DEFINED.equals(quickFilterType)) {
            throw new BusinessException(DEFAULT_CANNOT_BE_CHANGED_MESSAGE_KEY);
        }
    }
}

package co.jinear.core.model.vo.task;

import co.jinear.core.model.dto.task.ChangedTaskDto;
import lombok.Getter;
import lombok.Setter;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.util.List;

@Getter
@Setter
public class NotifySubscribersOfChangedTasksVo {

    private List<ChangedTaskDto> changedTasks;
    @Nullable
    private String performingAccountSessionId;
}

package co.jinear.core.model.dto.task;

import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ChangedTaskDto {

    private TaskDto taskDto;
    private List<WorkspaceActivityType> workspaceActivityTypes;
}

package co.jinear.core.model.dto.task;

import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Map;

@Getter
@Setter
@ToString
public class TaskAnalyticNumbersDto {

    private Long missedDeadlineCount;
    private Long deadlineComingUpCount;
    private Long totalOpenTaskCount;
    private Long totalClosedTaskCount;
    private Long totalTaskCount;
    private Map<ProjectWorkflowStateGroup, Long> statusCounts;
}

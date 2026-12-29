package co.jinear.core.model.vo.task.quickfilter;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
public class TaskQuickFilterInitializeVo {

    private String workspaceId;
    private String projectId;
    private String name;
    private TaskQuickFilterCriteriaVo criteria;
}

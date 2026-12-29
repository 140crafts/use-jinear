package co.jinear.core.model.vo.task;


import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.enumtype.FilterSort;
import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldFilterVo;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.Map;

import static co.jinear.core.model.enumtype.FilterSort.IDATE_DESC;

@Getter
@Setter
@ToString
public class TaskSearchFilterVo {

    private int page = 0;
    private int size = 250;
    private String workspaceId;
    private Map<ProjectTaskVisibilityType, List<ProjectMemberDto>> projectMemberMap;
    private List<String> excludingProjectIdList;
    private List<String> topicIds;
    private List<String> ownerIds;
    private List<String> assigneeIds;
    private List<String> collaboratorIds;
    private List<String> workflowStatusIdList;
    private List<ProjectWorkflowStateGroup> workflowStateGroups;
    private ZonedDateTime timespanStart;
    private ZonedDateTime timespanEnd;
    private FilterSort sort = IDATE_DESC;
    private List<String> taskboardIds;
    private List<TaskTagVo> taskTags;
    private List<TaskCustomFieldFilterVo> customFieldFilters;
}

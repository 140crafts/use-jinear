package co.jinear.core.model.vo.task;

import co.jinear.core.model.vo.task.customfield.TaskCustomFieldValueVo;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.time.ZonedDateTime;
import java.util.List;

@Getter
@Setter
@ToString
public class TaskInitializeVo {

    private String topicId;
    private String workspaceId;
    private String projectId;
    private String ownerId;
    private String ownerSessionId;
    private String assignedTo;
    private ZonedDateTime assignedDate;
    private ZonedDateTime dueDate;
    private Boolean hasPreciseAssignedDate;
    private Boolean hasPreciseDueDate;
    private String title;
    private String description;
    private String subTaskOf;
    private String boardId;
    private String feedId;
    private String feedItemId;
    private String duplicatedFromTaskId;
    private List<String> collaboratorIds;
    private List<TaskCustomFieldValueVo> customFieldValues;
    private List<InitializeChecklistOfNewTaskVo> checklists;
}

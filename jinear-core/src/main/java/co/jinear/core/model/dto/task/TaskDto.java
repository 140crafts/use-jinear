package co.jinear.core.model.dto.task;

import co.jinear.core.model.dto.BaseDto;
import co.jinear.core.model.dto.account.PlainAccountProfileDto;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.project.workflow.ProjectWorkflowStatusDto;
import co.jinear.core.model.dto.richtext.RichTextDto;
import co.jinear.core.model.dto.task.customfield.TaskCustomFieldWithValuesDto;
import co.jinear.core.model.dto.topic.TopicDto;
import co.jinear.core.model.dto.workspace.WorkspaceDto;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.Set;

@Getter
@Setter
@ToString(callSuper = true)
public class TaskDto extends BaseDto {

    private String taskId;
    private String topicId;
    private String workspaceId;
    private String projectId;
    private String ownerId;
    private String workflowStatusId;
    private String assignedTo;
    private ZonedDateTime assignedDate;
    private ZonedDateTime dueDate;
    private Boolean hasPreciseAssignedDate;
    private Boolean hasPreciseDueDate;
    private Integer projectTagNo;
    private Integer topicTagNo;
    private String title;
    private String url;
    @Nullable
    private RichTextDto description;
    @Nullable
    private TopicDto topic;
    @Nullable
    private PlainAccountProfileDto owner;
    @Nullable
    private PlainAccountProfileDto assignedToAccount;
    @Nullable
    private WorkspaceDto workspace;
    @Nullable
    private ProjectDto project;
    private ProjectWorkflowStatusDto workflowStatus;
    @Nullable
    private Set<TaskRelationDto> relations;
    @Nullable
    private Set<TaskRelationDto> relatedIn;
    @Nullable
    private RelatedTaskDto duplicatedFromTask;
    @Nullable
    private Set<TaskReminderDto> taskReminders;
    @Nullable
    private Set<ChecklistDto> checklists;
    @Nullable
    private Set<PlainTaskBoardEntryDto> taskBoardEntries;
    @Nullable
    private Set<TaskCollaboratorDto> taskCollaborators;
    @Nullable
    private List<TaskCustomFieldWithValuesDto> customFieldsWithValues;
    @Nullable
    private String viaClientName;
}

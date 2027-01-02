package co.jinear.core.converter.task;

import co.jinear.core.converter.task.customfield.TaskCustomFieldValueVoConverter;
import co.jinear.core.model.dto.richtext.RichTextDto;
import co.jinear.core.model.dto.task.ChecklistDto;
import co.jinear.core.model.dto.task.ChecklistItemDto;
import co.jinear.core.model.dto.task.TaskCollaboratorDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.vo.task.InitializeChecklistOfNewTaskVo;
import co.jinear.core.model.vo.task.TaskDuplicateVo;
import co.jinear.core.model.vo.task.TaskInitializeVo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class TaskDuplicateVoConverter {

    private final TaskCustomFieldValueVoConverter taskCustomFieldValueVoConverter;

    public TaskInitializeVo map(TaskDuplicateVo taskDuplicateVo) {
        TaskDto sourceTask = taskDuplicateVo.getSourceTask();
        Set<String> accountIdsWithProjectAccess = taskDuplicateVo.getAccountIdsWithProjectAccess();
        TaskInitializeVo taskInitializeVo = new TaskInitializeVo();
        taskInitializeVo.setWorkspaceId(sourceTask.getWorkspaceId());
        taskInitializeVo.setProjectId(sourceTask.getProjectId());
        taskInitializeVo.setDuplicatedFromTaskId(sourceTask.getTaskId());
        taskInitializeVo.setTopicId(taskDuplicateVo.getActiveTopicId());
        taskInitializeVo.setSubTaskOf(taskDuplicateVo.getVisibleParentTaskId());
        taskInitializeVo.setOwnerId(taskDuplicateVo.getPerformedBy());
        taskInitializeVo.setOwnerSessionId(taskDuplicateVo.getPerformedBySessionId());
        taskInitializeVo.setTitle(sourceTask.getTitle());
        taskInitializeVo.setDescription(retrieveDescriptionOrNull(sourceTask));
        taskInitializeVo.setAssignedDate(sourceTask.getAssignedDate());
        taskInitializeVo.setDueDate(sourceTask.getDueDate());
        taskInitializeVo.setHasPreciseAssignedDate(sourceTask.getHasPreciseAssignedDate());
        taskInitializeVo.setHasPreciseDueDate(sourceTask.getHasPreciseDueDate());
        taskInitializeVo.setAssignedTo(retrieveAssigneeWithProjectAccessOrNull(sourceTask, accountIdsWithProjectAccess));
        taskInitializeVo.setCollaboratorIds(mapCollaboratorsWithProjectAccess(sourceTask, accountIdsWithProjectAccess));
        taskInitializeVo.setCustomFieldValues(taskCustomFieldValueVoConverter.mapStillValidValues(sourceTask.getCustomFieldsWithValues(), taskDuplicateVo.getActiveCustomFields(), accountIdsWithProjectAccess));
        taskInitializeVo.setChecklists(mapChecklists(sourceTask));
        return taskInitializeVo;
    }

    private String retrieveDescriptionOrNull(TaskDto sourceTask) {
        return Optional.ofNullable(sourceTask.getDescription())
                .map(RichTextDto::getValue)
                .orElse(null);
    }

    private String retrieveAssigneeWithProjectAccessOrNull(TaskDto sourceTask, Set<String> accountIdsWithProjectAccess) {
        return Optional.ofNullable(sourceTask.getAssignedTo())
                .filter(accountIdsWithProjectAccess::contains)
                .orElse(null);
    }

    private List<String> mapCollaboratorsWithProjectAccess(TaskDto sourceTask, Set<String> accountIdsWithProjectAccess) {
        return Optional.ofNullable(sourceTask.getTaskCollaborators())
                .stream()
                .flatMap(Collection::stream)
                .map(TaskCollaboratorDto::getAccountId)
                .filter(accountIdsWithProjectAccess::contains)
                .toList();
    }

    private List<InitializeChecklistOfNewTaskVo> mapChecklists(TaskDto sourceTask) {
        return Optional.ofNullable(sourceTask.getChecklists())
                .stream()
                .flatMap(Collection::stream)
                .map(this::mapChecklist)
                .toList();
    }

    private InitializeChecklistOfNewTaskVo mapChecklist(ChecklistDto checklistDto) {
        List<String> itemLabels = Optional.ofNullable(checklistDto.getChecklistItems())
                .stream()
                .flatMap(Collection::stream)
                .map(ChecklistItemDto::getLabel)
                .toList();
        InitializeChecklistOfNewTaskVo initializeChecklistOfNewTaskVo = new InitializeChecklistOfNewTaskVo();
        initializeChecklistOfNewTaskVo.setTitle(checklistDto.getTitle());
        initializeChecklistOfNewTaskVo.setItemLabels(itemLabels);
        return initializeChecklistOfNewTaskVo;
    }
}

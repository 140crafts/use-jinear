package co.jinear.core.converter.task;

import co.jinear.core.config.properties.FeProperties;
import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.task.RelatedTaskDto;
import co.jinear.core.model.dto.task.TaskDto;
import co.jinear.core.model.dto.workspace.WorkspaceDto;
import lombok.RequiredArgsConstructor;
import org.mapstruct.AfterMapping;
import org.mapstruct.MappingTarget;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
@RequiredArgsConstructor
public class TaskUrlConverter {

    private final FeProperties feProperties;

    @AfterMapping
    public void fillUrl(@MappingTarget TaskDto taskDto) {
        String url = taskUrl(taskDto);
        taskDto.setUrl(url);
    }

    @AfterMapping
    public void fillUrl(@MappingTarget RelatedTaskDto relatedTaskDto) {
        String url = taskUrl(relatedTaskDto.getWorkspace(), relatedTaskDto.getProject(), relatedTaskDto.getProjectTagNo(), relatedTaskDto.getTaskId());
        relatedTaskDto.setUrl(url);
    }

    public String taskUrl(TaskDto task) {
        return taskUrl(task.getWorkspace(), task.getProject(), task.getProjectTagNo(), task.getTaskId());
    }

    private String taskUrl(WorkspaceDto workspace, ProjectDto project, Integer projectTagNo, String taskId) {
        String workspaceUsername = Objects.isNull(workspace) ? null : workspace.getUsername();
        String reference = Objects.isNull(project) || Objects.isNull(projectTagNo)
                ? taskId
                : project.getTag() + "-" + projectTagNo;
        return feProperties.getTaskUrl()
                .replace("{workspaceName}", Objects.isNull(workspaceUsername) ? "" : workspaceUsername)
                .replace("{taskTag}", reference);
    }
}

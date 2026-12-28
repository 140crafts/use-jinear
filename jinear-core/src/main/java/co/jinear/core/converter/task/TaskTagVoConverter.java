package co.jinear.core.converter.task;

import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.vo.task.TaskTagVo;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Collectors;

@Component
public class TaskTagVoConverter {

    private static final String TAG_SEPARATOR = "-";

    public List<TaskTagVo> convert(List<String> taskTags, List<ProjectMemberDto> memberships) {
        return Optional.ofNullable(taskTags)
                .filter(Predicate.not(List::isEmpty))
                .map(tags -> mapTaskTags(tags, memberships))
                .orElse(null);
    }

    private List<TaskTagVo> mapTaskTags(List<String> taskTags, List<ProjectMemberDto> memberships) {
        Map<String, String> projectIdsByTag = mapProjectIdsByTag(memberships);
        return taskTags.stream()
                .map(this::normalize)
                .distinct()
                .map(taskTag -> mapTaskTag(taskTag, projectIdsByTag))
                .flatMap(Optional::stream)
                .toList();
    }

    private Map<String, String> mapProjectIdsByTag(List<ProjectMemberDto> memberships) {
        return memberships.stream()
                .map(ProjectMemberDto::getProject)
                .collect(Collectors.toMap(ProjectDto::getTag, ProjectDto::getProjectId, this::keepFirst));
    }

    private Optional<TaskTagVo> mapTaskTag(String taskTag, Map<String, String> projectIdsByTag) {
        int separatorIndex = taskTag.lastIndexOf(TAG_SEPARATOR);
        String projectTag = taskTag.substring(0, separatorIndex);
        Integer projectTagNo = Integer.valueOf(taskTag.substring(separatorIndex + 1));
        return Optional.ofNullable(projectIdsByTag.get(projectTag))
                .map(projectId -> new TaskTagVo(projectId, projectTagNo));
    }

    private String normalize(String taskTag) {
        return taskTag.toLowerCase(Locale.ROOT);
    }

    private String keepFirst(String first, String second) {
        return first;
    }
}

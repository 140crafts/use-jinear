package co.jinear.core.repository;

import co.jinear.core.model.entity.task.Task;
import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface TaskRepository extends JpaRepository<Task, String> {

    Optional<Task> findByTaskIdAndPassiveIdIsNull(String taskId);

    Optional<Task> findByWorkspaceIdAndProjectIdAndProjectTagNoAndPassiveIdIsNull(String workspaceId, String projectId, Integer projectTagNo);

    List<Task> findAllByWorkspaceIdAndTaskIdIsInAndPassiveIdIsNullOrderByTaskIdAsc(String workspaceId, Set<String> taskIds);

    Page<Task> findAllByWorkspaceIdAndProjectIdAndWorkflowStatus_WorkflowStateGroupIsInAndPassiveIdIsNullOrderByCreatedDateAsc(String workspaceId, String projectId, List<ProjectWorkflowStateGroup> workflowStateGroups, Pageable pageable);

    Long countAllByCreatedDateAfterAndPassiveIdIsNull(Date createdDate);
}
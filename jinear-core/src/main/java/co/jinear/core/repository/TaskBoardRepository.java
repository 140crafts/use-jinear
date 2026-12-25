package co.jinear.core.repository;

import co.jinear.core.model.entity.task.TaskBoard;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TaskBoardRepository extends JpaRepository<TaskBoard, String> {

    Optional<TaskBoard> findByTaskBoardIdAndPassiveIdIsNull(String taskBoardId);

    List<TaskBoard> findAllByTaskBoardIdInAndPassiveIdIsNull(List<String> taskBoardIdList);

    Page<TaskBoard> findAllByWorkspaceIdAndProjectIdAndPassiveIdIsNullOrderByCreatedDateDesc(String workspaceId, String projectId, Pageable pageable);

    Page<TaskBoard> findAllByTaskBoardIdNotInAndWorkspaceIdAndProjectIdAndPassiveIdIsNullOrderByCreatedDateDesc(List<String> excludingBoardIds, String workspaceId, String projectId, Pageable pageable);

    Page<TaskBoard> findAllByWorkspaceIdAndTitleLikeIgnoreCaseAndPassiveIdIsNullOrderByCreatedDateDesc(String workspaceId, String filterRecentsByName, Pageable pageable);

    Page<TaskBoard> findAllByWorkspaceIdAndProjectIdAndTitleLikeIgnoreCaseAndPassiveIdIsNullOrderByCreatedDateDesc(String workspaceId, String projectId, String filterRecentsByName, Pageable pageable);

    Page<TaskBoard> findAllByTaskBoardIdNotInAndWorkspaceIdAndProjectIdAndTitleLikeIgnoreCaseAndPassiveIdIsNullOrderByCreatedDateDesc(List<String> excludingBoardIds, String workspaceId, String projectId, String filterRecentsByName, Pageable pageable);

    long countAllByWorkspaceIdAndProjectIdInAndTaskBoardIdInAndPassiveIdIsNull(String workspaceId, List<String> projectIds, List<String> taskBoardId);
}

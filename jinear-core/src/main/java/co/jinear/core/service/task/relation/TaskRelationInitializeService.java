package co.jinear.core.service.task.relation;

import co.jinear.core.converter.task.TaskRelationConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.task.TaskRelationDto;
import co.jinear.core.model.entity.task.TaskRelation;
import co.jinear.core.model.vo.task.TaskRelationInitializeVo;
import co.jinear.core.model.vo.workspace.WorkspaceActivityCreateVo;
import co.jinear.core.repository.TaskRelationRepository;
import co.jinear.core.service.workspace.activity.WorkspaceActivityService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import static co.jinear.core.model.enumtype.workspace.WorkspaceActivityType.RELATION_INITIALIZED;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskRelationInitializeService {

    private final TaskRelationRepository taskRelationRepository;
    private final TaskRelationRetrieveService taskRelationRetrieveService;
    private final TaskRelationConverter taskRelationConverter;
    private final WorkspaceActivityService workspaceActivityService;

    @Transactional
    public TaskRelationDto initializeTaskRelation(TaskRelationInitializeVo taskRelationInitializeVo) {
        log.info("Initialize task relation has started. taskRelationInitializeVo: {}", taskRelationInitializeVo);
        validateRelationNotExists(taskRelationInitializeVo);
        validateRelationDoesNotCreateCircle(taskRelationInitializeVo);
        TaskRelation relation = taskRelationConverter.map(taskRelationInitializeVo);
        TaskRelation saved = taskRelationRepository.save(relation);
        log.info("New relation initialized. taskRelationId: {}", saved.getTaskRelationId());
        initializeTaskRelationInitializedActivity(relation, taskRelationInitializeVo);
        return taskRelationConverter.map(saved);
    }

    private void initializeTaskRelationInitializedActivity(TaskRelation relation, TaskRelationInitializeVo taskRelationInitializeVo) {
        WorkspaceActivityCreateVo vo = WorkspaceActivityCreateVo
                .builder()
                .workspaceId(taskRelationInitializeVo.getWorkspaceId())
                .projectId(taskRelationInitializeVo.getProjectId())
                .taskId(taskRelationInitializeVo.getTaskId())
                .performedBy(taskRelationInitializeVo.getPerformedBy())
                .performedBySessionId(taskRelationInitializeVo.getPerformedBySessionId())
                .relatedObjectId(relation.getTaskRelationId())
                .type(RELATION_INITIALIZED)
                .build();
        WorkspaceActivityCreateVo vo2 = WorkspaceActivityCreateVo
                .builder()
                .workspaceId(taskRelationInitializeVo.getWorkspaceId())
                .projectId(taskRelationInitializeVo.getProjectId())
                .taskId(taskRelationInitializeVo.getRelatedTaskId())
                .performedBy(taskRelationInitializeVo.getPerformedBy())
                .performedBySessionId(taskRelationInitializeVo.getPerformedBySessionId())
                .relatedObjectId(relation.getTaskRelationId())
                .type(RELATION_INITIALIZED)
                .build();
        workspaceActivityService.createWorkspaceActivity(vo);
        workspaceActivityService.createWorkspaceActivity(vo2);
    }

    private void validateRelationNotExists(TaskRelationInitializeVo taskRelationInitializeVo) {
        if (taskRelationRetrieveService.isRelationExists(taskRelationInitializeVo.getTaskId(), taskRelationInitializeVo.getRelatedTaskId(), taskRelationInitializeVo.getRelation())) {
            throw new BusinessException("task.init-relation.already-exists");
        }
    }

    private void validateRelationDoesNotCreateCircle(TaskRelationInitializeVo taskRelationInitializeVo) {
        if (taskRelationRetrieveService.isTaskAncestorOfDescendantTask(taskRelationInitializeVo.getTaskId(), taskRelationInitializeVo.getRelatedTaskId(), taskRelationInitializeVo.getRelation())) {
            throw new BusinessException("task.init-relation.creates-circle");
        }
    }
}

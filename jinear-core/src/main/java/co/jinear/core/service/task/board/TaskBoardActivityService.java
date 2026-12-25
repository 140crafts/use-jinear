package co.jinear.core.service.task.board;

import co.jinear.core.model.dto.task.TaskBoardDto;
import co.jinear.core.model.enumtype.task.TaskBoardStateType;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import co.jinear.core.model.vo.workspace.WorkspaceActivityCreateVo;
import co.jinear.core.service.workspace.activity.WorkspaceActivityService;
import co.jinear.core.system.util.ZonedDateHelper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Objects;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskBoardActivityService {

    private final WorkspaceActivityService workspaceActivityService;

    public void initializeTaskBoardInitializedActivity(String performedBy, String performedBySessionId, TaskBoardDto taskBoardDto) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, taskBoardDto);
        vo.setType(WorkspaceActivityType.TASK_BOARD_INITIALIZED);
        vo.setNewState(taskBoardDto.getTitle());
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    public void initializeTaskBoardTitleChangedActivity(String performedBy, String performedBySessionId, TaskBoardDto taskBoardDtoBeforeUpdate, TaskBoardDto taskBoardDtoAfterUpdate) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, taskBoardDtoAfterUpdate);
        vo.setType(WorkspaceActivityType.TASK_BOARD_TITLE_CHANGED);
        vo.setOldState(taskBoardDtoBeforeUpdate.getTitle());
        vo.setNewState(taskBoardDtoAfterUpdate.getTitle());
        createWorkspaceActivityIfStateChanged(vo);
    }

    public void initializeTaskBoardDueDateChangedActivity(String performedBy, String performedBySessionId, TaskBoardDto taskBoardDtoBeforeUpdate, TaskBoardDto taskBoardDtoAfterUpdate) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, taskBoardDtoAfterUpdate);
        vo.setType(WorkspaceActivityType.TASK_BOARD_DUE_DATE_CHANGED);
        Optional.of(taskBoardDtoBeforeUpdate).map(TaskBoardDto::getDueDate).map(ZonedDateHelper::formatWithDateTimeFormat5).ifPresent(vo::setOldState);
        Optional.of(taskBoardDtoAfterUpdate).map(TaskBoardDto::getDueDate).map(ZonedDateHelper::formatWithDateTimeFormat5).ifPresent(vo::setNewState);
        createWorkspaceActivityIfStateChanged(vo);
    }

    public void initializeTaskBoardStateChangedActivity(String performedBy, String performedBySessionId, TaskBoardDto taskBoardDtoBeforeUpdate, TaskBoardDto taskBoardDtoAfterUpdate) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, taskBoardDtoAfterUpdate);
        vo.setType(WorkspaceActivityType.TASK_BOARD_STATE_CHANGED);
        Optional.of(taskBoardDtoBeforeUpdate).map(TaskBoardDto::getState).map(TaskBoardStateType::name).ifPresent(vo::setOldState);
        Optional.of(taskBoardDtoAfterUpdate).map(TaskBoardDto::getState).map(TaskBoardStateType::name).ifPresent(vo::setNewState);
        createWorkspaceActivityIfStateChanged(vo);
    }

    public void initializeTaskBoardColorChangedActivity(String performedBy, String performedBySessionId, TaskBoardDto taskBoardDtoBeforeUpdate, TaskBoardDto taskBoardDtoAfterUpdate) {
        WorkspaceActivityCreateVo vo = buildWithCommonValues(performedBy, performedBySessionId, taskBoardDtoAfterUpdate);
        vo.setType(WorkspaceActivityType.TASK_BOARD_COLOR_CHANGED);
        vo.setOldState(taskBoardDtoBeforeUpdate.getColor());
        vo.setNewState(taskBoardDtoAfterUpdate.getColor());
        createWorkspaceActivityIfStateChanged(vo);
    }

    private void createWorkspaceActivityIfStateChanged(WorkspaceActivityCreateVo vo) {
        if (Objects.equals(vo.getOldState(), vo.getNewState())) {
            return;
        }
        workspaceActivityService.createWorkspaceActivity(vo);
    }

    private WorkspaceActivityCreateVo buildWithCommonValues(String performedBy, String performedBySessionId, TaskBoardDto taskBoardDto) {
        return WorkspaceActivityCreateVo
                .builder()
                .workspaceId(taskBoardDto.getWorkspaceId())
                .projectId(taskBoardDto.getProjectId())
                .boardId(taskBoardDto.getTaskBoardId())
                .performedBy(performedBy)
                .performedBySessionId(performedBySessionId)
                .relatedObjectId(taskBoardDto.getTaskBoardId())
                .build();
    }
}

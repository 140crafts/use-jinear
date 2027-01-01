package co.jinear.core.service.task.quickfilter;

import co.jinear.core.model.dto.task.quickfilter.TaskQuickFilterDto;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import co.jinear.core.model.vo.workspace.WorkspaceActivityCreateVo;
import co.jinear.core.service.workspace.activity.WorkspaceActivityService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskQuickFilterActivityService {

    private final WorkspaceActivityService workspaceActivityService;

    public void initializeTaskQuickFilterInitializedActivity(String performedBy, String performedBySessionId, TaskQuickFilterDto taskQuickFilterDto) {
        String name = taskQuickFilterDto.getName();
        createActivity(performedBy, performedBySessionId, taskQuickFilterDto, WorkspaceActivityType.TASK_QUICK_FILTER_INITIALIZED, null, name);
    }

    public void initializeTaskQuickFilterNameChangedActivity(String performedBy, String performedBySessionId, TaskQuickFilterDto taskQuickFilterDtoBeforeUpdate, TaskQuickFilterDto taskQuickFilterDtoAfterUpdate) {
        String nameBeforeUpdate = taskQuickFilterDtoBeforeUpdate.getName();
        String nameAfterUpdate = taskQuickFilterDtoAfterUpdate.getName();
        if (Objects.equals(nameBeforeUpdate, nameAfterUpdate)) {
            return;
        }
        createActivity(performedBy, performedBySessionId, taskQuickFilterDtoAfterUpdate, WorkspaceActivityType.TASK_QUICK_FILTER_NAME_CHANGED, nameBeforeUpdate, nameAfterUpdate);
    }

    public void initializeTaskQuickFilterCriteriaChangedActivity(String performedBy, String performedBySessionId, TaskQuickFilterDto taskQuickFilterDto) {
        createActivity(performedBy, performedBySessionId, taskQuickFilterDto, WorkspaceActivityType.TASK_QUICK_FILTER_CRITERIA_CHANGED, null, null);
    }

    public void initializeTaskQuickFilterIsHiddenChangedActivity(String performedBy, String performedBySessionId, TaskQuickFilterDto taskQuickFilterDtoBeforeUpdate, TaskQuickFilterDto taskQuickFilterDtoAfterUpdate) {
        String isHiddenBeforeUpdate = String.valueOf(taskQuickFilterDtoBeforeUpdate.getIsHidden());
        String isHiddenAfterUpdate = String.valueOf(taskQuickFilterDtoAfterUpdate.getIsHidden());
        if (Objects.equals(isHiddenBeforeUpdate, isHiddenAfterUpdate)) {
            return;
        }
        createActivity(performedBy, performedBySessionId, taskQuickFilterDtoAfterUpdate, WorkspaceActivityType.TASK_QUICK_FILTER_IS_HIDDEN_CHANGED, isHiddenBeforeUpdate, isHiddenAfterUpdate);
    }

    public void initializeTaskQuickFilterOrderChangedActivity(String performedBy, String performedBySessionId, TaskQuickFilterDto taskQuickFilterDtoBeforeUpdate, Integer newOrder) {
        String orderBeforeUpdate = String.valueOf(taskQuickFilterDtoBeforeUpdate.getOrder());
        String orderAfterUpdate = String.valueOf(newOrder);
        createActivity(performedBy, performedBySessionId, taskQuickFilterDtoBeforeUpdate, WorkspaceActivityType.TASK_QUICK_FILTER_ORDER_CHANGED, orderBeforeUpdate, orderAfterUpdate);
    }

    public void initializeTaskQuickFilterRemovedActivity(String performedBy, String performedBySessionId, TaskQuickFilterDto taskQuickFilterDtoBeforeRemove) {
        String name = taskQuickFilterDtoBeforeRemove.getName();
        createActivity(performedBy, performedBySessionId, taskQuickFilterDtoBeforeRemove, WorkspaceActivityType.TASK_QUICK_FILTER_REMOVED, name, null);
    }

    private void createActivity(String performedBy, String performedBySessionId, TaskQuickFilterDto taskQuickFilterDto, WorkspaceActivityType type, String oldState, String newState) {
        WorkspaceActivityCreateVo vo = WorkspaceActivityCreateVo
                .builder()
                .workspaceId(taskQuickFilterDto.getWorkspaceId())
                .projectId(taskQuickFilterDto.getProjectId())
                .performedBy(performedBy)
                .performedBySessionId(performedBySessionId)
                .relatedObjectId(taskQuickFilterDto.getTaskQuickFilterId())
                .type(type)
                .oldState(oldState)
                .newState(newState)
                .build();
        workspaceActivityService.createWorkspaceActivity(vo);
    }
}

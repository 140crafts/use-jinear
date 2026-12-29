package co.jinear.core.service.task.quickfilter;

import co.jinear.core.model.dto.task.quickfilter.TaskQuickFilterDto;
import co.jinear.core.model.vo.task.quickfilter.TaskQuickFilterCriteriaVo;
import co.jinear.core.model.vo.task.quickfilter.TaskQuickFilterInitializeVo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskQuickFilterService {

    private final TaskQuickFilterOperationService taskQuickFilterOperationService;
    private final TaskQuickFilterLockService taskQuickFilterLockService;

    public TaskQuickFilterDto initialize(TaskQuickFilterInitializeVo taskQuickFilterInitializeVo) {
        String projectId = taskQuickFilterInitializeVo.getProjectId();
        taskQuickFilterLockService.lockQuickFiltersOfProject(projectId);
        try {
            return taskQuickFilterOperationService.initialize(taskQuickFilterInitializeVo);
        } finally {
            taskQuickFilterLockService.unlockQuickFiltersOfProject(projectId);
        }
    }

    public TaskQuickFilterDto updateName(String projectId, String taskQuickFilterId, String newName) {
        taskQuickFilterLockService.lockQuickFiltersOfProject(projectId);
        try {
            return taskQuickFilterOperationService.updateName(taskQuickFilterId, newName);
        } finally {
            taskQuickFilterLockService.unlockQuickFiltersOfProject(projectId);
        }
    }

    public TaskQuickFilterDto replaceCriteria(String projectId, String taskQuickFilterId, TaskQuickFilterCriteriaVo criteria, String performingAccountId) {
        taskQuickFilterLockService.lockQuickFiltersOfProject(projectId);
        try {
            return taskQuickFilterOperationService.replaceCriteria(taskQuickFilterId, criteria, performingAccountId);
        } finally {
            taskQuickFilterLockService.unlockQuickFiltersOfProject(projectId);
        }
    }

    public TaskQuickFilterDto updateIsHidden(String projectId, String taskQuickFilterId, boolean isHidden) {
        taskQuickFilterLockService.lockQuickFiltersOfProject(projectId);
        try {
            return taskQuickFilterOperationService.updateIsHidden(taskQuickFilterId, isHidden);
        } finally {
            taskQuickFilterLockService.unlockQuickFiltersOfProject(projectId);
        }
    }

    public void changeOrder(String projectId, String taskQuickFilterId, Integer newOrder) {
        taskQuickFilterLockService.lockQuickFiltersOfProject(projectId);
        try {
            taskQuickFilterOperationService.changeOrder(projectId, taskQuickFilterId, newOrder);
        } finally {
            taskQuickFilterLockService.unlockQuickFiltersOfProject(projectId);
        }
    }

    public void removeAndCloseGapInOrder(String projectId, String taskQuickFilterId, String performingAccountId) {
        taskQuickFilterLockService.lockQuickFiltersOfProject(projectId);
        try {
            taskQuickFilterOperationService.removeAndCloseGapInOrder(projectId, taskQuickFilterId, performingAccountId);
        } finally {
            taskQuickFilterLockService.unlockQuickFiltersOfProject(projectId);
        }
    }
}

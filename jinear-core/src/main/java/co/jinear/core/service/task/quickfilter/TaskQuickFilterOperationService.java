package co.jinear.core.service.task.quickfilter;

import co.jinear.core.converter.task.quickfilter.TaskQuickFilterDtoConverter;
import co.jinear.core.converter.task.quickfilter.TaskQuickFilterEntityConverter;
import co.jinear.core.converter.task.quickfilter.TaskQuickFilterValueConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.task.quickfilter.TaskQuickFilterDto;
import co.jinear.core.model.entity.task.TaskQuickFilter;
import co.jinear.core.model.entity.task.TaskQuickFilterValue;
import co.jinear.core.model.enumtype.task.TaskQuickFilterType;
import co.jinear.core.model.vo.task.quickfilter.TaskQuickFilterCriteriaVo;
import co.jinear.core.model.vo.task.quickfilter.TaskQuickFilterInitializeVo;
import co.jinear.core.repository.task.TaskQuickFilterRepository;
import co.jinear.core.repository.task.TaskQuickFilterValueRepository;
import co.jinear.core.service.passive.PassiveService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.stream.IntStream;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskQuickFilterOperationService {

    public static final int MAX_QUICK_FILTER_COUNT_OF_PROJECT = 30;

    private static final String MAX_COUNT_EXCEEDED_MESSAGE_KEY = "task.quick-filter.max-count-exceeded";
    private static final String NAME_TAKEN_MESSAGE_KEY = "task.quick-filter.name-taken";
    private static final String ORDER_OUT_OF_RANGE_MESSAGE_KEY = "task.quick-filter.order-out-of-range";

    private final TaskQuickFilterRepository taskQuickFilterRepository;
    private final TaskQuickFilterValueRepository taskQuickFilterValueRepository;
    private final TaskQuickFilterRetrieveService taskQuickFilterRetrieveService;
    private final TaskQuickFilterEntityConverter taskQuickFilterEntityConverter;
    private final TaskQuickFilterValueConverter taskQuickFilterValueConverter;
    private final TaskQuickFilterDtoConverter taskQuickFilterDtoConverter;
    private final PassiveService passiveService;

    @Transactional
    public TaskQuickFilterDto initialize(TaskQuickFilterInitializeVo taskQuickFilterInitializeVo) {
        log.info("Initialize task quick filter has started. taskQuickFilterInitializeVo: {}", taskQuickFilterInitializeVo);
        String projectId = taskQuickFilterInitializeVo.getProjectId();
        TaskQuickFilterCriteriaVo criteria = taskQuickFilterInitializeVo.getCriteria();
        String name = StringUtils.trim(taskQuickFilterInitializeVo.getName());
        validateProjectHasFewerThanMaxQuickFilters(projectId);
        validateNameIsNotTakenIgnoringCase(projectId, name, null);
        int lastOrder = taskQuickFilterRetrieveService.retrieveLastOrderOrMinusOneWhenProjectHasNoQuickFilter(projectId);
        TaskQuickFilter taskQuickFilter = taskQuickFilterEntityConverter.convert(taskQuickFilterInitializeVo, name, lastOrder + 1);
        TaskQuickFilter saved = taskQuickFilterRepository.saveAndFlush(taskQuickFilter);
        return saveValuesAndConvert(saved, criteria);
    }

    @Transactional
    public void initializeDefaultQuickFiltersOfNewProject(String workspaceId, String projectId) {
        log.info("Initialize default task quick filters of new project has started. workspaceId: {}, projectId: {}", workspaceId, projectId);
        List<TaskQuickFilterType> defaultTypes = Arrays.stream(TaskQuickFilterType.values())
                .filter(quickFilterType -> !TaskQuickFilterType.USER_DEFINED.equals(quickFilterType))
                .toList();
        IntStream.range(0, defaultTypes.size())
                .forEach(order -> initializeDefaultQuickFilter(workspaceId, projectId, defaultTypes.get(order), order));
    }

    @Transactional
    public TaskQuickFilterDto updateName(String taskQuickFilterId, String newName) {
        log.info("Update task quick filter name has started. taskQuickFilterId: {}, newName: {}", taskQuickFilterId, newName);
        TaskQuickFilter taskQuickFilter = taskQuickFilterRetrieveService.retrieveEntity(taskQuickFilterId);
        String name = StringUtils.trim(newName);
        validateNameIsNotTakenIgnoringCase(taskQuickFilter.getProjectId(), name, taskQuickFilterId);
        taskQuickFilter.setName(name);
        TaskQuickFilter saved = taskQuickFilterRepository.saveAndFlush(taskQuickFilter);
        return taskQuickFilterDtoConverter.convert(saved);
    }

    @Transactional
    public TaskQuickFilterDto replaceCriteria(String taskQuickFilterId, TaskQuickFilterCriteriaVo criteria, String performingAccountId) {
        log.info("Replace task quick filter criteria has started. taskQuickFilterId: {}, criteria: {}", taskQuickFilterId, criteria);
        String passiveId = passiveService.createUserActionPassive(performingAccountId);
        taskQuickFilterValueRepository.passivizeActiveValuesOfQuickFilter(taskQuickFilterId, passiveId);
        TaskQuickFilter taskQuickFilter = taskQuickFilterRetrieveService.retrieveEntity(taskQuickFilterId);
        return saveValuesAndConvert(taskQuickFilter, criteria);
    }

    @Transactional
    public TaskQuickFilterDto updateIsHidden(String taskQuickFilterId, boolean isHidden) {
        log.info("Update task quick filter is hidden has started. taskQuickFilterId: {}, isHidden: {}", taskQuickFilterId, isHidden);
        TaskQuickFilter taskQuickFilter = taskQuickFilterRetrieveService.retrieveEntity(taskQuickFilterId);
        taskQuickFilter.setIsHidden(isHidden);
        TaskQuickFilter saved = taskQuickFilterRepository.saveAndFlush(taskQuickFilter);
        return taskQuickFilterDtoConverter.convert(saved);
    }

    @Transactional
    public void changeOrder(String projectId, String taskQuickFilterId, int newOrder) {
        int currentOrder = taskQuickFilterRetrieveService.retrieveOrder(taskQuickFilterId);
        log.info("Change task quick filter order has started. taskQuickFilterId: {}, currentOrder: {}, newOrder: {}", taskQuickFilterId, currentOrder, newOrder);
        validateOrderInRange(projectId, newOrder);
        if (newOrder > currentOrder) {
            taskQuickFilterRepository.updateOrderDownward(projectId, currentOrder, newOrder);
        } else if (newOrder < currentOrder) {
            taskQuickFilterRepository.updateOrderUpward(projectId, currentOrder, newOrder);
        }
        taskQuickFilterRepository.updateOrder(taskQuickFilterId, newOrder);
    }

    @Transactional
    public void removeAndCloseGapInOrder(String projectId, String taskQuickFilterId, String performingAccountId) {
        int orderOfRemoved = taskQuickFilterRetrieveService.retrieveOrder(taskQuickFilterId);
        int lastOrder = taskQuickFilterRetrieveService.retrieveLastOrderOrMinusOneWhenProjectHasNoQuickFilter(projectId);
        String passiveId = passiveService.createUserActionPassive(performingAccountId);
        log.info("Remove task quick filter has started. taskQuickFilterId: {}, passiveId: {}", taskQuickFilterId, passiveId);
        TaskQuickFilter taskQuickFilter = taskQuickFilterRetrieveService.retrieveEntity(taskQuickFilterId);
        taskQuickFilter.setPassiveId(passiveId);
        taskQuickFilterRepository.saveAndFlush(taskQuickFilter);
        taskQuickFilterValueRepository.passivizeActiveValuesOfQuickFilter(taskQuickFilterId, passiveId);
        taskQuickFilterRepository.updateOrderDownward(projectId, orderOfRemoved, lastOrder);
    }

    private void initializeDefaultQuickFilter(String workspaceId, String projectId, TaskQuickFilterType quickFilterType, int order) {
        TaskQuickFilter taskQuickFilter = taskQuickFilterEntityConverter.convert(quickFilterType, workspaceId, projectId, order);
        TaskQuickFilter saved = taskQuickFilterRepository.saveAndFlush(taskQuickFilter);
        List<TaskQuickFilterValue> values = taskQuickFilterValueConverter.convertToOneEntityPerValue(saved.getTaskQuickFilterId(), quickFilterType);
        saveAndAssignActiveValues(saved, values);
    }

    private TaskQuickFilterDto saveValuesAndConvert(TaskQuickFilter taskQuickFilter, TaskQuickFilterCriteriaVo criteria) {
        List<TaskQuickFilterValue> values = taskQuickFilterValueConverter.convertToOneEntityPerValue(taskQuickFilter.getTaskQuickFilterId(), criteria);
        saveAndAssignActiveValues(taskQuickFilter, values);
        return taskQuickFilterDtoConverter.convert(taskQuickFilter);
    }

    private void saveAndAssignActiveValues(TaskQuickFilter taskQuickFilter, List<TaskQuickFilterValue> values) {
        List<TaskQuickFilterValue> savedValues = taskQuickFilterValueRepository.saveAllAndFlush(values);
        taskQuickFilter.setActiveValues(new LinkedHashSet<>(savedValues));
    }

    private void validateProjectHasFewerThanMaxQuickFilters(String projectId) {
        long quickFilterCount = taskQuickFilterRetrieveService.countQuickFiltersOfProject(projectId);
        if (quickFilterCount >= MAX_QUICK_FILTER_COUNT_OF_PROJECT) {
            throw new BusinessException(MAX_COUNT_EXCEEDED_MESSAGE_KEY, MAX_QUICK_FILTER_COUNT_OF_PROJECT);
        }
    }

    private void validateNameIsNotTakenIgnoringCase(String projectId, String name, String excludedTaskQuickFilterId) {
        if (taskQuickFilterRetrieveService.isNameTakenIgnoringCaseByAnotherQuickFilterOfProject(projectId, name, excludedTaskQuickFilterId)) {
            throw new BusinessException(NAME_TAKEN_MESSAGE_KEY, name);
        }
    }

    private void validateOrderInRange(String projectId, int newOrder) {
        int lastOrder = taskQuickFilterRetrieveService.retrieveLastOrderOrMinusOneWhenProjectHasNoQuickFilter(projectId);
        boolean inRange = newOrder >= 0 && newOrder <= lastOrder;
        if (!inRange) {
            throw new BusinessException(ORDER_OUT_OF_RANGE_MESSAGE_KEY, lastOrder, newOrder);
        }
    }
}

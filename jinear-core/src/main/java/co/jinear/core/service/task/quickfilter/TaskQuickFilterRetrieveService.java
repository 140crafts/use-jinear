package co.jinear.core.service.task.quickfilter;

import co.jinear.core.converter.task.quickfilter.TaskQuickFilterDtoConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.task.quickfilter.TaskQuickFilterDto;
import co.jinear.core.model.entity.task.TaskQuickFilter;
import co.jinear.core.repository.task.TaskQuickFilterRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskQuickFilterRetrieveService {

    private static final int ORDER_WHEN_PROJECT_HAS_NO_QUICK_FILTER = -1;

    private final TaskQuickFilterRepository taskQuickFilterRepository;
    private final TaskQuickFilterDtoConverter taskQuickFilterDtoConverter;

    public TaskQuickFilter retrieveEntity(String taskQuickFilterId) {
        log.info("Retrieve task quick filter entity has started. taskQuickFilterId: {}", taskQuickFilterId);
        return taskQuickFilterRepository.findByTaskQuickFilterIdAndPassiveIdIsNull(taskQuickFilterId)
                .orElseThrow(NotFoundException::new);
    }

    public TaskQuickFilterDto retrieve(String taskQuickFilterId) {
        TaskQuickFilter taskQuickFilter = retrieveEntity(taskQuickFilterId);
        return taskQuickFilterDtoConverter.convert(taskQuickFilter);
    }

    public List<TaskQuickFilterDto> retrieveQuickFiltersOfProjectInOrder(String projectId) {
        log.info("Retrieve task quick filters of project has started. projectId: {}", projectId);
        List<TaskQuickFilter> taskQuickFilters = taskQuickFilterRepository.findAllByProjectIdAndPassiveIdIsNullOrderByOrderAsc(projectId);
        return taskQuickFilters.stream()
                .map(taskQuickFilterDtoConverter::convert)
                .toList();
    }

    public long countQuickFiltersOfProject(String projectId) {
        return taskQuickFilterRepository.countAllByProjectIdAndPassiveIdIsNull(projectId);
    }

    public int retrieveOrder(String taskQuickFilterId) {
        return taskQuickFilterRepository.findOrder(taskQuickFilterId)
                .orElseThrow(NotFoundException::new);
    }

    public int retrieveLastOrderOrMinusOneWhenProjectHasNoQuickFilter(String projectId) {
        return taskQuickFilterRepository.findLastOrder(projectId)
                .orElse(ORDER_WHEN_PROJECT_HAS_NO_QUICK_FILTER);
    }

    public boolean isNameTakenIgnoringCaseByAnotherQuickFilterOfProject(String projectId, String name, String excludedTaskQuickFilterId) {
        List<String> idsOfQuickFiltersWithTheSameName = taskQuickFilterRepository.findAllActiveIdsOfProjectWithNameIgnoringCase(projectId, name);
        return idsOfQuickFiltersWithTheSameName.stream()
                .anyMatch(taskQuickFilterId -> !Objects.equals(taskQuickFilterId, excludedTaskQuickFilterId));
    }
}

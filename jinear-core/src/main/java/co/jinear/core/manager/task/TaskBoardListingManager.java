package co.jinear.core.manager.task;


import co.jinear.core.model.dto.PageDto;
import co.jinear.core.model.dto.task.*;
import co.jinear.core.model.response.task.TaskAndTaskBoardRelationResponse;
import co.jinear.core.model.response.task.TaskBoardListingPaginatedResponse;
import co.jinear.core.model.response.task.TaskBoardRetrieveResponse;
import co.jinear.core.service.SessionInfoService;
import co.jinear.core.service.task.TaskProjectVisibilityMaskService;
import co.jinear.core.service.task.TaskRetrieveService;
import co.jinear.core.service.task.board.TaskBoardListingService;
import co.jinear.core.service.task.board.TaskBoardRetrieveService;
import co.jinear.core.service.task.board.entry.TaskBoardEntryListingService;
import co.jinear.core.validator.project.ProjectAccessValidator;
import co.jinear.core.validator.task.TaskAccessValidator;
import co.jinear.core.validator.workspace.WorkspaceValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskBoardListingManager {

    private final WorkspaceValidator workspaceValidator;
    private final ProjectAccessValidator projectAccessValidator;
    private final SessionInfoService sessionInfoService;
    private final TaskBoardListingService taskBoardListingService;
    private final TaskBoardRetrieveService taskBoardRetrieveService;
    private final TaskAccessValidator taskAccessValidator;
    private final TaskBoardEntryListingService taskBoardEntryListingService;
    private final TaskRetrieveService taskRetrieveService;
    private final TaskProjectVisibilityMaskService taskProjectVisibilityMaskService;

    public TaskBoardRetrieveResponse retrieve(String taskBoardId) {
        String currentAccountId = sessionInfoService.currentAccountId();
        TaskBoardDto taskBoardDto = taskBoardRetrieveService.retrieve(taskBoardId);
        projectAccessValidator.validateProjectAccess(currentAccountId, taskBoardDto.getProjectId());
        log.info("Retrieve task board has started. currentAccountId: {}", currentAccountId);
        return mapResponse(taskBoardDto);
    }

    public TaskBoardListingPaginatedResponse retrieveAllByProject(String workspaceId, String projectId, Integer page) {
        String currentAccountId = sessionInfoService.currentAccountId();
        projectAccessValidator.validateProjectAccess(currentAccountId, projectId);
        log.info("Retrieve all task boards has started. currentAccountId: {}", currentAccountId);
        Page<TaskBoardDto> results = taskBoardListingService.retrieveTaskBoards(workspaceId, projectId, page);
        return mapResponse(results);
    }

    public TaskBoardListingPaginatedResponse filterAllByName(String workspaceId, String filterRecentsByName, Integer page) {
        String currentAccountId = sessionInfoService.currentAccountId();
        workspaceValidator.validateHasAccess(currentAccountId, workspaceId);
        log.info("Retrieve all task boards has started. currentAccountId: {}", currentAccountId);
        Page<TaskBoardDto> results = taskBoardListingService.retrieveTaskBoardsFilterByName(workspaceId, filterRecentsByName, page);
        return mapResponse(results);
    }

    public TaskBoardListingPaginatedResponse filterAllByProjectAndName(String workspaceId, String projectId, String filterRecentsByName, Integer page) {
        String currentAccountId = sessionInfoService.currentAccountId();
        projectAccessValidator.validateProjectAccess(currentAccountId, projectId);
        log.info("Retrieve all task boards has started. currentAccountId: {}", currentAccountId);
        Page<TaskBoardDto> results = taskBoardListingService.retrieveTaskBoardsFilterByProjectAndName(workspaceId, projectId, filterRecentsByName, page);
        return mapResponse(results);
    }

    public TaskAndTaskBoardRelationResponse retrieveTasksBoardAndRecentBoards(String taskId, String filterRecentsByName) {
        String currentAccountId = sessionInfoService.currentAccountId();
        TaskDto taskDto = taskRetrieveService.retrievePlain(taskId);
        taskAccessValidator.validateTaskAccess(currentAccountId, taskDto);
        log.info("Retrieve tasks board and recent boards has started. currentAccountId: {}", currentAccountId);
        List<TaskBoardEntryDetailedDto> taskAlreadyInTheseBoards = retrieveTasksBoardsWithRelationsHiddenFromAccountMasked(currentAccountId, taskId);
        PageDto<TaskBoardDto> recentBoardsPageDto = retrieveRecentBoardsTaskNotInAndFilterByName(taskDto, taskAlreadyInTheseBoards, filterRecentsByName);
        TaskAndTaskBoardRelationDto taskAndTaskBoardRelation = mapTaskAndTaskBoardRelationDto(taskAlreadyInTheseBoards, recentBoardsPageDto);
        return mapResponse(taskAndTaskBoardRelation);
    }

    private List<TaskBoardEntryDetailedDto> retrieveTasksBoardsWithRelationsHiddenFromAccountMasked(String accountId, String taskId) {
        List<TaskBoardEntryDetailedDto> tasksBoardEntries = taskBoardEntryListingService.retrieveAllEntriesRelatedWithTask(taskId);
        List<TaskDto> taskOfEachEntry = tasksBoardEntries.stream()
                .map(TaskBoardEntryDto::getTask)
                .filter(Objects::nonNull)
                .toList();
        taskProjectVisibilityMaskService.maskRelationsHiddenFromAccountInEachTask(accountId, taskOfEachEntry);
        return tasksBoardEntries;
    }

    private PageDto<TaskBoardDto> retrieveRecentBoardsTaskNotInAndFilterByName(TaskDto taskDto, List<TaskBoardEntryDetailedDto> taskAlreadyInTheseBoards, String filterRecentsByName) {
        List<String> taskAlreadyInTheseBoardsIds = taskAlreadyInTheseBoards
                .stream()
                .map(TaskBoardEntryDto::getTaskBoardId)
                .toList();

        Page<TaskBoardDto> recentBoardsPage = Optional.ofNullable(filterRecentsByName)
                .filter(StringUtils::isNotBlank)
                .map(name -> taskBoardListingService.retrieveTaskBoardsExcludingSomeAndFilterByName(taskAlreadyInTheseBoardsIds, taskDto.getWorkspaceId(), taskDto.getProjectId(), filterRecentsByName, 0))
                .orElseGet(() -> Optional.of(taskAlreadyInTheseBoardsIds)
                        .filter(boardIds -> Boolean.FALSE.equals(boardIds.isEmpty()))
                        .map(boardIds -> taskBoardListingService.retrieveTaskBoardsExcludingSome(taskAlreadyInTheseBoardsIds, taskDto.getWorkspaceId(), taskDto.getProjectId(), 0))
                        .orElseGet(() -> taskBoardListingService.retrieveTaskBoards(taskDto.getWorkspaceId(), taskDto.getProjectId(), 0))
                );

        return new PageDto<>(recentBoardsPage);
    }

    private TaskAndTaskBoardRelationDto mapTaskAndTaskBoardRelationDto(List<TaskBoardEntryDetailedDto> taskAlreadyInTheseBoards, PageDto<TaskBoardDto> recentBoardsPageDto) {
        TaskAndTaskBoardRelationDto taskAndTaskBoardRelation = new TaskAndTaskBoardRelationDto();
        taskAndTaskBoardRelation.setRecentBoards(recentBoardsPageDto);
        taskAndTaskBoardRelation.setAlreadyAddedBoards(taskAlreadyInTheseBoards);
        return taskAndTaskBoardRelation;
    }

    private TaskAndTaskBoardRelationResponse mapResponse(TaskAndTaskBoardRelationDto taskAndTaskBoardRelation) {
        TaskAndTaskBoardRelationResponse taskAndTaskBoardRelationResponse = new TaskAndTaskBoardRelationResponse();
        taskAndTaskBoardRelationResponse.setTaskAndTaskBoardRelation(taskAndTaskBoardRelation);
        return taskAndTaskBoardRelationResponse;
    }

    private TaskBoardRetrieveResponse mapResponse(TaskBoardDto taskBoardDto) {
        TaskBoardRetrieveResponse response = new TaskBoardRetrieveResponse();
        response.setTaskBoardDto(taskBoardDto);
        return response;
    }

    private TaskBoardListingPaginatedResponse mapResponse(Page<TaskBoardDto> results) {
        PageDto<TaskBoardDto> pageDto = new PageDto<>(results);
        TaskBoardListingPaginatedResponse taskBoardListingPaginatedResponse = new TaskBoardListingPaginatedResponse();
        taskBoardListingPaginatedResponse.setTaskListDetailedDtoPageDto(pageDto);
        return taskBoardListingPaginatedResponse;
    }
}

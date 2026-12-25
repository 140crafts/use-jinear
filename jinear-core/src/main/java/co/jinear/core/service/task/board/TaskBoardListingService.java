package co.jinear.core.service.task.board;

import co.jinear.core.converter.task.TaskBoardDtoConverter;
import co.jinear.core.model.dto.task.TaskBoardDto;
import co.jinear.core.repository.TaskBoardRepository;
import co.jinear.core.system.NormalizeHelper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskBoardListingService {

    private static final int PAGE_SIZE = 15;
    private static final int SEARCH_PAGE_SIZE = 75;

    private final TaskBoardRepository taskBoardRepository;
    private final TaskBoardDtoConverter taskBoardDtoConverter;

    public Page<TaskBoardDto> retrieveTaskBoards(String workspaceId, String teamId, int page) {
        log.info("Retrieve all task boards from workspace and project has started. workspaceId: {}, teamId: {}, page: {}", workspaceId, teamId, page);
        return taskBoardRepository.findAllByWorkspaceIdAndTeamIdAndPassiveIdIsNullOrderByCreatedDateDesc(workspaceId, teamId, PageRequest.of(page, PAGE_SIZE))
                .map(taskBoardDtoConverter::convert);
    }

    public Page<TaskBoardDto> retrieveTaskBoardsExcludingSome(List<String> excludingBoardIds, String workspaceId, String teamId, int page) {
        log.info("Retrieve all task boards with some exclusion from workspace and project has started. workspaceId: {}, teamId: {}, page: {}, excludingBoardIds: [{}]", workspaceId, teamId, page, NormalizeHelper.listToString(excludingBoardIds));
        return taskBoardRepository.findAllByTaskBoardIdNotInAndWorkspaceIdAndTeamIdAndPassiveIdIsNullOrderByCreatedDateDesc(excludingBoardIds, workspaceId, teamId, PageRequest.of(page, SEARCH_PAGE_SIZE))
                .map(taskBoardDtoConverter::convert);
    }

    public Page<TaskBoardDto> retrieveTaskBoardsFilterByName(String workspaceId, String filterRecentsByName, int page) {
        log.info("Retrieve filtered task boards from workspace has started. workspaceId: {}, filterRecentsByName: {}, page: {}", workspaceId, filterRecentsByName, page);
        String filterLike = "%" + filterRecentsByName + "%";
        return taskBoardRepository.findAllByWorkspaceIdAndTitleLikeIgnoreCaseAndPassiveIdIsNullOrderByCreatedDateDesc(workspaceId, filterLike, PageRequest.of(page, SEARCH_PAGE_SIZE))
                .map(taskBoardDtoConverter::convert);
    }

    public Page<TaskBoardDto> retrieveTaskBoardsFilterByProjectAndName(String workspaceId, String teamId, String filterRecentsByName, int page) {
        log.info("Retrieve filtered task boards from workspace and project has started. workspaceId: {}, teamId: {}, filterRecentsByName: {}, page: {}", workspaceId, teamId, filterRecentsByName, page);
        String filterLike = "%" + filterRecentsByName + "%";
        return taskBoardRepository.findAllByWorkspaceIdAndTeamIdAndTitleLikeIgnoreCaseAndPassiveIdIsNullOrderByCreatedDateDesc(workspaceId, teamId, filterLike, PageRequest.of(page, SEARCH_PAGE_SIZE))
                .map(taskBoardDtoConverter::convert);
    }

    public Page<TaskBoardDto> retrieveTaskBoardsExcludingSomeAndFilterByName(List<String> excludingBoardIds, String workspaceId, String teamId, String filterRecentsByName, int page) {
        log.info("Retrieve all task boards with some exclusion from workspace and project has started. workspaceId: {}, teamId: {}, filterRecentsByName: {}, page: {}, excludingBoardIds: [{}]", workspaceId, teamId, filterRecentsByName, page, NormalizeHelper.listToString(excludingBoardIds));
        String filterLike = "%" + filterRecentsByName + "%";
        return taskBoardRepository.findAllByTaskBoardIdNotInAndWorkspaceIdAndTeamIdAndTitleLikeIgnoreCaseAndPassiveIdIsNullOrderByCreatedDateDesc(excludingBoardIds, workspaceId, teamId, filterLike, PageRequest.of(page, SEARCH_PAGE_SIZE))
                .map(taskBoardDtoConverter::convert);
    }

    public long countAllByWorkspaceIdAndTeamIdInAndTaskBoardIdInAndPassiveIdIsNull(String workspaceId, List<String> teamIds, List<String> taskBoardId) {
        log.info("Count all by workspace id and project id in and task board id in and passive id is null has started. workspaceId: {}, teamIds: [{}], taskBoardId: [{}]", workspaceId, NormalizeHelper.listToString(teamIds), NormalizeHelper.listToString(taskBoardId));
        return taskBoardRepository.countAllByWorkspaceIdAndTeamIdInAndTaskBoardIdInAndPassiveIdIsNull(workspaceId, teamIds, taskBoardId);
    }
}

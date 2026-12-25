package co.jinear.core.service.workspace.activity;

import co.jinear.core.converter.workspace.WorkspaceActivityConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.workspace.WorkspaceActivityDto;
import co.jinear.core.model.entity.SessionInfo;
import co.jinear.core.model.entity.workspace.WorkspaceActivity;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import co.jinear.core.repository.WorkspaceActivityRepository;
import co.jinear.core.system.NormalizeHelper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class WorkspaceActivityRetrieveService {

    private final WorkspaceActivityRepository workspaceActivityRepository;
    private final WorkspaceActivityConverter workspaceActivityConverter;

    public WorkspaceActivityDto retrieveWorkspaceLatestActivity(String workspaceId, List<String> projectIdList) {
        log.info("Retrieve workspace latest activity has started. workspaceId: {}, projectIdList: {}", workspaceId, NormalizeHelper.listToString(projectIdList));
        return workspaceActivityRepository.findFirstByWorkspaceIdAndProjectIdIsInAndPassiveIdIsNullOrderByCreatedDateDesc(workspaceId, projectIdList)
                .map(workspaceActivityConverter::map)
                .orElseThrow(NotFoundException::new);
    }

    public Optional<String> retrieveNameOfClientThatCreatedTask(String taskId) {
        log.info("Retrieve name of client that created task has started. taskId: {}", taskId);
        return workspaceActivityRepository.findFirstByTaskIdAndTypeAndPassiveIdIsNullOrderByCreatedDateAsc(taskId, WorkspaceActivityType.TASK_INITIALIZED)
                .map(WorkspaceActivity::getPerformedBySession)
                .map(SessionInfo::getClientName);
    }
}

package co.jinear.core.service.workspace.activity;

import co.jinear.core.model.dto.workspace.WorkspaceActivityDto;
import co.jinear.core.model.entity.workspace.WorkspaceActivity;
import co.jinear.core.model.vo.workspace.WorkspaceActivityFilterVo;
import co.jinear.core.repository.WorkspaceActivityFilterRepository;
import co.jinear.core.service.session.SessionClientNameService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class WorkspaceActivityFilterService {

    private final WorkspaceActivityFilterRepository workspaceActivityFilterRepository;
    private final WorkspaceActivityDetailRetrieveService workspaceActivityDetailRetrieveService;
    private final SessionClientNameService sessionClientNameService;

    public Page<WorkspaceActivityDto> filterActivities(WorkspaceActivityFilterVo workspaceActivityFilterVo) {
        log.info("Filter workspace activities has started. workspaceActivityFilterVo: {}", workspaceActivityFilterVo);
        Page<WorkspaceActivity> workspaceActivities = workspaceActivityFilterRepository.filterBy(workspaceActivityFilterVo);
        List<String> sessionInfoIds = workspaceActivities.stream()
                .map(WorkspaceActivity::getPerformedBySessionId)
                .toList();
        Map<String, String> clientNames = sessionClientNameService.retrieveClientNamesOfConnectionSessions(sessionInfoIds);
        return workspaceActivities.map(workspaceActivity -> mapActivity(workspaceActivity, clientNames));
    }

    private WorkspaceActivityDto mapActivity(WorkspaceActivity workspaceActivity, Map<String, String> clientNames) {
        WorkspaceActivityDto workspaceActivityDto = workspaceActivityDetailRetrieveService.retrieveDetailsAndMap(workspaceActivity);
        Optional.ofNullable(workspaceActivity.getPerformedBySessionId())
                .map(clientNames::get)
                .ifPresent(workspaceActivityDto::setViaClientName);
        return workspaceActivityDto;
    }
}

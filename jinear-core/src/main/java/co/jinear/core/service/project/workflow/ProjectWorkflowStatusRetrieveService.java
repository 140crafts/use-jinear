package co.jinear.core.service.project.workflow;

import co.jinear.core.converter.project.ProjectWorkflowStatusConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.team.workflow.GroupedTeamWorkflowStatusListDto;
import co.jinear.core.model.dto.team.workflow.TeamWorkflowStatusDto;
import co.jinear.core.model.entity.project.ProjectWorkflowStatus;
import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
import co.jinear.core.repository.ProjectWorkflowStatusRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProjectWorkflowStatusRetrieveService {

    private final ProjectWorkflowStatusRepository projectWorkflowStatusRepository;
    private final ProjectWorkflowStatusConverter projectWorkflowStatusConverter;

    public ProjectWorkflowStatus retrieveEntity(String teamWorkflowStatusId) {
        log.info("Retrieve project workflow status entity has started. teamWorkflowStatusId: {}", teamWorkflowStatusId);
        return projectWorkflowStatusRepository.findByTeamWorkflowStatusIdAndPassiveIdIsNull(teamWorkflowStatusId)
                .orElseThrow(NotFoundException::new);
    }

    public TeamWorkflowStatusDto retrieve(String teamWorkflowStatusId) {
        log.info("Retrieve project workflow status has started. teamWorkflowStatusId: {}", teamWorkflowStatusId);
        return retrieveOptional(teamWorkflowStatusId)
                .orElseThrow(NotFoundException::new);
    }

    public Optional<TeamWorkflowStatusDto> retrieveOptional(String teamWorkflowStatusId) {
        log.info("Retrieve project workflow status has started. teamWorkflowStatusId: {}", teamWorkflowStatusId);
        return projectWorkflowStatusRepository.findByTeamWorkflowStatusIdAndPassiveIdIsNull(teamWorkflowStatusId)
                .map(projectWorkflowStatusConverter::map);
    }

    public List<TeamWorkflowStatusDto> retrieveAll(String teamId) {
        log.info("Retrieve all project workflow statuses has started. teamId: {}", teamId);
        return projectWorkflowStatusRepository.findAllByTeamIdAndPassiveIdIsNullOrderByOrderAsc(teamId).stream()
                .map(projectWorkflowStatusConverter::map)
                .toList();
    }

    public GroupedTeamWorkflowStatusListDto retrieveAllGrouped(String teamId) {
        log.info("Retrieve all project workflow grouped statuses has started. teamId: {}", teamId);
        List<TeamWorkflowStatusDto> teamWorkflowStatusDtos = retrieveAll(teamId);
        HashMap<ProjectWorkflowStateGroup, List<TeamWorkflowStatusDto>> groupedTeamWorkflowStatuses = new HashMap<>();
        teamWorkflowStatusDtos.stream().forEach(teamWorkflowStatusDto -> {
            List<TeamWorkflowStatusDto> list = groupedTeamWorkflowStatuses.getOrDefault(teamWorkflowStatusDto.getWorkflowStateGroup(), new ArrayList<>());
            list.add(teamWorkflowStatusDto);
            groupedTeamWorkflowStatuses.put(teamWorkflowStatusDto.getWorkflowStateGroup(), list);
        });
        GroupedTeamWorkflowStatusListDto groupedTeamWorkflowStatusListDto = new GroupedTeamWorkflowStatusListDto();
        groupedTeamWorkflowStatusListDto.setGroupedTeamWorkflowStatuses(groupedTeamWorkflowStatuses);
        return groupedTeamWorkflowStatusListDto;
    }

    public List<ProjectWorkflowStatus> retrieveAllFromSameStateGroup(String workspaceId, String teamId, ProjectWorkflowStateGroup workflowStateGroup) {
        log.info("Retrieve all from same state group project workflow statuses has started. workspaceId: {}, teamId: {}, workflowStateGroup: {}", workspaceId, teamId, workflowStateGroup);
        return projectWorkflowStatusRepository.findAllByWorkspaceIdAndTeamIdAndWorkflowStateGroupAndPassiveIdIsNullOrderByOrderAsc(workspaceId, teamId, workflowStateGroup);
    }

    public TeamWorkflowStatusDto retrieveFirstFromGroup(String teamId, ProjectWorkflowStateGroup workflowStateGroup) {
        log.info("Retrieve first from group has started. teamId: {}, workflowStateGroup: {}", teamId, workflowStateGroup);
        return projectWorkflowStatusRepository.findFirstByTeamIdAndWorkflowStateGroupAndPassiveIdIsNullOrderByOrderDesc(teamId, workflowStateGroup)
                .map(projectWorkflowStatusConverter::map)
                .orElseThrow(NotFoundException::new);
    }

    public int retrieveNextAvailableOrderNo(String teamId, ProjectWorkflowStateGroup workflowStateGroup) {
        return projectWorkflowStatusRepository.findFirstByTeamIdAndWorkflowStateGroupAndPassiveIdIsNullOrderByOrderDesc(teamId, workflowStateGroup)
                .map(ProjectWorkflowStatus::getOrder)
                .map(order -> order + 1)
                .orElse(0);
    }

    public long projectWorkflowStatusStateGroupCount(String workspaceId, String teamId, ProjectWorkflowStateGroup workflowStateGroup) {
        return projectWorkflowStatusRepository.countAllByWorkspaceIdAndTeamIdAndWorkflowStateGroupAndPassiveIdIsNull(workspaceId, teamId, workflowStateGroup);
    }
}

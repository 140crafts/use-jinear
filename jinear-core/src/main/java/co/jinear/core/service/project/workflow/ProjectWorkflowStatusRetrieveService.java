package co.jinear.core.service.project.workflow;

import co.jinear.core.converter.project.ProjectWorkflowStatusConverter;
import co.jinear.core.exception.NotFoundException;
import co.jinear.core.model.dto.project.workflow.GroupedProjectWorkflowStatusListDto;
import co.jinear.core.model.dto.project.workflow.ProjectWorkflowStatusDto;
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

    public ProjectWorkflowStatus retrieveEntity(String projectWorkflowStatusId) {
        log.info("Retrieve project workflow status entity has started. projectWorkflowStatusId: {}", projectWorkflowStatusId);
        return projectWorkflowStatusRepository.findByProjectWorkflowStatusIdAndPassiveIdIsNull(projectWorkflowStatusId)
                .orElseThrow(NotFoundException::new);
    }

    public ProjectWorkflowStatusDto retrieve(String projectWorkflowStatusId) {
        log.info("Retrieve project workflow status has started. projectWorkflowStatusId: {}", projectWorkflowStatusId);
        return retrieveOptional(projectWorkflowStatusId)
                .orElseThrow(NotFoundException::new);
    }

    public Optional<ProjectWorkflowStatusDto> retrieveOptional(String projectWorkflowStatusId) {
        log.info("Retrieve project workflow status has started. projectWorkflowStatusId: {}", projectWorkflowStatusId);
        return projectWorkflowStatusRepository.findByProjectWorkflowStatusIdAndPassiveIdIsNull(projectWorkflowStatusId)
                .map(projectWorkflowStatusConverter::map);
    }

    public List<ProjectWorkflowStatusDto> retrieveAll(String projectId) {
        log.info("Retrieve all project workflow statuses has started. projectId: {}", projectId);
        return projectWorkflowStatusRepository.findAllByProjectIdAndPassiveIdIsNullOrderByOrderAsc(projectId).stream()
                .map(projectWorkflowStatusConverter::map)
                .toList();
    }

    public GroupedProjectWorkflowStatusListDto retrieveAllGrouped(String projectId) {
        log.info("Retrieve all project workflow grouped statuses has started. projectId: {}", projectId);
        List<ProjectWorkflowStatusDto> projectWorkflowStatusDtos = retrieveAll(projectId);
        HashMap<ProjectWorkflowStateGroup, List<ProjectWorkflowStatusDto>> groupedProjectWorkflowStatuses = new HashMap<>();
        projectWorkflowStatusDtos.stream().forEach(projectWorkflowStatusDto -> {
            List<ProjectWorkflowStatusDto> list = groupedProjectWorkflowStatuses.getOrDefault(projectWorkflowStatusDto.getWorkflowStateGroup(), new ArrayList<>());
            list.add(projectWorkflowStatusDto);
            groupedProjectWorkflowStatuses.put(projectWorkflowStatusDto.getWorkflowStateGroup(), list);
        });
        GroupedProjectWorkflowStatusListDto groupedProjectWorkflowStatusListDto = new GroupedProjectWorkflowStatusListDto();
        groupedProjectWorkflowStatusListDto.setGroupedProjectWorkflowStatuses(groupedProjectWorkflowStatuses);
        return groupedProjectWorkflowStatusListDto;
    }

    public List<ProjectWorkflowStatus> retrieveAllFromSameStateGroup(String workspaceId, String projectId, ProjectWorkflowStateGroup workflowStateGroup) {
        log.info("Retrieve all from same state group project workflow statuses has started. workspaceId: {}, projectId: {}, workflowStateGroup: {}", workspaceId, projectId, workflowStateGroup);
        return projectWorkflowStatusRepository.findAllByWorkspaceIdAndProjectIdAndWorkflowStateGroupAndPassiveIdIsNullOrderByOrderAsc(workspaceId, projectId, workflowStateGroup);
    }

    public ProjectWorkflowStatusDto retrieveFirstFromGroup(String projectId, ProjectWorkflowStateGroup workflowStateGroup) {
        log.info("Retrieve first from group has started. projectId: {}, workflowStateGroup: {}", projectId, workflowStateGroup);
        return projectWorkflowStatusRepository.findFirstByProjectIdAndWorkflowStateGroupAndPassiveIdIsNullOrderByOrderDesc(projectId, workflowStateGroup)
                .map(projectWorkflowStatusConverter::map)
                .orElseThrow(NotFoundException::new);
    }

    public int retrieveNextAvailableOrderNo(String projectId, ProjectWorkflowStateGroup workflowStateGroup) {
        return projectWorkflowStatusRepository.findFirstByProjectIdAndWorkflowStateGroupAndPassiveIdIsNullOrderByOrderDesc(projectId, workflowStateGroup)
                .map(ProjectWorkflowStatus::getOrder)
                .map(order -> order + 1)
                .orElse(0);
    }

    public long projectWorkflowStatusStateGroupCount(String workspaceId, String projectId, ProjectWorkflowStateGroup workflowStateGroup) {
        return projectWorkflowStatusRepository.countAllByWorkspaceIdAndProjectIdAndWorkflowStateGroupAndPassiveIdIsNull(workspaceId, projectId, workflowStateGroup);
    }
}

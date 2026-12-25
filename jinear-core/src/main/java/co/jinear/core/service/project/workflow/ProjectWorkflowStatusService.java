package co.jinear.core.service.project.workflow;

import co.jinear.core.converter.project.ProjectWorkflowStatusConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.team.workflow.TeamWorkflowStatusDto;
import co.jinear.core.model.entity.project.ProjectWorkflowStatus;
import co.jinear.core.model.enumtype.icon.AppIconEnumType;
import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
import co.jinear.core.model.vo.project.workflow.InitializeProjectWorkflowStatusVo;
import co.jinear.core.repository.ProjectWorkflowStatusRepository;
import co.jinear.core.service.passive.PassiveService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import jakarta.transaction.Transactional;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProjectWorkflowStatusService {

    private static final String CANNOT_REMOVE_LAST_MESSAGE_KEY = "workspace.team.workflow-status.cannot-remove-last";
    private static final String MAX_COUNT_EXCEEDED_MESSAGE_KEY = "workspace.team.workflow-status.max-count-exceeded";
    private static final String REORDER_LIST_MISMATCH_MESSAGE_KEY = "workspace.team.workflow-status.reorder-list-mismatch";

    private final int MAX_SAME_GROUP_STATUS_COUNT = 100;

    private final ProjectWorkflowStatusRepository projectWorkflowStatusRepository;
    private final ProjectWorkflowStatusRetrieveService projectWorkflowStatusRetrieveService;
    private final ProjectWorkflowStatusLockService projectWorkflowStatusLockService;
    private final PassiveService passiveService;
    private final ProjectWorkflowStatusConverter projectWorkflowStatusConverter;

    public TeamWorkflowStatusDto initializeProjectWorkflowStatus(InitializeProjectWorkflowStatusVo initializeProjectWorkflowStatusVo) {
        log.info("Initialize project workflow status has started. initializeProjectWorkflowStatusVo: {}", initializeProjectWorkflowStatusVo);
        validateStateGroupElementCount(initializeProjectWorkflowStatusVo.getWorkspaceId(), initializeProjectWorkflowStatusVo.getTeamId(), initializeProjectWorkflowStatusVo.getWorkflowStateGroup());
        projectWorkflowStatusLockService.lockProjectWorkflow(initializeProjectWorkflowStatusVo.getTeamId());
        try {
            int nextAvailableOrderNo = getNextAvailableOrderNo(initializeProjectWorkflowStatusVo);
            ProjectWorkflowStatus projectWorkflowStatus = projectWorkflowStatusConverter.map(initializeProjectWorkflowStatusVo);
            projectWorkflowStatus.setOrder(nextAvailableOrderNo);
            ProjectWorkflowStatus saved = projectWorkflowStatusRepository.saveAndFlush(projectWorkflowStatus);
            return projectWorkflowStatusConverter.map(saved);
        } catch (Exception e) {
            log.error("An error occurred while adding project workflow status.", e);
            throw e;
        } finally {
            projectWorkflowStatusLockService.unlockProjectWorkflow(initializeProjectWorkflowStatusVo.getTeamId());
        }
    }

    @Transactional
    public void removeProjectWorkflowStatus(String teamWorkflowStatusId, String performingAccountId) {
        log.info("Remove project workflow status has started. teamWorkflowStatusId: {}", teamWorkflowStatusId);
        ProjectWorkflowStatus projectWorkflowStatus = projectWorkflowStatusRetrieveService.retrieveEntity(teamWorkflowStatusId);
        //todo add validation for does any active task in this status?
        projectWorkflowStatusLockService.lockProjectWorkflow(projectWorkflowStatus.getTeamId());
        try {
            validateStateGroupHasMoreThanOneElement(projectWorkflowStatus.getWorkspaceId(), projectWorkflowStatus.getTeamId(), projectWorkflowStatus.getWorkflowStateGroup());
            String passiveId = passiveService.createUserActionPassive(performingAccountId);
            projectWorkflowStatus.setPassiveId(passiveId);
            projectWorkflowStatusRepository.save(projectWorkflowStatus);
            rearrangeOrder(projectWorkflowStatus.getWorkspaceId(), projectWorkflowStatus.getTeamId(), projectWorkflowStatus.getWorkflowStateGroup());
            log.info("Remove project workflow status has finished. teamWorkflowStatusId: {}, passiveId: {}", teamWorkflowStatusId, passiveId);
        } finally {
            projectWorkflowStatusLockService.unlockProjectWorkflow(projectWorkflowStatus.getTeamId());
        }
    }

    public void changeProjectWorkflowStatusOrder(String teamWorkflowStatusId, String replaceWithTeamWorkflowStatusId) {
        log.info("Replacing workflow status order. teamWorkflowStatusId: {}, replaceWithTeamWorkflowStatusId: {}", teamWorkflowStatusId, replaceWithTeamWorkflowStatusId);
        ProjectWorkflowStatus projectWorkflowStatus = projectWorkflowStatusRetrieveService.retrieveEntity(teamWorkflowStatusId);
        ProjectWorkflowStatus replaceWithProjectWorkflowStatus = projectWorkflowStatusRetrieveService.retrieveEntity(replaceWithTeamWorkflowStatusId);
        log.info("Current order: {} of projectWorkflowStatus: {}", projectWorkflowStatus.getOrder(), projectWorkflowStatus.getTeamWorkflowStatusId());
        log.info("Current order: {} of replaceWithProjectWorkflowStatus: {}", replaceWithProjectWorkflowStatus.getOrder(), replaceWithProjectWorkflowStatus.getTeamWorkflowStatusId());
        int order = projectWorkflowStatus.getOrder();
        projectWorkflowStatus.setOrder(replaceWithProjectWorkflowStatus.getOrder());
        replaceWithProjectWorkflowStatus.setOrder(order);
        projectWorkflowStatusRepository.save(projectWorkflowStatus);
        projectWorkflowStatusRepository.save(replaceWithProjectWorkflowStatus);
        log.info("Orders replaced.");
    }

    @Transactional
    public void reorderProjectWorkflowStatuses(String workspaceId, String teamId, ProjectWorkflowStateGroup workflowStateGroup, List<String> orderedTeamWorkflowStatusIds) {
        log.info("Reorder project workflow statuses has started. teamId: {}, workflowStateGroup: {}", teamId, workflowStateGroup);
        projectWorkflowStatusLockService.lockProjectWorkflow(teamId);
        try {
            List<ProjectWorkflowStatus> projectWorkflowStatuses = projectWorkflowStatusRetrieveService.retrieveAllFromSameStateGroup(workspaceId, teamId, workflowStateGroup);
            validateOrderedIdsMatchesStateGroup(projectWorkflowStatuses, orderedTeamWorkflowStatusIds);
            Map<String, ProjectWorkflowStatus> teamWorkflowStatusMap = projectWorkflowStatuses.stream()
                    .collect(Collectors.toMap(ProjectWorkflowStatus::getTeamWorkflowStatusId, Function.identity()));
            for (int i = 0; i < orderedTeamWorkflowStatusIds.size(); i++) {
                ProjectWorkflowStatus projectWorkflowStatus = teamWorkflowStatusMap.get(orderedTeamWorkflowStatusIds.get(i));
                projectWorkflowStatus.setOrder(i);
                log.info("Reordered project workflow status. teamWorkflowStatusId: {}, order: {}", projectWorkflowStatus.getTeamWorkflowStatusId(), i);
            }
            projectWorkflowStatusRepository.saveAll(projectWorkflowStatuses);
            log.info("Reorder project workflow statuses has finished.");
        } finally {
            projectWorkflowStatusLockService.unlockProjectWorkflow(teamId);
        }
    }

    public TeamWorkflowStatusDto changeProjectWorkflowStatusName(String teamWorkflowStatusId, String newName) {
        log.info("Change project workflow status name has started. teamWorkflowStatusId: {}, newName: {}", teamWorkflowStatusId, newName);
        ProjectWorkflowStatus projectWorkflowStatus = projectWorkflowStatusRetrieveService.retrieveEntity(teamWorkflowStatusId);
        projectWorkflowStatus.setName(newName);
        projectWorkflowStatusRepository.save(projectWorkflowStatus);
        log.info("Change project workflow status name has ended");
        return projectWorkflowStatusConverter.map(projectWorkflowStatus);
    }

    public TeamWorkflowStatusDto changeProjectWorkflowStatusIconAndIconColor(String teamWorkflowStatusId, AppIconEnumType icon, String iconColor) {
        log.info("Change project workflow status icon and icon color has started. teamWorkflowStatusId: {}, icon: {}, iconColor: {}", teamWorkflowStatusId, icon, iconColor);
        ProjectWorkflowStatus projectWorkflowStatus = projectWorkflowStatusRetrieveService.retrieveEntity(teamWorkflowStatusId);
        String iconColorOrNullWhenEmpty = StringUtils.defaultIfEmpty(iconColor, null);
        projectWorkflowStatus.setIcon(icon);
        projectWorkflowStatus.setIconColor(iconColorOrNullWhenEmpty);
        projectWorkflowStatusRepository.save(projectWorkflowStatus);
        log.info("Change project workflow status icon and icon color has ended");
        return projectWorkflowStatusConverter.map(projectWorkflowStatus);
    }

    private int getNextAvailableOrderNo(InitializeProjectWorkflowStatusVo initializeProjectWorkflowStatusVo) {
        return projectWorkflowStatusRetrieveService.retrieveNextAvailableOrderNo(initializeProjectWorkflowStatusVo.getTeamId(), initializeProjectWorkflowStatusVo.getWorkflowStateGroup());
    }

    private void rearrangeOrder(String workspaceId, String teamId, ProjectWorkflowStateGroup workflowStateGroup) {
        log.info("Rearrange project workflow status order has started");
        List<ProjectWorkflowStatus> projectWorkflowStatuses = projectWorkflowStatusRetrieveService.retrieveAllFromSameStateGroup(workspaceId, teamId, workflowStateGroup);
        for (int i = 0; i < projectWorkflowStatuses.size(); i++) {
            ProjectWorkflowStatus projectWorkflowStatus = projectWorkflowStatuses.get(i);
            projectWorkflowStatus.setOrder(i);
            log.info("Rearranged project workflow status. teamWorkflowStatusId: {}, order: {}", projectWorkflowStatus.getTeamWorkflowStatusId(), i);
        }
        projectWorkflowStatusRepository.saveAll(projectWorkflowStatuses);
    }

    private void validateOrderedIdsMatchesStateGroup(List<ProjectWorkflowStatus> projectWorkflowStatuses, List<String> orderedTeamWorkflowStatusIds) {
        Set<String> existingIds = projectWorkflowStatuses.stream()
                .map(ProjectWorkflowStatus::getTeamWorkflowStatusId)
                .collect(Collectors.toSet());
        Set<String> submittedIds = new HashSet<>(orderedTeamWorkflowStatusIds);
        if (submittedIds.size() != orderedTeamWorkflowStatusIds.size() || !existingIds.equals(submittedIds)) {
            log.info("Submitted workflow status order does not match the state group. existingIds: {}, orderedTeamWorkflowStatusIds: {}", existingIds, orderedTeamWorkflowStatusIds);
            throw new BusinessException(REORDER_LIST_MISMATCH_MESSAGE_KEY);
        }
    }

    private void validateStateGroupHasMoreThanOneElement(String workspaceId, String teamId, ProjectWorkflowStateGroup workflowStateGroup) {
        long count = projectWorkflowStatusRetrieveService.projectWorkflowStatusStateGroupCount(workspaceId, teamId, workflowStateGroup);
        if (count <= 1) {
            throw new BusinessException(CANNOT_REMOVE_LAST_MESSAGE_KEY);
        }
    }

    private void validateStateGroupElementCount(String workspaceId, String teamId, ProjectWorkflowStateGroup workflowStateGroup) {
        long count = projectWorkflowStatusRetrieveService.projectWorkflowStatusStateGroupCount(workspaceId, teamId, workflowStateGroup);
        if (count > MAX_SAME_GROUP_STATUS_COUNT) {
            throw new BusinessException(MAX_COUNT_EXCEEDED_MESSAGE_KEY);
        }
    }
}

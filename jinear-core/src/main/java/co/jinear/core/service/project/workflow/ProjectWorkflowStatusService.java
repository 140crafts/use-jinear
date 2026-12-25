package co.jinear.core.service.project.workflow;

import co.jinear.core.converter.project.ProjectWorkflowStatusConverter;
import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.dto.project.workflow.ProjectWorkflowStatusDto;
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

    private static final String CANNOT_REMOVE_LAST_MESSAGE_KEY = "workspace.project.workflow-status.cannot-remove-last";
    private static final String MAX_COUNT_EXCEEDED_MESSAGE_KEY = "workspace.project.workflow-status.max-count-exceeded";
    private static final String REORDER_LIST_MISMATCH_MESSAGE_KEY = "workspace.project.workflow-status.reorder-list-mismatch";

    private final int MAX_SAME_GROUP_STATUS_COUNT = 100;

    private final ProjectWorkflowStatusRepository projectWorkflowStatusRepository;
    private final ProjectWorkflowStatusRetrieveService projectWorkflowStatusRetrieveService;
    private final ProjectWorkflowStatusLockService projectWorkflowStatusLockService;
    private final PassiveService passiveService;
    private final ProjectWorkflowStatusConverter projectWorkflowStatusConverter;

    public ProjectWorkflowStatusDto initializeProjectWorkflowStatus(InitializeProjectWorkflowStatusVo initializeProjectWorkflowStatusVo) {
        log.info("Initialize project workflow status has started. initializeProjectWorkflowStatusVo: {}", initializeProjectWorkflowStatusVo);
        validateStateGroupElementCount(initializeProjectWorkflowStatusVo.getWorkspaceId(), initializeProjectWorkflowStatusVo.getProjectId(), initializeProjectWorkflowStatusVo.getWorkflowStateGroup());
        projectWorkflowStatusLockService.lockProjectWorkflow(initializeProjectWorkflowStatusVo.getProjectId());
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
            projectWorkflowStatusLockService.unlockProjectWorkflow(initializeProjectWorkflowStatusVo.getProjectId());
        }
    }

    @Transactional
    public void removeProjectWorkflowStatus(String projectWorkflowStatusId, String performingAccountId) {
        log.info("Remove project workflow status has started. projectWorkflowStatusId: {}", projectWorkflowStatusId);
        ProjectWorkflowStatus projectWorkflowStatus = projectWorkflowStatusRetrieveService.retrieveEntity(projectWorkflowStatusId);
        //todo add validation for does any active task in this status?
        projectWorkflowStatusLockService.lockProjectWorkflow(projectWorkflowStatus.getProjectId());
        try {
            validateStateGroupHasMoreThanOneElement(projectWorkflowStatus.getWorkspaceId(), projectWorkflowStatus.getProjectId(), projectWorkflowStatus.getWorkflowStateGroup());
            String passiveId = passiveService.createUserActionPassive(performingAccountId);
            projectWorkflowStatus.setPassiveId(passiveId);
            projectWorkflowStatusRepository.save(projectWorkflowStatus);
            rearrangeOrder(projectWorkflowStatus.getWorkspaceId(), projectWorkflowStatus.getProjectId(), projectWorkflowStatus.getWorkflowStateGroup());
            log.info("Remove project workflow status has finished. projectWorkflowStatusId: {}, passiveId: {}", projectWorkflowStatusId, passiveId);
        } finally {
            projectWorkflowStatusLockService.unlockProjectWorkflow(projectWorkflowStatus.getProjectId());
        }
    }

    public void changeProjectWorkflowStatusOrder(String projectWorkflowStatusId, String replaceWithProjectWorkflowStatusId) {
        log.info("Replacing workflow status order. projectWorkflowStatusId: {}, replaceWithProjectWorkflowStatusId: {}", projectWorkflowStatusId, replaceWithProjectWorkflowStatusId);
        ProjectWorkflowStatus projectWorkflowStatus = projectWorkflowStatusRetrieveService.retrieveEntity(projectWorkflowStatusId);
        ProjectWorkflowStatus replaceWithProjectWorkflowStatus = projectWorkflowStatusRetrieveService.retrieveEntity(replaceWithProjectWorkflowStatusId);
        log.info("Current order: {} of projectWorkflowStatus: {}", projectWorkflowStatus.getOrder(), projectWorkflowStatus.getProjectWorkflowStatusId());
        log.info("Current order: {} of replaceWithProjectWorkflowStatus: {}", replaceWithProjectWorkflowStatus.getOrder(), replaceWithProjectWorkflowStatus.getProjectWorkflowStatusId());
        int order = projectWorkflowStatus.getOrder();
        projectWorkflowStatus.setOrder(replaceWithProjectWorkflowStatus.getOrder());
        replaceWithProjectWorkflowStatus.setOrder(order);
        projectWorkflowStatusRepository.save(projectWorkflowStatus);
        projectWorkflowStatusRepository.save(replaceWithProjectWorkflowStatus);
        log.info("Orders replaced.");
    }

    @Transactional
    public void reorderProjectWorkflowStatuses(String workspaceId, String projectId, ProjectWorkflowStateGroup workflowStateGroup, List<String> orderedProjectWorkflowStatusIds) {
        log.info("Reorder project workflow statuses has started. projectId: {}, workflowStateGroup: {}", projectId, workflowStateGroup);
        projectWorkflowStatusLockService.lockProjectWorkflow(projectId);
        try {
            List<ProjectWorkflowStatus> projectWorkflowStatuses = projectWorkflowStatusRetrieveService.retrieveAllFromSameStateGroup(workspaceId, projectId, workflowStateGroup);
            validateOrderedIdsMatchesStateGroup(projectWorkflowStatuses, orderedProjectWorkflowStatusIds);
            Map<String, ProjectWorkflowStatus> projectWorkflowStatusMap = projectWorkflowStatuses.stream()
                    .collect(Collectors.toMap(ProjectWorkflowStatus::getProjectWorkflowStatusId, Function.identity()));
            for (int i = 0; i < orderedProjectWorkflowStatusIds.size(); i++) {
                ProjectWorkflowStatus projectWorkflowStatus = projectWorkflowStatusMap.get(orderedProjectWorkflowStatusIds.get(i));
                projectWorkflowStatus.setOrder(i);
                log.info("Reordered project workflow status. projectWorkflowStatusId: {}, order: {}", projectWorkflowStatus.getProjectWorkflowStatusId(), i);
            }
            projectWorkflowStatusRepository.saveAll(projectWorkflowStatuses);
            log.info("Reorder project workflow statuses has finished.");
        } finally {
            projectWorkflowStatusLockService.unlockProjectWorkflow(projectId);
        }
    }

    public ProjectWorkflowStatusDto changeProjectWorkflowStatusName(String projectWorkflowStatusId, String newName) {
        log.info("Change project workflow status name has started. projectWorkflowStatusId: {}, newName: {}", projectWorkflowStatusId, newName);
        ProjectWorkflowStatus projectWorkflowStatus = projectWorkflowStatusRetrieveService.retrieveEntity(projectWorkflowStatusId);
        projectWorkflowStatus.setName(newName);
        projectWorkflowStatusRepository.save(projectWorkflowStatus);
        log.info("Change project workflow status name has ended");
        return projectWorkflowStatusConverter.map(projectWorkflowStatus);
    }

    public ProjectWorkflowStatusDto changeProjectWorkflowStatusIconAndIconColor(String projectWorkflowStatusId, AppIconEnumType icon, String iconColor) {
        log.info("Change project workflow status icon and icon color has started. projectWorkflowStatusId: {}, icon: {}, iconColor: {}", projectWorkflowStatusId, icon, iconColor);
        ProjectWorkflowStatus projectWorkflowStatus = projectWorkflowStatusRetrieveService.retrieveEntity(projectWorkflowStatusId);
        String iconColorOrNullWhenEmpty = StringUtils.defaultIfEmpty(iconColor, null);
        projectWorkflowStatus.setIcon(icon);
        projectWorkflowStatus.setIconColor(iconColorOrNullWhenEmpty);
        projectWorkflowStatusRepository.save(projectWorkflowStatus);
        log.info("Change project workflow status icon and icon color has ended");
        return projectWorkflowStatusConverter.map(projectWorkflowStatus);
    }

    private int getNextAvailableOrderNo(InitializeProjectWorkflowStatusVo initializeProjectWorkflowStatusVo) {
        return projectWorkflowStatusRetrieveService.retrieveNextAvailableOrderNo(initializeProjectWorkflowStatusVo.getProjectId(), initializeProjectWorkflowStatusVo.getWorkflowStateGroup());
    }

    private void rearrangeOrder(String workspaceId, String projectId, ProjectWorkflowStateGroup workflowStateGroup) {
        log.info("Rearrange project workflow status order has started");
        List<ProjectWorkflowStatus> projectWorkflowStatuses = projectWorkflowStatusRetrieveService.retrieveAllFromSameStateGroup(workspaceId, projectId, workflowStateGroup);
        for (int i = 0; i < projectWorkflowStatuses.size(); i++) {
            ProjectWorkflowStatus projectWorkflowStatus = projectWorkflowStatuses.get(i);
            projectWorkflowStatus.setOrder(i);
            log.info("Rearranged project workflow status. projectWorkflowStatusId: {}, order: {}", projectWorkflowStatus.getProjectWorkflowStatusId(), i);
        }
        projectWorkflowStatusRepository.saveAll(projectWorkflowStatuses);
    }

    private void validateOrderedIdsMatchesStateGroup(List<ProjectWorkflowStatus> projectWorkflowStatuses, List<String> orderedProjectWorkflowStatusIds) {
        Set<String> existingIds = projectWorkflowStatuses.stream()
                .map(ProjectWorkflowStatus::getProjectWorkflowStatusId)
                .collect(Collectors.toSet());
        Set<String> submittedIds = new HashSet<>(orderedProjectWorkflowStatusIds);
        if (submittedIds.size() != orderedProjectWorkflowStatusIds.size() || !existingIds.equals(submittedIds)) {
            log.info("Submitted workflow status order does not match the state group. existingIds: {}, orderedProjectWorkflowStatusIds: {}", existingIds, orderedProjectWorkflowStatusIds);
            throw new BusinessException(REORDER_LIST_MISMATCH_MESSAGE_KEY);
        }
    }

    private void validateStateGroupHasMoreThanOneElement(String workspaceId, String projectId, ProjectWorkflowStateGroup workflowStateGroup) {
        long count = projectWorkflowStatusRetrieveService.projectWorkflowStatusStateGroupCount(workspaceId, projectId, workflowStateGroup);
        if (count <= 1) {
            throw new BusinessException(CANNOT_REMOVE_LAST_MESSAGE_KEY);
        }
    }

    private void validateStateGroupElementCount(String workspaceId, String projectId, ProjectWorkflowStateGroup workflowStateGroup) {
        long count = projectWorkflowStatusRetrieveService.projectWorkflowStatusStateGroupCount(workspaceId, projectId, workflowStateGroup);
        if (count > MAX_SAME_GROUP_STATUS_COUNT) {
            throw new BusinessException(MAX_COUNT_EXCEEDED_MESSAGE_KEY);
        }
    }
}

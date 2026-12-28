package co.jinear.core.repository;

import co.jinear.core.model.dto.project.ProjectDto;
import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.entity.workspace.WorkspaceActivity;
import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import co.jinear.core.model.vo.workspace.WorkspaceActivitySearchVo;
import co.jinear.core.repository.criteriabuilder.WorkspaceActivityCriteriaBuilder;
import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Repository
@RequiredArgsConstructor
public class WorkspaceActivitySearchRepository {

    private final EntityManager entityManager;
    private final WorkspaceActivityCriteriaBuilder workspaceActivityCriteriaBuilder;

    public List<WorkspaceActivityType> searchDistinctTypes(WorkspaceActivitySearchVo workspaceActivitySearchVo) {
        CriteriaBuilder criteriaBuilder = entityManager.getCriteriaBuilder();
        CriteriaQuery<WorkspaceActivityType> criteriaQuery = criteriaBuilder.createQuery(WorkspaceActivityType.class);
        Root<WorkspaceActivity> root = criteriaQuery.from(WorkspaceActivity.class);
        Predicate searchPredicate = retrieveSearchPredicate(workspaceActivitySearchVo, criteriaBuilder, criteriaQuery, root);

        criteriaQuery.select(root.<WorkspaceActivityType>get("type"));
        criteriaQuery.distinct(true);
        criteriaQuery.where(searchPredicate);

        List<WorkspaceActivityType> typesWithNullForTypeFromALaterRelease = entityManager.createQuery(criteriaQuery).getResultList();
        return typesWithNullForTypeFromALaterRelease.stream()
                .filter(Objects::nonNull)
                .toList();
    }

    private Predicate retrieveSearchPredicate(WorkspaceActivitySearchVo workspaceActivitySearchVo, CriteriaBuilder criteriaBuilder, CriteriaQuery<?> criteriaQuery, Root<WorkspaceActivity> root) {
        List<Predicate> predicateList = new ArrayList<>();
        workspaceActivityCriteriaBuilder.addPassiveIdIsNull(criteriaBuilder, root, predicateList);
        workspaceActivityCriteriaBuilder.addWorkspaceId(workspaceActivitySearchVo.getWorkspaceId(), criteriaBuilder, root, predicateList);
        workspaceActivityCriteriaBuilder.addCreatedDateAfter(workspaceActivitySearchVo.getCreatedDateAfter(), criteriaBuilder, root, predicateList);
        workspaceActivityCriteriaBuilder.addPerformedBySessionIdIsNot(workspaceActivitySearchVo.getPerformedBySessionIdToLeaveOut(), criteriaBuilder, root, predicateList);
        Predicate visibleToAccountPredicate = retrieveVisibleToAccountPredicate(workspaceActivitySearchVo, criteriaBuilder, criteriaQuery, root);
        predicateList.add(visibleToAccountPredicate);
        return criteriaBuilder.and(predicateList.toArray(Predicate[]::new));
    }

    private Predicate retrieveVisibleToAccountPredicate(WorkspaceActivitySearchVo workspaceActivitySearchVo, CriteriaBuilder criteriaBuilder, CriteriaQuery<?> criteriaQuery, Root<WorkspaceActivity> root) {
        String accountId = workspaceActivitySearchVo.getAccountIdPerspective();
        Predicate performedByAccount = workspaceActivityCriteriaBuilder.getPerformedByPredicate(accountId, criteriaBuilder, root);
        Predicate aboutAccount = workspaceActivityCriteriaBuilder.getRelatedObjectIdPredicate(accountId, criteriaBuilder, root);
        Predicate ofMaterialReadableByAccount = retrieveActivityOfMaterialReadableByAccountPredicate(workspaceActivitySearchVo, criteriaBuilder, criteriaQuery, root);
        Predicate ofNotebookReadableByAccount = retrieveActivityOfNotebookReadableByAccountPredicate(workspaceActivitySearchVo, criteriaBuilder, criteriaQuery, root);
        Predicate ofProjectAccessibleByAccountWithoutTask = retrieveActivityOfProjectAccessibleByAccountWithoutTaskPredicate(workspaceActivitySearchVo, criteriaBuilder, root);
        Predicate ofTaskVisibleToAccount = retrieveActivityOfTaskVisibleToAccountPredicate(workspaceActivitySearchVo, criteriaBuilder, criteriaQuery, root);
        Predicate ofWholeWorkspace = retrieveActivityOfWholeWorkspacePredicate(criteriaBuilder, root);
        return criteriaBuilder.or(
                performedByAccount,
                aboutAccount,
                ofMaterialReadableByAccount,
                ofNotebookReadableByAccount,
                ofProjectAccessibleByAccountWithoutTask,
                ofTaskVisibleToAccount,
                ofWholeWorkspace);
    }

    private Predicate retrieveActivityOfMaterialReadableByAccountPredicate(WorkspaceActivitySearchVo workspaceActivitySearchVo, CriteriaBuilder criteriaBuilder, CriteriaQuery<?> criteriaQuery, Root<WorkspaceActivity> root) {
        if (workspaceActivitySearchVo.isAccountWorkspaceAdminOrOwner()) {
            return workspaceActivityCriteriaBuilder.getMaterialIdIsNotNullPredicate(criteriaBuilder, root);
        }
        return workspaceActivityCriteriaBuilder.getMaterialReadableByAccountPredicate(workspaceActivitySearchVo.getAccountIdPerspective(), criteriaBuilder, criteriaQuery, root);
    }

    private Predicate retrieveActivityOfNotebookReadableByAccountPredicate(WorkspaceActivitySearchVo workspaceActivitySearchVo, CriteriaBuilder criteriaBuilder, CriteriaQuery<?> criteriaQuery, Root<WorkspaceActivity> root) {
        if (workspaceActivitySearchVo.isAccountWorkspaceAdminOrOwner()) {
            return workspaceActivityCriteriaBuilder.getNotebookIdIsNotNullPredicate(criteriaBuilder, root);
        }
        return workspaceActivityCriteriaBuilder.getNotebookReadableByAccountPredicate(workspaceActivitySearchVo.getAccountIdPerspective(), criteriaBuilder, criteriaQuery, root);
    }

    private Predicate retrieveActivityOfProjectAccessibleByAccountWithoutTaskPredicate(WorkspaceActivitySearchVo workspaceActivitySearchVo, CriteriaBuilder criteriaBuilder, Root<WorkspaceActivity> root) {
        Predicate withoutTask = workspaceActivityCriteriaBuilder.getTaskIdIsNullPredicate(criteriaBuilder, root);
        Predicate ofProjectAccessibleByAccount = retrieveActivityOfProjectAccessibleByAccountPredicate(workspaceActivitySearchVo, criteriaBuilder, root);
        return criteriaBuilder.and(withoutTask, ofProjectAccessibleByAccount);
    }

    private Predicate retrieveActivityOfProjectAccessibleByAccountPredicate(WorkspaceActivitySearchVo workspaceActivitySearchVo, CriteriaBuilder criteriaBuilder, Root<WorkspaceActivity> root) {
        if (workspaceActivitySearchVo.isAccountWorkspaceAdminOrOwner()) {
            return workspaceActivityCriteriaBuilder.getProjectIdIsNotNullPredicate(criteriaBuilder, root);
        }
        List<String> projectIdsOfAccount = workspaceActivitySearchVo.getProjectMembershipsOfAccount().stream()
                .map(ProjectMemberDto::getProjectId)
                .toList();
        return workspaceActivityCriteriaBuilder.getProjectIdInListPredicate(projectIdsOfAccount, criteriaBuilder, root);
    }

    private Predicate retrieveActivityOfTaskVisibleToAccountPredicate(WorkspaceActivitySearchVo workspaceActivitySearchVo, CriteriaBuilder criteriaBuilder, CriteriaQuery<?> criteriaQuery, Root<WorkspaceActivity> root) {
        List<ProjectMemberDto> projectMembershipsOfAccount = workspaceActivitySearchVo.getProjectMembershipsOfAccount();
        List<String> projectIdsWhereAccountSeesEveryTask = projectMembershipsOfAccount.stream()
                .filter(this::seesEveryTaskOfProject)
                .map(ProjectMemberDto::getProjectId)
                .toList();
        List<String> projectIdsWhereAccountSeesOnlyOwnedOrAssignedTasks = projectMembershipsOfAccount.stream()
                .filter(this::seesOnlyOwnedOrAssignedTasksOfProject)
                .map(ProjectMemberDto::getProjectId)
                .toList();

        Predicate withTask = workspaceActivityCriteriaBuilder.getTaskIdIsNotNullPredicate(criteriaBuilder, root);
        Predicate ofProjectWhereAccountSeesEveryTask = workspaceActivityCriteriaBuilder.getProjectIdInListPredicate(projectIdsWhereAccountSeesEveryTask, criteriaBuilder, root);
        Predicate ofProjectWhereAccountSeesOnlyOwnedOrAssignedTasks = workspaceActivityCriteriaBuilder.getProjectIdInListPredicate(projectIdsWhereAccountSeesOnlyOwnedOrAssignedTasks, criteriaBuilder, root);
        Predicate ofTaskOwnedByOrAssignedToAccount = workspaceActivityCriteriaBuilder.getTaskOwnedByOrAssignedToAccountPredicate(workspaceActivitySearchVo.getAccountIdPerspective(), criteriaBuilder, criteriaQuery, root);
        Predicate ofOwnedOrAssignedTaskOfRestrictedProject = criteriaBuilder.and(ofProjectWhereAccountSeesOnlyOwnedOrAssignedTasks, ofTaskOwnedByOrAssignedToAccount);
        Predicate ofTaskVisibleByProjectRule = criteriaBuilder.or(ofProjectWhereAccountSeesEveryTask, ofOwnedOrAssignedTaskOfRestrictedProject);
        return criteriaBuilder.and(withTask, ofTaskVisibleByProjectRule);
    }

    private Predicate retrieveActivityOfWholeWorkspacePredicate(CriteriaBuilder criteriaBuilder, Root<WorkspaceActivity> root) {
        Predicate withoutProject = workspaceActivityCriteriaBuilder.getProjectIdIsNullPredicate(criteriaBuilder, root);
        Predicate typeInDomainsWithActivitiesOfWholeWorkspace = workspaceActivityCriteriaBuilder.getTypeInDomainsWithActivitiesOfWholeWorkspacePredicate(root);
        return criteriaBuilder.and(withoutProject, typeInDomainsWithActivitiesOfWholeWorkspace);
    }

    private boolean seesEveryTaskOfProject(ProjectMemberDto projectMemberDto) {
        ProjectDto projectDto = projectMemberDto.getProject();
        boolean taskVisibilityRestricted = ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS.equals(projectDto.getTaskVisibility());
        boolean projectAdmin = ProjectMemberRoleType.ADMIN.equals(projectMemberDto.getRole());
        return !taskVisibilityRestricted || projectAdmin;
    }

    private boolean seesOnlyOwnedOrAssignedTasksOfProject(ProjectMemberDto projectMemberDto) {
        return !seesEveryTaskOfProject(projectMemberDto);
    }
}

package co.jinear.core.repository.criteriabuilder;

import co.jinear.core.model.entity.BaseEntity;
import co.jinear.core.model.entity.material.Material;
import co.jinear.core.model.entity.material.MaterialAccess;
import co.jinear.core.model.entity.note.Notebook;
import co.jinear.core.model.entity.note.NotebookMember;
import co.jinear.core.model.entity.task.Task;
import co.jinear.core.model.entity.workspace.WorkspaceActivity;
import co.jinear.core.model.enumtype.material.MaterialAccessType;
import co.jinear.core.model.enumtype.notebook.NotebookVisibilityType;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityDomain;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import jakarta.persistence.criteria.AbstractQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Objects;

@Slf4j
@Component
public class WorkspaceActivityCriteriaBuilder {

    private static final List<WorkspaceActivityType> SHOWN_TYPES = List.of(
            WorkspaceActivityType.MEMBER_JOIN,
            WorkspaceActivityType.MEMBER_LEFT,
            WorkspaceActivityType.MEMBER_REMOVED,
            WorkspaceActivityType.MEMBER_REQUESTED_ACCESS,
            WorkspaceActivityType.TASK_INITIALIZED,
            WorkspaceActivityType.TASK_CLOSED,
            WorkspaceActivityType.EDIT_TASK_TITLE,
            WorkspaceActivityType.EDIT_TASK_DESC,
            WorkspaceActivityType.TASK_UPDATE_TOPIC,
            WorkspaceActivityType.TASK_UPDATE_WORKFLOW_STATUS,
            WorkspaceActivityType.TASK_CHANGE_ASSIGNEE,
            WorkspaceActivityType.TASK_CHANGE_ASSIGNED_DATE,
            WorkspaceActivityType.TASK_CHANGE_DUE_DATE,
            WorkspaceActivityType.TASK_CHANGE_COLLABORATOR_LIST,
            WorkspaceActivityType.TASK_NEW_COMMENT,
            WorkspaceActivityType.RELATION_INITIALIZED,
            WorkspaceActivityType.RELATION_REMOVED,
            WorkspaceActivityType.CHECKLIST_INITIALIZED,
            WorkspaceActivityType.CHECKLIST_REMOVED,
            WorkspaceActivityType.CHECKLIST_TITLE_CHANGED,
            WorkspaceActivityType.CHECKLIST_ITEM_CHECKED_STATUS_CHANGED,
            WorkspaceActivityType.CHECKLIST_ITEM_LABEL_CHANGED,
            WorkspaceActivityType.CHECKLIST_ITEM_REMOVED,
            WorkspaceActivityType.CHECKLIST_ITEM_INITIALIZED,
            WorkspaceActivityType.ATTACHMENT_ADDED,
            WorkspaceActivityType.ATTACHMENT_DELETED,
            WorkspaceActivityType.TASK_PROJECT_ASSIGNMENT_UPDATE,
            WorkspaceActivityType.TASK_MILESTONE_ASSIGNMENT_UPDATE,
            WorkspaceActivityType.TASK_BOARD_ENTRY_INIT,
            WorkspaceActivityType.TASK_BOARD_ENTRY_REMOVED,
            WorkspaceActivityType.TASK_BOARD_ENTRY_ORDER_CHANGE,
            WorkspaceActivityType.TASK_UPDATE_CUSTOM_FIELD
    );
    private static final List<WorkspaceActivityDomain> DOMAINS_WITH_ACTIVITIES_OF_WHOLE_WORKSPACE = List.of(
            WorkspaceActivityDomain.MEMBER,
            WorkspaceActivityDomain.TASK_CUSTOM_FIELD
    );
    private static final List<MaterialAccessType> MATERIAL_ACCESS_TYPES_READABLE_BY_EVERY_WORKSPACE_MEMBER = List.of(
            MaterialAccessType.WORKSPACE_MEMBERS,
            MaterialAccessType.ANYONE_WITH_LINK
    );

    public void addPassiveIdIsNull(CriteriaBuilder criteriaBuilder, Root<WorkspaceActivity> root, List<Predicate> predicateList) {
        Predicate predicate = criteriaBuilder.isNull(root.<String>get("passiveId"));
        predicateList.add(predicate);
    }

    public void addShownTypes(Root<WorkspaceActivity> root, List<Predicate> predicateList) {
        Predicate predicate = root.<WorkspaceActivityType>get("type").in(SHOWN_TYPES);
        predicateList.add(predicate);
    }

    public void addWorkspaceId(String workspaceId, CriteriaBuilder criteriaBuilder, Root<WorkspaceActivity> root, List<Predicate> predicateList) {
        if (Objects.nonNull(workspaceId)) {
            Predicate predicate = criteriaBuilder.equal(root.<String>get("workspaceId"), workspaceId);
            predicateList.add(predicate);
        }
    }

    public void addCreatedDateAfter(Date createdDateAfter, CriteriaBuilder criteriaBuilder, Root<WorkspaceActivity> root, List<Predicate> predicateList) {
        if (Objects.nonNull(createdDateAfter)) {
            Predicate predicate = criteriaBuilder.greaterThan(root.<Date>get(BaseEntity.Fields.createdDate), createdDateAfter);
            predicateList.add(predicate);
        }
    }

    public void addPerformedBySessionIdIsNot(String performedBySessionId, CriteriaBuilder criteriaBuilder, Root<WorkspaceActivity> root, List<Predicate> predicateList) {
        if (Objects.nonNull(performedBySessionId)) {
            Predicate withoutSession = criteriaBuilder.isNull(root.<String>get("performedBySessionId"));
            Predicate ofAnotherSession = criteriaBuilder.notEqual(root.<String>get("performedBySessionId"), performedBySessionId);
            Predicate predicate = criteriaBuilder.or(withoutSession, ofAnotherSession);
            predicateList.add(predicate);
        }
    }

    public void addTeamId(String teamId, CriteriaBuilder criteriaBuilder, Root<WorkspaceActivity> root, List<Predicate> predicateList) {
        if (Objects.nonNull(teamId)) {
            Predicate predicate = criteriaBuilder.equal(root.<String>get("teamId"), teamId);
            predicateList.add(predicate);
        }
    }

    public void addTeamIdList(List<String> teamIdList, CriteriaBuilder criteriaBuilder, Root<WorkspaceActivity> root, List<Predicate> predicateList) {
        if (Objects.nonNull(teamIdList) && !teamIdList.isEmpty()) {
            CriteriaBuilder.In<String> in = criteriaBuilder.in(root.get("teamId"));
            teamIdList.forEach(in::value);
            predicateList.add(in);
        }
    }

    public void addOwnerIdList(List<String> ownerIdList, CriteriaBuilder criteriaBuilder, Root<WorkspaceActivity> root, List<Predicate> predicateList) {
        if (Objects.nonNull(ownerIdList) && !ownerIdList.isEmpty()) {
            CriteriaBuilder.In<String> in = criteriaBuilder.in(root.get("relatedTask").get("ownerId"));
            ownerIdList.forEach(in::value);
            predicateList.add(in);
        }
    }

    public void addTaskIdList(List<String> taskIdList, CriteriaBuilder criteriaBuilder, Root<WorkspaceActivity> root, List<Predicate> predicateList) {
        if (Objects.nonNull(taskIdList) && !taskIdList.isEmpty()) {
            CriteriaBuilder.In<String> in = criteriaBuilder.in(root.get("taskId"));
            taskIdList.forEach(in::value);
            predicateList.add(in);
        }
    }

    public Predicate getOwnerIdInListPredicate(List<String> ownerIdList, CriteriaBuilder criteriaBuilder, Root<WorkspaceActivity> root) {
        if (Objects.nonNull(ownerIdList) && !ownerIdList.isEmpty()) {
            CriteriaBuilder.In<String> in = criteriaBuilder.in(root.get("relatedTask").get("ownerId"));
            ownerIdList.forEach(in::value);
            return in;
        }
        return null;
    }

    public void addAssignedToList(List<String> assignedToList, CriteriaBuilder criteriaBuilder, Root<WorkspaceActivity> root, List<Predicate> predicateList) {
        if (Objects.nonNull(assignedToList) && !assignedToList.isEmpty()) {
            CriteriaBuilder.In<String> in = criteriaBuilder.in(root.get("relatedTask").get("assignedTo"));
            assignedToList.forEach(in::value);
            predicateList.add(in);
        }
    }

    public Predicate getAssignedToInListPredicate(List<String> assignedToList, CriteriaBuilder criteriaBuilder, Root<WorkspaceActivity> root) {
        if (Objects.nonNull(assignedToList) && !assignedToList.isEmpty()) {
            CriteriaBuilder.In<String> in = criteriaBuilder.in(root.get("relatedTask").get("assignedTo"));
            assignedToList.forEach(in::value);
            return in;
        }
        return null;
    }

    public Predicate getPerformedByPredicate(String performedBy, CriteriaBuilder criteriaBuilder, Root<WorkspaceActivity> root) {
        return criteriaBuilder.equal(root.<String>get("performedBy"), performedBy);
    }

    public Predicate getRelatedObjectIdPredicate(String relatedObjectId, CriteriaBuilder criteriaBuilder, Root<WorkspaceActivity> root) {
        return criteriaBuilder.equal(root.<String>get("relatedObjectId"), relatedObjectId);
    }

    public Predicate getMaterialIdIsNotNullPredicate(CriteriaBuilder criteriaBuilder, Root<WorkspaceActivity> root) {
        return criteriaBuilder.isNotNull(root.<String>get("materialId"));
    }

    public Predicate getNotebookIdIsNotNullPredicate(CriteriaBuilder criteriaBuilder, Root<WorkspaceActivity> root) {
        return criteriaBuilder.isNotNull(root.<String>get("notebookId"));
    }

    public Predicate getTeamIdIsNullPredicate(CriteriaBuilder criteriaBuilder, Root<WorkspaceActivity> root) {
        return criteriaBuilder.isNull(root.<String>get("teamId"));
    }

    public Predicate getTeamIdIsNotNullPredicate(CriteriaBuilder criteriaBuilder, Root<WorkspaceActivity> root) {
        return criteriaBuilder.isNotNull(root.<String>get("teamId"));
    }

    public Predicate getTaskIdIsNullPredicate(CriteriaBuilder criteriaBuilder, Root<WorkspaceActivity> root) {
        return criteriaBuilder.isNull(root.<String>get("taskId"));
    }

    public Predicate getTaskIdIsNotNullPredicate(CriteriaBuilder criteriaBuilder, Root<WorkspaceActivity> root) {
        return criteriaBuilder.isNotNull(root.<String>get("taskId"));
    }

    public Predicate getTeamIdInListPredicate(List<String> teamIdList, CriteriaBuilder criteriaBuilder, Root<WorkspaceActivity> root) {
        if (teamIdList.isEmpty()) {
            return criteriaBuilder.disjunction();
        }
        return root.<String>get("teamId").in(teamIdList);
    }

    public Predicate getTypeInDomainsWithActivitiesOfWholeWorkspacePredicate(Root<WorkspaceActivity> root) {
        List<WorkspaceActivityType> typesOfWholeWorkspace = Arrays.stream(WorkspaceActivityType.values())
                .filter(this::isInDomainWithActivitiesOfWholeWorkspace)
                .toList();
        return root.<WorkspaceActivityType>get("type").in(typesOfWholeWorkspace);
    }

    public Predicate getMaterialReadableByAccountPredicate(String accountId, CriteriaBuilder criteriaBuilder, AbstractQuery<?> query, Root<WorkspaceActivity> root) {
        Subquery<String> materialSubquery = query.subquery(String.class);
        Root<Material> materialRoot = materialSubquery.from(Material.class);
        Predicate materialOfActivity = criteriaBuilder.equal(materialRoot.<String>get(Material.Fields.materialId), root.<String>get("materialId"));
        Predicate accountIsOwner = criteriaBuilder.equal(materialRoot.<String>get(Material.Fields.ownerId), accountId);
        Predicate readableByEveryWorkspaceMember = materialRoot.<MaterialAccessType>get(Material.Fields.materialAccessType).in(MATERIAL_ACCESS_TYPES_READABLE_BY_EVERY_WORKSPACE_MEMBER);
        Predicate accessTypeIsGrained = criteriaBuilder.equal(materialRoot.<MaterialAccessType>get(Material.Fields.materialAccessType), MaterialAccessType.GRAINED);
        Predicate accountHasMaterialAccess = getActiveMaterialAccessExistsPredicate(accountId, criteriaBuilder, materialSubquery, materialRoot);
        Predicate grainedAccessGivenToAccount = criteriaBuilder.and(accessTypeIsGrained, accountHasMaterialAccess);
        Predicate readableByAccount = criteriaBuilder.or(accountIsOwner, readableByEveryWorkspaceMember, grainedAccessGivenToAccount);
        materialSubquery.select(materialRoot.<String>get(Material.Fields.materialId));
        materialSubquery.where(materialOfActivity, readableByAccount);
        return criteriaBuilder.exists(materialSubquery);
    }

    public Predicate getNotebookReadableByAccountPredicate(String accountId, CriteriaBuilder criteriaBuilder, AbstractQuery<?> query, Root<WorkspaceActivity> root) {
        Subquery<String> notebookSubquery = query.subquery(String.class);
        Root<Notebook> notebookRoot = notebookSubquery.from(Notebook.class);
        Predicate notebookOfActivity = criteriaBuilder.equal(notebookRoot.<String>get(Notebook.Fields.notebookId), root.<String>get("notebookId"));
        Predicate accountIsOwner = criteriaBuilder.equal(notebookRoot.<String>get(Notebook.Fields.ownerId), accountId);
        Predicate publicWithinWorkspace = criteriaBuilder.equal(notebookRoot.<NotebookVisibilityType>get(Notebook.Fields.visibility), NotebookVisibilityType.PUBLIC_WITHIN_WORKSPACE);
        Predicate visibilityIsShared = criteriaBuilder.equal(notebookRoot.<NotebookVisibilityType>get(Notebook.Fields.visibility), NotebookVisibilityType.SHARED);
        Predicate accountIsNotebookMember = getActiveNotebookMemberExistsPredicate(accountId, criteriaBuilder, notebookSubquery, notebookRoot);
        Predicate sharedWithAccount = criteriaBuilder.and(visibilityIsShared, accountIsNotebookMember);
        Predicate readableByAccount = criteriaBuilder.or(accountIsOwner, publicWithinWorkspace, sharedWithAccount);
        notebookSubquery.select(notebookRoot.<String>get(Notebook.Fields.notebookId));
        notebookSubquery.where(notebookOfActivity, readableByAccount);
        return criteriaBuilder.exists(notebookSubquery);
    }

    public Predicate getTaskOwnedByOrAssignedToAccountPredicate(String accountId, CriteriaBuilder criteriaBuilder, AbstractQuery<?> query, Root<WorkspaceActivity> root) {
        Subquery<String> taskSubquery = query.subquery(String.class);
        Root<Task> taskRoot = taskSubquery.from(Task.class);
        Predicate taskOfActivity = criteriaBuilder.equal(taskRoot.<String>get("taskId"), root.<String>get("taskId"));
        Predicate accountIsOwner = criteriaBuilder.equal(taskRoot.<String>get("ownerId"), accountId);
        Predicate accountIsAssignee = criteriaBuilder.equal(taskRoot.<String>get("assignedTo"), accountId);
        Predicate ownedByOrAssignedToAccount = criteriaBuilder.or(accountIsOwner, accountIsAssignee);
        taskSubquery.select(taskRoot.<String>get("taskId"));
        taskSubquery.where(taskOfActivity, ownedByOrAssignedToAccount);
        return criteriaBuilder.exists(taskSubquery);
    }

    private Predicate getActiveMaterialAccessExistsPredicate(String accountId, CriteriaBuilder criteriaBuilder, Subquery<String> materialSubquery, Root<Material> materialRoot) {
        Subquery<String> materialAccessSubquery = materialSubquery.subquery(String.class);
        Root<MaterialAccess> materialAccessRoot = materialAccessSubquery.from(MaterialAccess.class);
        Predicate accessOfMaterial = criteriaBuilder.equal(materialAccessRoot.<String>get(MaterialAccess.Fields.materialId), materialRoot.<String>get(Material.Fields.materialId));
        Predicate accessOfAccount = criteriaBuilder.equal(materialAccessRoot.<String>get(MaterialAccess.Fields.accountId), accountId);
        Predicate accessIsActive = criteriaBuilder.isNull(materialAccessRoot.<String>get(BaseEntity.Fields.passiveId));
        materialAccessSubquery.select(materialAccessRoot.<String>get(MaterialAccess.Fields.materialAccessId));
        materialAccessSubquery.where(accessOfMaterial, accessOfAccount, accessIsActive);
        return criteriaBuilder.exists(materialAccessSubquery);
    }

    private Predicate getActiveNotebookMemberExistsPredicate(String accountId, CriteriaBuilder criteriaBuilder, Subquery<String> notebookSubquery, Root<Notebook> notebookRoot) {
        Subquery<String> notebookMemberSubquery = notebookSubquery.subquery(String.class);
        Root<NotebookMember> notebookMemberRoot = notebookMemberSubquery.from(NotebookMember.class);
        Predicate memberOfNotebook = criteriaBuilder.equal(notebookMemberRoot.<String>get("notebookId"), notebookRoot.<String>get(Notebook.Fields.notebookId));
        Predicate memberIsAccount = criteriaBuilder.equal(notebookMemberRoot.<String>get("accountId"), accountId);
        Predicate memberIsActive = criteriaBuilder.isNull(notebookMemberRoot.<String>get(BaseEntity.Fields.passiveId));
        notebookMemberSubquery.select(notebookMemberRoot.<String>get("notebookMemberId"));
        notebookMemberSubquery.where(memberOfNotebook, memberIsAccount, memberIsActive);
        return criteriaBuilder.exists(notebookMemberSubquery);
    }

    private boolean isInDomainWithActivitiesOfWholeWorkspace(WorkspaceActivityType type) {
        return DOMAINS_WITH_ACTIVITIES_OF_WHOLE_WORKSPACE.contains(type.getDomain());
    }
}

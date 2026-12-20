package co.jinear.core.repository.criteriabuilder;

import co.jinear.core.model.entity.workspace.WorkspaceActivity;
import co.jinear.core.model.enumtype.workspace.WorkspaceActivityType;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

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
}

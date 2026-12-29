package co.jinear.core.repository.criteriabuilder;

import co.jinear.core.exception.BusinessException;
import co.jinear.core.model.entity.task.Task;
import co.jinear.core.model.entity.task.TaskBoardEntry;
import co.jinear.core.model.entity.task.TaskCollaborator;
import co.jinear.core.model.entity.task.TaskCustomFieldValue;
import co.jinear.core.model.enumtype.project.ProjectWorkflowStateGroup;
import co.jinear.core.model.vo.task.TaskSearchFilterVo;
import co.jinear.core.model.vo.task.TaskTagVo;
import co.jinear.core.model.vo.task.customfield.TaskCustomFieldFilterVo;
import jakarta.persistence.criteria.AbstractQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Slf4j
@Component
public class TaskSearchCriteriaBuilder {

    public void addPassiveIdIsNull(CriteriaBuilder criteriaBuilder, Root<Task> root, List<Predicate> predicateList) {
        Predicate predicate = criteriaBuilder.isNull(root.<String>get("passiveId"));
        predicateList.add(predicate);
    }

    public void addWorkspaceId(String workspaceId, CriteriaBuilder criteriaBuilder, Root<Task> root, List<Predicate> predicateList) {
        if (Objects.nonNull(workspaceId)) {
            Predicate predicate = criteriaBuilder.equal(root.<String>get("workspaceId"), workspaceId);
            predicateList.add(predicate);
        }
    }

    public void addProjectId(String projectId, CriteriaBuilder criteriaBuilder, Root<Task> root, List<Predicate> predicateList) {
        if (Objects.nonNull(projectId)) {
            Predicate predicate = criteriaBuilder.equal(root.<String>get("projectId"), projectId);
            predicateList.add(predicate);
        }
    }

    public void addProjectIdList(List<String> projectIdList, CriteriaBuilder criteriaBuilder, Root<Task> root, List<Predicate> predicateList) {
        if (Objects.nonNull(projectIdList) && !projectIdList.isEmpty()) {
            CriteriaBuilder.In<String> in = criteriaBuilder.in(root.get("projectId"));
            projectIdList.forEach(in::value);
            predicateList.add(in);
        }
    }

    public void addProjectIdNotInList(List<String> projectIdList, CriteriaBuilder criteriaBuilder, Root<Task> root, List<Predicate> predicateList) {
        if (Objects.nonNull(projectIdList) && !projectIdList.isEmpty()) {
            CriteriaBuilder.In<String> in = criteriaBuilder.in(root.get("projectId"));
            projectIdList.forEach(in::value);
            Predicate notIn = criteriaBuilder.not(in);
            predicateList.add(notIn);
        }
    }

    public void addTaskTagList(List<TaskTagVo> taskTags, CriteriaBuilder criteriaBuilder, Root<Task> root, List<Predicate> predicateList) {
        if (Objects.nonNull(taskTags)) {
            Predicate[] taskTagPredicates = taskTags.stream()
                    .map(taskTag -> getTaskTagPredicate(taskTag, criteriaBuilder, root))
                    .toArray(Predicate[]::new);
            Predicate predicate = criteriaBuilder.or(taskTagPredicates);
            predicateList.add(predicate);
        }
    }

    private Predicate getTaskTagPredicate(TaskTagVo taskTag, CriteriaBuilder criteriaBuilder, Root<Task> root) {
        Predicate projectIdPredicate = criteriaBuilder.equal(root.<String>get("projectId"), taskTag.getProjectId());
        Predicate projectTagNoPredicate = criteriaBuilder.equal(root.<Integer>get("projectTagNo"), taskTag.getProjectTagNo());
        return criteriaBuilder.and(projectIdPredicate, projectTagNoPredicate);
    }

    public void addTopicIdList(List<String> topicIdList, CriteriaBuilder criteriaBuilder, Root<Task> root, List<Predicate> predicateList) {
        if (Objects.nonNull(topicIdList) && !topicIdList.isEmpty()) {
            CriteriaBuilder.In<String> in = criteriaBuilder.in(root.get("topicId"));
            topicIdList.forEach(in::value);
            predicateList.add(in);
        }
    }

    public void addOwnerIdList(List<String> ownerIdList, CriteriaBuilder criteriaBuilder, Root<Task> root, List<Predicate> predicateList) {
        if (Objects.nonNull(ownerIdList) && !ownerIdList.isEmpty()) {
            CriteriaBuilder.In<String> in = criteriaBuilder.in(root.get("ownerId"));
            ownerIdList.forEach(in::value);
            predicateList.add(in);
        }
    }

    public Predicate getOwnerIdInListPredicate(List<String> ownerIdList, CriteriaBuilder criteriaBuilder, Root<Task> root) {
        if (Objects.nonNull(ownerIdList) && !ownerIdList.isEmpty()) {
            CriteriaBuilder.In<String> in = criteriaBuilder.in(root.get("ownerId"));
            ownerIdList.forEach(in::value);
            return in;
        }
        return null;
    }

    public void addWorkflowStatusIdList(List<String> workflowStatusIdList, CriteriaBuilder criteriaBuilder, Root<Task> root, List<Predicate> predicateList) {
        if (Objects.nonNull(workflowStatusIdList) && !workflowStatusIdList.isEmpty()) {
            CriteriaBuilder.In<String> in = criteriaBuilder.in(root.get("workflowStatusId"));
            workflowStatusIdList.forEach(in::value);
            predicateList.add(in);
        }
    }

    public void addWorkflowStateGroupList(List<ProjectWorkflowStateGroup> workflowStateGroups, CriteriaBuilder criteriaBuilder, Root<Task> root, List<Predicate> predicateList) {
        if (Objects.nonNull(workflowStateGroups) && !workflowStateGroups.isEmpty()) {
            CriteriaBuilder.In<String> in = criteriaBuilder.in(root.get("workflowStatus").get("workflowStateGroup").as(String.class));
            workflowStateGroups.forEach(projectWorkflowStateGroup -> in.value(projectWorkflowStateGroup.toString()));
            predicateList.add(in);
        }
    }

    public void addAssignedToList(List<String> assignedToList, CriteriaBuilder criteriaBuilder, Root<Task> root, List<Predicate> predicateList) {
        if (Objects.nonNull(assignedToList) && !assignedToList.isEmpty()) {
            CriteriaBuilder.In<String> in = criteriaBuilder.in(root.get("assignedTo"));
            assignedToList.forEach(in::value);
            predicateList.add(in);
        }
    }

    public Predicate getAssignedToInListPredicate(List<String> assignedToList, CriteriaBuilder criteriaBuilder, Root<Task> root) {
        if (Objects.nonNull(assignedToList) && !assignedToList.isEmpty()) {
            CriteriaBuilder.In<String> in = criteriaBuilder.in(root.get("assignedTo"));
            assignedToList.forEach(in::value);
            return in;
        }
        return null;
    }

    public void addCollaboratorIdList(List<String> collaboratorIdList, CriteriaBuilder criteriaBuilder, AbstractQuery<?> abstractQuery, Root<Task> root, List<Predicate> predicateList) {
        if (Objects.nonNull(collaboratorIdList) && !collaboratorIdList.isEmpty()) {
            collaboratorIdList.stream()
                    .distinct()
                    .forEach(collaboratorId -> predicateList.add(getCollaboratorExistsPredicate(collaboratorId, criteriaBuilder, abstractQuery, root)));
        }
    }

    private Predicate getCollaboratorExistsPredicate(String collaboratorId, CriteriaBuilder criteriaBuilder, AbstractQuery<?> abstractQuery, Root<Task> root) {
        Subquery<String> subquery = abstractQuery.subquery(String.class);
        Root<TaskCollaborator> collaboratorRoot = subquery.from(TaskCollaborator.class);
        subquery.select(collaboratorRoot.get("taskCollaboratorId"))
                .where(
                        criteriaBuilder.equal(collaboratorRoot.get("taskId"), root.get("taskId")),
                        criteriaBuilder.equal(collaboratorRoot.get("accountId"), collaboratorId),
                        criteriaBuilder.isNull(collaboratorRoot.get("passiveId"))
                );
        return criteriaBuilder.exists(subquery);
    }

    public void addCustomFieldFilters(List<TaskCustomFieldFilterVo> customFieldFilters, CriteriaBuilder criteriaBuilder, AbstractQuery<?> abstractQuery, Root<Task> root, List<Predicate> predicateList) {
        if (Objects.nonNull(customFieldFilters)) {
            customFieldFilters.stream()
                    .map(customFieldFilter -> getCustomFieldFilterPredicate(customFieldFilter, criteriaBuilder, abstractQuery, root))
                    .forEach(predicateList::add);
        }
    }

    private Predicate getCustomFieldFilterPredicate(TaskCustomFieldFilterVo customFieldFilter, CriteriaBuilder criteriaBuilder, AbstractQuery<?> abstractQuery, Root<Task> root) {
        Subquery<String> subquery = abstractQuery.subquery(String.class);
        Root<TaskCustomFieldValue> valueRoot = subquery.from(TaskCustomFieldValue.class);
        List<Predicate> valuePredicateList = new ArrayList<>();
        valuePredicateList.add(criteriaBuilder.equal(valueRoot.get("taskId"), root.get("taskId")));
        valuePredicateList.add(criteriaBuilder.equal(valueRoot.get("taskCustomFieldId"), customFieldFilter.getTaskCustomFieldId()));
        valuePredicateList.add(criteriaBuilder.isNull(valueRoot.get("passiveId")));
        addCustomFieldValueInList("optionId", customFieldFilter.getOptionIds(), valueRoot, valuePredicateList);
        addCustomFieldValueInList("accountId", customFieldFilter.getAccountIds(), valueRoot, valuePredicateList);
        addCustomFieldValueBetween("numberValue", customFieldFilter.getNumberFrom(), customFieldFilter.getNumberTo(), criteriaBuilder, valueRoot, valuePredicateList);
        addCustomFieldValueBetween("dateValue", customFieldFilter.getDateFrom(), customFieldFilter.getDateTo(), criteriaBuilder, valueRoot, valuePredicateList);
        Boolean booleanValue = customFieldFilter.getBooleanValue();
        if (Objects.nonNull(booleanValue)) {
            valuePredicateList.add(criteriaBuilder.isTrue(valueRoot.get("booleanValue")));
        }
        subquery.select(valueRoot.get("taskCustomFieldValueId"))
                .where(valuePredicateList.toArray(Predicate[]::new));
        Predicate matchingValueExists = criteriaBuilder.exists(subquery);
        // A task that never had a value counts as not checked.
        return Boolean.FALSE.equals(booleanValue) ? criteriaBuilder.not(matchingValueExists) : matchingValueExists;
    }

    private void addCustomFieldValueInList(String valueAttribute, List<String> values, Root<TaskCustomFieldValue> valueRoot, List<Predicate> valuePredicateList) {
        if (Objects.nonNull(values) && !values.isEmpty()) {
            Predicate valueInList = valueRoot.get(valueAttribute).in(values);
            valuePredicateList.add(valueInList);
        }
    }

    private <T extends Comparable<? super T>> void addCustomFieldValueBetween(String valueAttribute, T from, T to, CriteriaBuilder criteriaBuilder, Root<TaskCustomFieldValue> valueRoot, List<Predicate> valuePredicateList) {
        if (Objects.nonNull(from)) {
            Predicate valueAtOrAfterFrom = criteriaBuilder.greaterThanOrEqualTo(valueRoot.<T>get(valueAttribute), from);
            valuePredicateList.add(valueAtOrAfterFrom);
        }
        if (Objects.nonNull(to)) {
            Predicate valueAtOrBeforeTo = criteriaBuilder.lessThanOrEqualTo(valueRoot.<T>get(valueAttribute), to);
            valuePredicateList.add(valueAtOrBeforeTo);
        }
    }

    public void addDatePredicates(ZonedDateTime start, ZonedDateTime end, CriteriaBuilder criteriaBuilder, Root<Task> root, List<Predicate> predicateList) {
        if (Objects.nonNull(start) && Objects.nonNull(end)) {
            addIntersectingTasksPredicates(start, end, criteriaBuilder, root, predicateList);
        } else if (Objects.nonNull(start)) {
            Predicate assignedDateOrDueDateAfterPredicate = getAssignedDateOrDueDateAfterPredicate(start, criteriaBuilder, root);
            Optional.ofNullable(assignedDateOrDueDateAfterPredicate)
                    .ifPresent(predicateList::add);
        } else if (Objects.nonNull(end)) {
            Predicate assignedDateOrDueDateBeforePredicate = getAssignedDateOrDueDateBeforePredicate(end, criteriaBuilder, root);
            Optional.ofNullable(assignedDateOrDueDateBeforePredicate)
                    .ifPresent(predicateList::add);
        }
    }

    public Join<Task, TaskBoardEntry> addTaskBoardIdList(List<String> taskBoardIds, Root<Task> root, List<Predicate> predicateList) {
        if (Objects.nonNull(taskBoardIds) && !taskBoardIds.isEmpty()) {
            Join<Task, TaskBoardEntry> boardEntryJoin = root.join("taskBoardEntries");
            predicateList.add(boardEntryJoin.get("taskBoardId").in(taskBoardIds));
            return boardEntryJoin;
        }
        return null;
    }

    public void addOrderByTaskBoardEntryOrder(CriteriaBuilder criteriaBuilder, CriteriaQuery<?> taskCriteriaQuery, Join<Task, TaskBoardEntry> boardEntryJoin, TaskSearchFilterVo taskSearchFilterVo) {
        if (Objects.isNull(taskSearchFilterVo.getTaskboardIds()) || taskSearchFilterVo.getTaskboardIds().size() != 1) {
            log.error("Order by task board entry order can be only used with single task board");
            throw new BusinessException();
        }
        // The multiselect is handled in the repository for the tuple query
        taskCriteriaQuery.orderBy(criteriaBuilder.asc(boardEntryJoin.get("order")));
    }

    private void addIntersectingTasksPredicates(ZonedDateTime start, ZonedDateTime end, CriteriaBuilder criteriaBuilder, Root<Task> root, List<Predicate> predicateList) {
        if (Objects.nonNull(start) && Objects.nonNull(end)) {
            Predicate assignedDateBetweenPredicate = getAssignedDateBetweenPredicate(start, end, criteriaBuilder, root);
            Predicate dueDateBetweenPredicate = getDueDateBetweenPredicate(start, end, criteriaBuilder, root);
            Predicate tasksStartedBeforeAndEndedAfterPredicate = getTasksStartedBeforeAndEndedAfterPredicates(start, end, criteriaBuilder, root);
            Predicate predicate = criteriaBuilder.or(assignedDateBetweenPredicate, dueDateBetweenPredicate, tasksStartedBeforeAndEndedAfterPredicate);
            predicateList.add(predicate);
        }
    }

    private Predicate getAssignedDateBetweenPredicate(ZonedDateTime start, ZonedDateTime end, CriteriaBuilder criteriaBuilder, Root<Task> root) {
        if (Objects.nonNull(start) && Objects.nonNull(end)) {
            return criteriaBuilder.between(root.<ZonedDateTime>get("assignedDate"), start, end);
        }
        return null;
    }

    private Predicate getDueDateBetweenPredicate(ZonedDateTime start, ZonedDateTime end, CriteriaBuilder criteriaBuilder, Root<Task> root) {
        if (Objects.nonNull(start) && Objects.nonNull(end)) {
            return criteriaBuilder.between(root.<ZonedDateTime>get("dueDate"), start, end);
        }
        return null;
    }

    private Predicate getAssignedDateBeforePredicate(ZonedDateTime start, CriteriaBuilder criteriaBuilder, Root<Task> root) {
        if (Objects.nonNull(start)) {
            return criteriaBuilder.lessThanOrEqualTo(root.<ZonedDateTime>get("assignedDate"), start);
        }
        return null;
    }

    private Predicate getDueDateAfterPredicate(ZonedDateTime end, CriteriaBuilder criteriaBuilder, Root<Task> root) {
        if (Objects.nonNull(end)) {
            return criteriaBuilder.greaterThanOrEqualTo(root.<ZonedDateTime>get("dueDate"), end);
        }
        return null;
    }

    private Predicate getTasksStartedBeforeAndEndedAfterPredicates(ZonedDateTime start, ZonedDateTime end, CriteriaBuilder criteriaBuilder, Root<Task> root) {
        return criteriaBuilder.and(
                getAssignedDateBeforePredicate(start, criteriaBuilder, root),
                getDueDateAfterPredicate(end, criteriaBuilder, root)
        );
    }

    private Predicate getAssignedDateOrDueDateAfterPredicate(ZonedDateTime start, CriteriaBuilder criteriaBuilder, Root<Task> root) {
        if (Objects.nonNull(start)) {
            Predicate assignedDateAfter = criteriaBuilder.greaterThanOrEqualTo(root.<ZonedDateTime>get("assignedDate"), start);
            Predicate dueDateAfter = criteriaBuilder.greaterThanOrEqualTo(root.<ZonedDateTime>get("dueDate"), start);
            return criteriaBuilder.or(
                    assignedDateAfter,
                    dueDateAfter
            );
        }
        return null;
    }

    private Predicate getAssignedDateOrDueDateBeforePredicate(ZonedDateTime end, CriteriaBuilder criteriaBuilder, Root<Task> root) {
        if (Objects.nonNull(end)) {
            Predicate assignedDateBefore = criteriaBuilder.lessThanOrEqualTo(root.<ZonedDateTime>get("assignedDate"), end);
            Predicate dueDateBefore = criteriaBuilder.lessThanOrEqualTo(root.<ZonedDateTime>get("dueDate"), end);
            return criteriaBuilder.or(
                    assignedDateBefore,
                    dueDateBefore
            );
        }
        return null;
    }
}

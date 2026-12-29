package co.jinear.core.repository;

import co.jinear.core.model.dto.project.member.ProjectMemberDto;
import co.jinear.core.model.entity.task.Task;
import co.jinear.core.model.entity.task.TaskBoardEntry;
import co.jinear.core.model.enumtype.FilterSort;
import co.jinear.core.model.enumtype.project.ProjectMemberRoleType;
import co.jinear.core.model.enumtype.project.ProjectTaskVisibilityType;
import co.jinear.core.model.vo.task.TaskSearchFilterVo;
import co.jinear.core.repository.criteriabuilder.TaskSearchCriteriaBuilder;
import com.google.common.collect.Lists;
import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;
import org.springframework.util.Assert;
import org.springframework.util.CollectionUtils;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import static co.jinear.core.model.enumtype.project.ProjectMemberRoleType.ADMIN;

@Repository
@RequiredArgsConstructor
public class TaskSearchRepository {

    private final EntityManager entityManager;
    private final TaskSearchCriteriaBuilder taskSearchCriteriaBuilder;

    public Page<Task> filterBy(TaskSearchFilterVo taskSearchFilterVo) {
        CriteriaBuilder criteriaBuilder = entityManager.getCriteriaBuilder();
        CriteriaQuery<Task> taskCriteriaQuery = criteriaBuilder.createQuery(Task.class);
        Root<Task> taskRoot = taskCriteriaQuery.from(Task.class);

        Predicate searchPredicate = createSearchPredicate(taskSearchFilterVo, criteriaBuilder, taskCriteriaQuery, taskRoot);

        CriteriaQuery<Long> countQuery = criteriaBuilder.createQuery(Long.class);
        Root<Task> countRoot = countQuery.from(Task.class);
        countQuery.select(criteriaBuilder.countDistinct(countRoot));

        Predicate countPredicate = createSearchPredicate(taskSearchFilterVo, criteriaBuilder, countQuery, countRoot);

        return executeAndRetrievePageableResults(
                criteriaBuilder,
                taskCriteriaQuery,
                countQuery,
                taskRoot,
                searchPredicate,
                countPredicate,
                taskSearchFilterVo,
                PageRequest.of(taskSearchFilterVo.getPage(), taskSearchFilterVo.getSize()));
    }

    private Predicate createSearchPredicate(TaskSearchFilterVo taskSearchFilterVo, CriteriaBuilder criteriaBuilder, AbstractQuery<?> abstractQuery, Root<Task> taskRoot) {
        Predicate predicateForAllProjectMembers = retrieveFilterPredicateListForProjectsWithTaskVisibilityVisibleToAllProjectMembers(taskSearchFilterVo, criteriaBuilder, abstractQuery, taskRoot);
        Predicate predicateForOwnerAssigneeAndAdmins = retrieveFilterPredicateListForProjectsWithTaskVisibilityOwnerAssigneeAndAdmins(taskSearchFilterVo, criteriaBuilder, abstractQuery, taskRoot);

        if (Objects.nonNull(predicateForAllProjectMembers) && Objects.nonNull(predicateForOwnerAssigneeAndAdmins)) {
            return criteriaBuilder.or(predicateForAllProjectMembers, predicateForOwnerAssigneeAndAdmins);
        } else if (Objects.nonNull(predicateForAllProjectMembers)) {
            return predicateForAllProjectMembers;
        } else {
            return predicateForOwnerAssigneeAndAdmins;
        }
    }

    private Predicate retrieveFilterPredicateListForProjectsWithTaskVisibilityVisibleToAllProjectMembers(TaskSearchFilterVo taskSearchFilterVo, CriteriaBuilder criteriaBuilder, AbstractQuery<?> abstractQuery, Root<Task> taskRoot) {
        List<Predicate> predicateList = Lists.newArrayList();
        Map<ProjectTaskVisibilityType, List<ProjectMemberDto>> projectMemberMap = taskSearchFilterVo.getProjectMemberMap();
        List<ProjectMemberDto> projectMemberDtos = projectMemberMap.get(ProjectTaskVisibilityType.VISIBLE_TO_ALL_PROJECT_MEMBERS);
        if (Objects.nonNull(projectMemberDtos)) {
            List<String> projectIdList = projectMemberDtos.stream().map(ProjectMemberDto::getProjectId).toList();
            taskSearchCriteriaBuilder.addPassiveIdIsNull(criteriaBuilder, taskRoot, predicateList);
            taskSearchCriteriaBuilder.addWorkspaceId(taskSearchFilterVo.getWorkspaceId(), criteriaBuilder, taskRoot, predicateList);
            taskSearchCriteriaBuilder.addProjectIdList(projectIdList, criteriaBuilder, taskRoot, predicateList);
            taskSearchCriteriaBuilder.addProjectIdNotInList(taskSearchFilterVo.getExcludingProjectIdList(), criteriaBuilder, taskRoot, predicateList);
            taskSearchCriteriaBuilder.addTaskTagList(taskSearchFilterVo.getTaskTags(), criteriaBuilder, taskRoot, predicateList);
            taskSearchCriteriaBuilder.addTopicIdList(taskSearchFilterVo.getTopicIds(), criteriaBuilder, taskRoot, predicateList);
            taskSearchCriteriaBuilder.addOwnerIdList(taskSearchFilterVo.getOwnerIds(), criteriaBuilder, taskRoot, predicateList);
            taskSearchCriteriaBuilder.addAssignedToList(taskSearchFilterVo.getAssigneeIds(), criteriaBuilder, taskRoot, predicateList);
            taskSearchCriteriaBuilder.addCollaboratorIdList(taskSearchFilterVo.getCollaboratorIds(), criteriaBuilder, abstractQuery, taskRoot, predicateList);
            taskSearchCriteriaBuilder.addWorkflowStatusIdList(taskSearchFilterVo.getWorkflowStatusIdList(), criteriaBuilder, taskRoot, predicateList);
            taskSearchCriteriaBuilder.addWorkflowStateGroupList(taskSearchFilterVo.getWorkflowStateGroups(), criteriaBuilder, taskRoot, predicateList);
            taskSearchCriteriaBuilder.addDatePredicates(taskSearchFilterVo.getTimespanStart(), taskSearchFilterVo.getTimespanEnd(), criteriaBuilder, taskRoot, predicateList);
            taskSearchCriteriaBuilder.addCustomFieldFilters(taskSearchFilterVo.getCustomFieldFilters(), criteriaBuilder, abstractQuery, taskRoot, predicateList);
            addTaskBoardIdListWithJoin(taskSearchFilterVo.getTaskboardIds(), taskRoot, predicateList);
            return criteriaBuilder.and(predicateList.toArray(Predicate[]::new));
        }
        return null;
    }

    private Predicate retrieveFilterPredicateListForProjectsWithTaskVisibilityOwnerAssigneeAndAdmins(TaskSearchFilterVo taskSearchFilterVo, CriteriaBuilder criteriaBuilder, AbstractQuery<?> abstractQuery, Root<Task> taskRoot) {
        List<Predicate> mainPredicateList = Lists.newArrayList();

        Map<ProjectTaskVisibilityType, List<ProjectMemberDto>> projectMemberMap = taskSearchFilterVo.getProjectMemberMap();
        List<ProjectMemberDto> projectMemberDtos = projectMemberMap.get(ProjectTaskVisibilityType.OWNER_ASSIGNEE_AND_ADMINS);
        if (Objects.nonNull(projectMemberDtos)) {
            projectMemberDtos.forEach(projectMemberDto -> {
                List<Predicate> projectPredicateList = Lists.newArrayList();
                String accountId = projectMemberDto.getAccountId();
                ProjectMemberRoleType memberRole = projectMemberDto.getRole();
                String projectId = projectMemberDto.getProjectId();

                List<String> ownerIds = taskSearchFilterVo.getOwnerIds();
                List<String> assigneeIds = taskSearchFilterVo.getAssigneeIds();
                if (!ADMIN.equals(memberRole)) {
                    if (Objects.nonNull(ownerIds) && Objects.nonNull(assigneeIds) && !ownerIds.isEmpty() && !assigneeIds.isEmpty()) {
                        //user trying to filter tasks owned AND assigned to him/her-self
                        ownerIds = List.of(accountId);
                        assigneeIds = List.of(accountId);
                        Predicate ownerIdPredicate = taskSearchCriteriaBuilder.getOwnerIdInListPredicate(ownerIds, criteriaBuilder, taskRoot);
                        Predicate assigneeIdPredicate = taskSearchCriteriaBuilder.getAssignedToInListPredicate(assigneeIds, criteriaBuilder, taskRoot);
                        Predicate ownerAndAssigneePredicate = criteriaBuilder.and(ownerIdPredicate, assigneeIdPredicate);
                        projectPredicateList.add(ownerAndAssigneePredicate);
                    } else if (Objects.nonNull(ownerIds) && !ownerIds.isEmpty()) {
                        //user trying to filter tasks owned by him/her-self
                        ownerIds = List.of(accountId);
                        Predicate ownerIdPredicate = taskSearchCriteriaBuilder.getOwnerIdInListPredicate(ownerIds, criteriaBuilder, taskRoot);
                        projectPredicateList.add(ownerIdPredicate);
                    } else if (Objects.nonNull(assigneeIds) && !assigneeIds.isEmpty()) {
                        //user trying to filter tasks assigned to him/her-self
                        assigneeIds = List.of(accountId);
                        Predicate assigneeIdPredicate = taskSearchCriteriaBuilder.getAssignedToInListPredicate(assigneeIds, criteriaBuilder, taskRoot);
                        projectPredicateList.add(assigneeIdPredicate);
                    } else {
                        //user trying to filter tasks owned OR assigned to him/her-self
                        ownerIds = List.of(accountId);
                        assigneeIds = List.of(accountId);
                        Predicate ownerIdPredicate = taskSearchCriteriaBuilder.getOwnerIdInListPredicate(ownerIds, criteriaBuilder, taskRoot);
                        Predicate assigneeIdPredicate = taskSearchCriteriaBuilder.getAssignedToInListPredicate(assigneeIds, criteriaBuilder, taskRoot);
                        Predicate ownerOrAssigneePredicate = criteriaBuilder.or(ownerIdPredicate, assigneeIdPredicate);
                        projectPredicateList.add(ownerOrAssigneePredicate);
                    }
                } else {
                    //if admin add whatever requested
                    taskSearchCriteriaBuilder.addOwnerIdList(ownerIds, criteriaBuilder, taskRoot, projectPredicateList);
                    taskSearchCriteriaBuilder.addAssignedToList(assigneeIds, criteriaBuilder, taskRoot, projectPredicateList);
                }

                taskSearchCriteriaBuilder.addPassiveIdIsNull(criteriaBuilder, taskRoot, projectPredicateList);
                taskSearchCriteriaBuilder.addWorkspaceId(taskSearchFilterVo.getWorkspaceId(), criteriaBuilder, taskRoot, projectPredicateList);
                taskSearchCriteriaBuilder.addProjectIdList(List.of(projectId), criteriaBuilder, taskRoot, projectPredicateList);
                taskSearchCriteriaBuilder.addProjectIdNotInList(taskSearchFilterVo.getExcludingProjectIdList(), criteriaBuilder, taskRoot, projectPredicateList);
                taskSearchCriteriaBuilder.addTaskTagList(taskSearchFilterVo.getTaskTags(), criteriaBuilder, taskRoot, projectPredicateList);
                taskSearchCriteriaBuilder.addTopicIdList(taskSearchFilterVo.getTopicIds(), criteriaBuilder, taskRoot, projectPredicateList);
                taskSearchCriteriaBuilder.addCollaboratorIdList(taskSearchFilterVo.getCollaboratorIds(), criteriaBuilder, abstractQuery, taskRoot, projectPredicateList);
                taskSearchCriteriaBuilder.addWorkflowStatusIdList(taskSearchFilterVo.getWorkflowStatusIdList(), criteriaBuilder, taskRoot, projectPredicateList);
                taskSearchCriteriaBuilder.addWorkflowStateGroupList(taskSearchFilterVo.getWorkflowStateGroups(), criteriaBuilder, taskRoot, projectPredicateList);
                taskSearchCriteriaBuilder.addDatePredicates(taskSearchFilterVo.getTimespanStart(), taskSearchFilterVo.getTimespanEnd(), criteriaBuilder, taskRoot, projectPredicateList);
                taskSearchCriteriaBuilder.addCustomFieldFilters(taskSearchFilterVo.getCustomFieldFilters(), criteriaBuilder, abstractQuery, taskRoot, projectPredicateList);
                addTaskBoardIdListWithJoin(taskSearchFilterVo.getTaskboardIds(), taskRoot, projectPredicateList);
                Predicate projectPredicate = criteriaBuilder.and(projectPredicateList.toArray(Predicate[]::new));
                mainPredicateList.add(projectPredicate);
            });
            return criteriaBuilder.or(mainPredicateList.toArray(Predicate[]::new));
        }
        return null;
    }

    private void addTaskBoardIdListWithJoin(List<String> taskBoardIds, Root<Task> root, List<Predicate> predicateList) {
        if (Objects.nonNull(taskBoardIds) && !taskBoardIds.isEmpty()) {
            Join<Task, TaskBoardEntry> boardEntryJoin = root.join("taskBoardEntries");
            predicateList.add(boardEntryJoin.get("taskBoardId").in(taskBoardIds));
        }
    }

    @SuppressWarnings("java:S107")
    private Page<Task> executeAndRetrievePageableResults(CriteriaBuilder criteriaBuilder,
                                                         CriteriaQuery<Task> taskCriteriaQuery,
                                                         CriteriaQuery<Long> countQuery,
                                                         Root<Task> taskRoot,
                                                         Predicate searchPredicate,
                                                         Predicate countPredicate,
                                                         TaskSearchFilterVo taskSearchFilterVo,
                                                         Pageable pageable) {
        List<Task> result;
        if (FilterSort.TASK_BOARD_ORDER.equals(taskSearchFilterVo.getSort())) {
            // Create a new query for the tuple result to be type-safe
            CriteriaQuery<Object[]> tupleQuery = criteriaBuilder.createQuery(Object[].class);
            Root<Task> tupleRoot = tupleQuery.from(Task.class);

            // Re-create the predicate for the new root and set distinct
            Predicate tupleSearchPredicate = createSearchPredicate(taskSearchFilterVo, criteriaBuilder, tupleQuery, tupleRoot);
            Assert.notNull(tupleSearchPredicate, "Search predicate cannot be null for tuple query");
            tupleQuery.where(tupleSearchPredicate).distinct(true);

            // This join is implicitly created inside createSearchPredicate, but we need a reference to it for ordering.
            // A more robust way is to ensure the join is made on the specific taskboard.
            Join<Task, TaskBoardEntry> boardEntryJoin = tupleRoot.join("taskBoardEntries");
            boardEntryJoin.on(boardEntryJoin.get("taskBoardId").in(taskSearchFilterVo.getTaskboardIds()));

            // Set the multiselect and order
            tupleQuery.multiselect(tupleRoot, boardEntryJoin.get("order"));
            taskSearchCriteriaBuilder.addOrderByTaskBoardEntryOrder(criteriaBuilder, tupleQuery, boardEntryJoin, taskSearchFilterVo);

            List<Object[]> tuples = entityManager.createQuery(tupleQuery)
                    .setFirstResult((int) pageable.getOffset())
                    .setMaxResults(pageable.getPageSize())
                    .getResultList();
            result = tuples.stream().map(tuple -> (Task) tuple[0]).toList();
        } else {
            Assert.notNull(searchPredicate, "Search predicate cannot be null");
            taskCriteriaQuery.where(searchPredicate).distinct(true);
            setOrder(criteriaBuilder, taskCriteriaQuery, taskRoot, null, taskSearchFilterVo);
            result = entityManager.createQuery(taskCriteriaQuery)
                    .setFirstResult((int) pageable.getOffset())
                    .setMaxResults(pageable.getPageSize())
                    .getResultList();
        }


        countQuery.where(countPredicate);
        Long count = entityManager.createQuery(countQuery).getSingleResult();

        return new PageImpl<>(result, pageable, count);
    }

    private void setOrder(CriteriaBuilder criteriaBuilder, CriteriaQuery<Task> taskCriteriaQuery, Root<Task> taskRoot, Join<Task, TaskBoardEntry> boardEntryJoin, TaskSearchFilterVo taskSearchFilterVo) {
        FilterSort filterSort = taskSearchFilterVo.getSort();
        if (FilterSort.IDATE_ASC.equals(filterSort)) {
            taskCriteriaQuery.orderBy(criteriaBuilder.asc(taskRoot.get("createdDate")));
        } else if (FilterSort.IDATE_DESC.equals(filterSort)) {
            taskCriteriaQuery.orderBy(criteriaBuilder.desc(taskRoot.get("createdDate")));
        } else if (FilterSort.ASSIGNED_DATE_DESC.equals(filterSort)) {
            taskCriteriaQuery.orderBy(criteriaBuilder.desc(taskRoot.get("assignedDate")));
        } else if (FilterSort.ASSIGNED_DATE_ASC.equals(filterSort)) {
            taskCriteriaQuery.orderBy(criteriaBuilder.asc(taskRoot.get("assignedDate")));
        } else if (FilterSort.TASK_BOARD_ORDER.equals(filterSort) && !CollectionUtils.isEmpty(taskSearchFilterVo.getTaskboardIds())) {
            taskSearchCriteriaBuilder.addOrderByTaskBoardEntryOrder(criteriaBuilder, taskCriteriaQuery, boardEntryJoin, taskSearchFilterVo);
        }
    }
}

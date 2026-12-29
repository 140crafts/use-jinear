import {queryStateArrayParser, queryStateIsoDateParser, useQueryState} from "@/hooks/useQueryState";
import type {TaskQuickFilterCriteriaDto, TaskQuickFilterCriteriaRequest} from "@/model/be/jinear-core";
import {useTypedSelector} from "@/store";
import {selectCurrentAccountId} from "@/store/slice/accountSlice";
import {useCustomFieldFiltersOfFilterBar} from "../customFieldFilter/useCustomFieldFiltersOfFilterBar";
import {useQuickFilterSelection} from "./useQuickFilterSelection";
import {useQuickFiltersOfProject} from "./useQuickFiltersOfProject";

export interface AccountCriteriaThatFollowTheUser {
    owners: boolean;
    assignees: boolean;
    collaborators: boolean;
    taskCustomFieldIds: string[];
}

export const retrieveAccountCriteriaThatFollowTheUser = (criteria: TaskQuickFilterCriteriaDto): AccountCriteriaThatFollowTheUser => ({
    owners: criteria.ownersIncludeCurrentAccount,
    assignees: criteria.assigneesIncludeCurrentAccount,
    collaborators: criteria.collaboratorsIncludeCurrentAccount,
    taskCustomFieldIds: criteria.customFieldFilters
        .filter((customFieldFilter) => customFieldFilter.accountsIncludeCurrentAccount)
        .map((customFieldFilter) => customFieldFilter.taskCustomFieldId)
});

export const useCriteriaOfSelectedFilters = () => {
    const currentAccountId = useTypedSelector(selectCurrentAccountId);
    const {quickFilters} = useQuickFiltersOfProject();
    const {isSelected} = useQuickFilterSelection();
    const {customFieldFilters} = useCustomFieldFiltersOfFilterBar();
    const topicIds = useQueryState<string[]>("topicIds", queryStateArrayParser);
    const ownerIds = useQueryState<string[]>("ownerIds", queryStateArrayParser) ?? [];
    const assigneeIds = useQueryState<string[]>("assigneeIds", queryStateArrayParser) ?? [];
    const collaboratorIds = useQueryState<string[]>("collaboratorIds", queryStateArrayParser) ?? [];
    const workflowStatusIds = useQueryState<string[]>("workflowStatusIdList", queryStateArrayParser);
    const timespanStart = useQueryState<Date>("timespanStart", queryStateIsoDateParser);
    const timespanEnd = useQueryState<Date>("timespanEnd", queryStateIsoDateParser);

    const isCurrentAccount = (accountId: string) => accountId == currentAccountId;

    const accountIdsOfCustomFieldFilters = customFieldFilters.flatMap((customFieldFilter) => customFieldFilter.accountIds ?? []);
    const includesCurrentAccount = [...ownerIds, ...assigneeIds, ...collaboratorIds, ...accountIdsOfCustomFieldFilters].some(isCurrentAccount);

    const accountCriteriaThatIncludeCurrentAccount: AccountCriteriaThatFollowTheUser = {
        owners: ownerIds.some(isCurrentAccount),
        assignees: assigneeIds.some(isCurrentAccount),
        collaborators: collaboratorIds.some(isCurrentAccount),
        taskCustomFieldIds: customFieldFilters
            .filter((customFieldFilter) => customFieldFilter.accountIds?.some(isCurrentAccount))
            .map((customFieldFilter) => customFieldFilter.taskCustomFieldId)
    };

    // "This Week" and "Active" must stay relative in the saved filter, not become the dates and the statuses of today.
    const selectedDefaultCriteria = quickFilters
        .filter((quickFilter) => quickFilter.quickFilterType != "USER_DEFINED")
        .map((quickFilter) => quickFilter.criteria)
        .filter(isSelected);
    const relativeTimespan = selectedDefaultCriteria.find((criteria) => criteria.relativeTimespan)?.relativeTimespan;
    const workflowStateGroups = selectedDefaultCriteria.find((criteria) => criteria.workflowStateGroups.length != 0)?.workflowStateGroups;

    const splitCurrentAccount = (accountIds: string[], followsTheUser: boolean) => {
        const includesTheUser = followsTheUser && accountIds.some(isCurrentAccount);
        return {accountIds: includesTheUser ? accountIds.filter((accountId) => !isCurrentAccount(accountId)) : accountIds, includesTheUser};
    };

    const retrieveCriteriaOfSelectedFilters = (accountCriteriaThatFollowTheUser?: AccountCriteriaThatFollowTheUser): TaskQuickFilterCriteriaRequest => {
        const owners = splitCurrentAccount(ownerIds, accountCriteriaThatFollowTheUser?.owners ?? false);
        const assignees = splitCurrentAccount(assigneeIds, accountCriteriaThatFollowTheUser?.assignees ?? false);
        const collaborators = splitCurrentAccount(collaboratorIds, accountCriteriaThatFollowTheUser?.collaborators ?? false);
        return {
            topicIds,
            ownerIds: owners.accountIds,
            ownersIncludeCurrentAccount: owners.includesTheUser,
            assigneeIds: assignees.accountIds,
            assigneesIncludeCurrentAccount: assignees.includesTheUser,
            collaboratorIds: collaborators.accountIds,
            collaboratorsIncludeCurrentAccount: collaborators.includesTheUser,
            workflowStatusIds: workflowStateGroups ? undefined : workflowStatusIds,
            workflowStateGroups,
            relativeTimespan,
            timespanStart: relativeTimespan ? undefined : timespanStart,
            timespanEnd: relativeTimespan ? undefined : timespanEnd,
            customFieldFilters: customFieldFilters.map((customFieldFilter) => {
                const followsTheUser = accountCriteriaThatFollowTheUser?.taskCustomFieldIds.includes(customFieldFilter.taskCustomFieldId) ?? false;
                const {accountIds, includesTheUser} = splitCurrentAccount(customFieldFilter.accountIds ?? [], followsTheUser);
                return {...customFieldFilter, accountIds, accountsIncludeCurrentAccount: includesTheUser};
            })
        };
    };

    return {includesCurrentAccount, accountCriteriaThatIncludeCurrentAccount, retrieveCriteriaOfSelectedFilters};
};

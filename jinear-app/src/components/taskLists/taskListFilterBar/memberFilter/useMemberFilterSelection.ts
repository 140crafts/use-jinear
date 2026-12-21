import {
    queryStateAnyToStringConverter,
    queryStateArrayParser,
    useQueryState,
    useSetQueryState
} from "@/hooks/useQueryState";
import type {AccountDto} from "@/model/be/jinear-core";
import {useRetrieveTeamMembersQuery} from "@/store/api/teamMemberApi";
import {useRetrieveWorkspaceMembersQuery} from "@/store/api/workspaceMemberApi";
import {popTeamMemberPickerModal, popWorkspaceMemberPickerModal} from "@/store/slice/modalSlice";
import {useAppDispatch} from "@/store";
import {useListsTasksOfMultipleTeams, useTeam, useWorkspace} from "../context/TaskListFilterBarContext";

export type MemberFilterQueryStateKey = "assigneeIds" | "collaboratorIds" | "ownerIds";

export const useMemberFilterSelection = (queryStateKey: MemberFilterQueryStateKey) => {
    const dispatch = useAppDispatch();
    const team = useTeam();
    const workspace = useWorkspace();
    const picksFromWorkspaceMembers = useListsTasksOfMultipleTeams();
    const setQueryState = useSetQueryState();
    const selectedAccountIds = useQueryState<string[]>(queryStateKey, queryStateArrayParser);
    const isEmpty = selectedAccountIds == null || selectedAccountIds.length == 0;

    const {data: teamMemberListResponse} = useRetrieveTeamMembersQuery(
        {teamId: team?.teamId || ""},
        {skip: team == null || picksFromWorkspaceMembers}
    );
    const {data: workspaceMemberListResponse} = useRetrieveWorkspaceMembersQuery(
        {workspaceId: workspace?.workspaceId || ""},
        {skip: workspace == null || !picksFromWorkspaceMembers}
    );

    const isSelected = (member: { accountId: string }) =>
        selectedAccountIds != null && selectedAccountIds.indexOf(member.accountId) != -1;
    const selectedTeamMembers = teamMemberListResponse?.data.content.filter(isSelected) || [];
    const selectedWorkspaceMembers = workspaceMemberListResponse?.data.content.filter(isSelected) || [];
    const selectedAccounts: AccountDto[] = picksFromWorkspaceMembers ?
        selectedWorkspaceMembers.map((member) => member.account) :
        selectedTeamMembers.map((member) => member.account);
    const selectedAccountCount = selectedAccountIds?.length || 0;

    const setSelectedAccountIds = (pickedMembers: { accountId: string }[]) => {
        setQueryState(queryStateKey, queryStateAnyToStringConverter(pickedMembers.map((member) => member.accountId)));
    };

    const popPicker = () => {
        if (picksFromWorkspaceMembers) {
            dispatch(popWorkspaceMemberPickerModal({
                visible: true,
                workspaceId: workspace?.workspaceId,
                multiple: true,
                initialSelectionOnMultiple: selectedWorkspaceMembers,
                onPick: setSelectedAccountIds
            }));
            return;
        }
        dispatch(popTeamMemberPickerModal({
            visible: true,
            teamId: team?.teamId,
            multiple: true,
            initialSelectionOnMultiple: selectedTeamMembers,
            onPick: setSelectedAccountIds
        }));
    };

    return {isEmpty, selectedAccounts, selectedAccountCount, popPicker};
};

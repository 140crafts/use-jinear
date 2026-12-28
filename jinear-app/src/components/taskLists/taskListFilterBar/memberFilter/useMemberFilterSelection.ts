import {
    queryStateAnyToStringConverter,
    queryStateArrayParser,
    useQueryState,
    useSetQueryState
} from "@/hooks/useQueryState";
import type {AccountDto} from "@/model/be/jinear-core";
import {useRetrieveProjectMembersQuery} from "@/store/api/projectMemberApi";
import {useRetrieveWorkspaceMembersQuery} from "@/store/api/workspaceMemberApi";
import {popProjectMemberPickerModal, popWorkspaceMemberPickerModal} from "@/store/slice/modalSlice";
import {useAppDispatch} from "@/store";
import {useListsTasksOfMultipleProjects, useProject, useWorkspace} from "../context/TaskListFilterBarContext";

export type MemberFilterQueryStateKey = "assigneeIds" | "collaboratorIds" | "ownerIds";

export const useMemberFilterSelection = (queryStateKey: MemberFilterQueryStateKey) => {
    const dispatch = useAppDispatch();
    const project = useProject();
    const workspace = useWorkspace();
    const picksFromWorkspaceMembers = useListsTasksOfMultipleProjects();
    const setQueryState = useSetQueryState();
    const selectedAccountIds = useQueryState<string[]>(queryStateKey, queryStateArrayParser);
    const isEmpty = selectedAccountIds == null || selectedAccountIds.length == 0;

    const {data: projectMemberListResponse} = useRetrieveProjectMembersQuery(
        {projectId: project?.projectId || ""},
        {skip: project == null || picksFromWorkspaceMembers}
    );
    const {data: workspaceMemberListResponse} = useRetrieveWorkspaceMembersQuery(
        {workspaceId: workspace?.workspaceId || ""},
        {skip: workspace == null || !picksFromWorkspaceMembers}
    );

    const isSelected = (member: { accountId: string }) =>
        selectedAccountIds != null && selectedAccountIds.indexOf(member.accountId) != -1;
    const selectedProjectMembers = projectMemberListResponse?.data.content.filter(isSelected) || [];
    const selectedWorkspaceMembers = workspaceMemberListResponse?.data.content.filter(isSelected) || [];
    const selectedAccounts: AccountDto[] = picksFromWorkspaceMembers ?
        selectedWorkspaceMembers.map((member) => member.account) :
        selectedProjectMembers.map((member) => member.account);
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
        dispatch(popProjectMemberPickerModal({
            visible: true,
            projectId: project?.projectId,
            multiple: true,
            initialSelectionOnMultiple: selectedProjectMembers,
            onPick: setSelectedAccountIds
        }));
    };

    return {isEmpty, selectedAccounts, selectedAccountCount, popPicker};
};

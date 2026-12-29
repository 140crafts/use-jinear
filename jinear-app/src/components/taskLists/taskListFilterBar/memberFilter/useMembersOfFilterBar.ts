import type {AccountDto} from "@/model/be/jinear-core";
import {useAppDispatch} from "@/store";
import {useRetrieveProjectMembersQuery} from "@/store/api/projectMemberApi";
import {useRetrieveWorkspaceMembersQuery} from "@/store/api/workspaceMemberApi";
import {popProjectMemberPickerModal, popWorkspaceMemberPickerModal} from "@/store/slice/modalSlice";
import {useListsTasksOfMultipleProjects, useProject, useWorkspace} from "../context/TaskListFilterBarContext";

interface MemberPickerArguments {
    title?: string;
    selectedAccountIds: string[];
    onAccountIdsPick: (accountIds: string[]) => void;
}

export const useMembersOfFilterBar = () => {
    const dispatch = useAppDispatch();
    const project = useProject();
    const workspace = useWorkspace();
    const picksFromWorkspaceMembers = useListsTasksOfMultipleProjects();

    const {data: projectMemberListResponse} = useRetrieveProjectMembersQuery(
        {projectId: project?.projectId || ""},
        {skip: project == null || picksFromWorkspaceMembers}
    );
    const {data: workspaceMemberListResponse} = useRetrieveWorkspaceMembersQuery(
        {workspaceId: workspace?.workspaceId || ""},
        {skip: workspace == null || !picksFromWorkspaceMembers}
    );

    const retrieveSelectedProjectMembers = (selectedAccountIds: string[]) =>
        projectMemberListResponse?.data.content.filter((member) => selectedAccountIds.includes(member.accountId)) ?? [];

    const retrieveSelectedWorkspaceMembers = (selectedAccountIds: string[]) =>
        workspaceMemberListResponse?.data.content.filter((member) => selectedAccountIds.includes(member.accountId)) ?? [];

    const retrieveSelectedAccounts = (selectedAccountIds: string[]): AccountDto[] => picksFromWorkspaceMembers ?
        retrieveSelectedWorkspaceMembers(selectedAccountIds).map((member) => member.account) :
        retrieveSelectedProjectMembers(selectedAccountIds).map((member) => member.account);

    const popMemberPicker = ({title, selectedAccountIds, onAccountIdsPick}: MemberPickerArguments) => {
        const onPick = (pickedMembers: { accountId: string }[]) => {
            onAccountIdsPick(pickedMembers.map((member) => member.accountId));
        };
        if (picksFromWorkspaceMembers) {
            dispatch(popWorkspaceMemberPickerModal({
                visible: true,
                workspaceId: workspace?.workspaceId,
                multiple: true,
                initialSelectionOnMultiple: retrieveSelectedWorkspaceMembers(selectedAccountIds),
                onPick
            }));
            return;
        }
        dispatch(popProjectMemberPickerModal({
            visible: true,
            title,
            projectId: project?.projectId,
            multiple: true,
            initialSelectionOnMultiple: retrieveSelectedProjectMembers(selectedAccountIds),
            onPick
        }));
    };

    return {retrieveSelectedAccounts, popMemberPicker};
};

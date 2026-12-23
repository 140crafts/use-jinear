import {useMemo} from "react";
import type {MentionCandidate} from "@/components/tiptap/mention/MentionCandidate";
import {useAllTeamMembers} from "@/hooks/useAllTeamMembers";
import {useAllWorkspaceMembers} from "@/hooks/useAllWorkspaceMembers";
import type {TeamMemberDto} from "@/model/be/jinear-core";
import {useTypedSelector} from "@/store";
import {selectCurrentAccountId} from "@/store/slice/accountSlice";
import {useTask} from "./context/TaskDetailContext";

const canSeeTask = ({accountId, role, team}: TeamMemberDto, ownerId: string, assignedTo?: string | null) =>
    team.taskVisibility != "OWNER_ASSIGNEE_AND_ADMINS" || role == "ADMIN" || accountId == ownerId || accountId == assignedTo;

const byAccessThenUsername = (first: MentionCandidate, second: MentionCandidate) =>
    Number(second.hasAccess) - Number(first.hasAccess) || first.username.localeCompare(second.username);

export const useMentionCandidatesOfTask = (): MentionCandidate[] | undefined => {
    const {workspaceId, teamId, ownerId, assignedTo} = useTask();
    const currentAccountId = useTypedSelector(selectCurrentAccountId);
    const workspaceMembers = useAllWorkspaceMembers(workspaceId);
    const teamMembers = useAllTeamMembers(teamId);

    return useMemo(() => {
        if (!workspaceMembers || !teamMembers) {
            return undefined;
        }
        const accountIdsWithAccess = new Set(
            teamMembers
                .filter((teamMember) => canSeeTask(teamMember, ownerId, assignedTo))
                .map(({accountId}) => accountId)
        );
        return workspaceMembers
            .filter(({accountId}) => accountId != currentAccountId)
            .flatMap(({accountId, account}) => account?.username ? [{
                accountId,
                username: account.username,
                profilePicture: account.profilePicture,
                hasAccess: accountIdsWithAccess.has(accountId)
            }] : [])
            .sort(byAccessThenUsername);
    }, [workspaceMembers, teamMembers, ownerId, assignedTo, currentAccountId]);
};

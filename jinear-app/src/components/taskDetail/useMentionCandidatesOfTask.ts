import {useMemo} from "react";
import {buildMentionCandidates} from "@/components/tiptap/mention/buildMentionCandidates";
import type {MentionCandidate} from "@/components/tiptap/mention/MentionCandidate";
import {useAllTeamMembers} from "@/hooks/useAllTeamMembers";
import {useAllWorkspaceMembers} from "@/hooks/useAllWorkspaceMembers";
import type {TeamMemberDto} from "@/model/be/jinear-core";
import {useTypedSelector} from "@/store";
import {selectCurrentAccountId} from "@/store/slice/accountSlice";
import {useTask} from "./context/TaskDetailContext";

const canSeeTask = ({accountId, role, team}: TeamMemberDto, ownerId: string, assignedTo?: string | null) =>
    team.taskVisibility != "OWNER_ASSIGNEE_AND_ADMINS" || role == "ADMIN" || accountId == ownerId || accountId == assignedTo;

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
        return buildMentionCandidates(workspaceMembers, currentAccountId, ({accountId}) => accountIdsWithAccess.has(accountId));
    }, [workspaceMembers, teamMembers, ownerId, assignedTo, currentAccountId]);
};

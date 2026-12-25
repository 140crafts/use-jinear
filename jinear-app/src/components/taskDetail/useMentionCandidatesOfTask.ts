import {useMemo} from "react";
import {buildMentionCandidates} from "@/components/tiptap/mention/buildMentionCandidates";
import type {MentionCandidate} from "@/components/tiptap/mention/MentionCandidate";
import {useAllProjectMembers} from "@/hooks/useAllProjectMembers";
import {useAllWorkspaceMembers} from "@/hooks/useAllWorkspaceMembers";
import type {ProjectMemberDto} from "@/model/be/jinear-core";
import {useTypedSelector} from "@/store";
import {selectCurrentAccountId} from "@/store/slice/accountSlice";
import {useTask} from "./context/TaskDetailContext";

const canSeeTask = ({accountId, role, project}: ProjectMemberDto, ownerId: string, assignedTo?: string | null) =>
    project.taskVisibility != "OWNER_ASSIGNEE_AND_ADMINS" || role == "ADMIN" || accountId == ownerId || accountId == assignedTo;

export const useMentionCandidatesOfTask = (): MentionCandidate[] | undefined => {
    const {workspaceId, projectId, ownerId, assignedTo} = useTask();
    const currentAccountId = useTypedSelector(selectCurrentAccountId);
    const workspaceMembers = useAllWorkspaceMembers(workspaceId);
    const projectMembers = useAllProjectMembers(projectId);

    return useMemo(() => {
        if (!workspaceMembers || !projectMembers) {
            return undefined;
        }
        const accountIdsWithAccess = new Set(
            projectMembers
                .filter((projectMember) => canSeeTask(projectMember, ownerId, assignedTo))
                .map(({accountId}) => accountId)
        );
        return buildMentionCandidates(workspaceMembers, currentAccountId, ({accountId}) => accountIdsWithAccess.has(accountId));
    }, [workspaceMembers, projectMembers, ownerId, assignedTo, currentAccountId]);
};

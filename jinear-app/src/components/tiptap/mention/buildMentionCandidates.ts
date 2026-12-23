import type {WorkspaceMemberDto} from "@/model/be/jinear-core";
import type {MentionCandidate} from "./MentionCandidate";

const byAccessThenUsername = (first: MentionCandidate, second: MentionCandidate) =>
    Number(second.hasAccess) - Number(first.hasAccess) || first.username.localeCompare(second.username);

export const buildMentionCandidates = (
    workspaceMembers: WorkspaceMemberDto[],
    currentAccountId: string | null | undefined,
    hasAccess: (workspaceMember: WorkspaceMemberDto) => boolean
): MentionCandidate[] =>
    workspaceMembers
        .filter(({accountId}) => accountId != currentAccountId)
        .flatMap((workspaceMember) => {
            const {accountId, account} = workspaceMember;
            return account?.username ? [{
                accountId,
                username: account.username,
                profilePicture: account.profilePicture,
                hasAccess: hasAccess(workspaceMember)
            }] : [];
        })
        .sort(byAccessThenUsername);

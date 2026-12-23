import type {Editor} from "@tiptap/core";
import {useEffect} from "react";
import {useWorkspaceIdOfUrlOrOfPreferredWorkspace} from "@/hooks/useWorkspaceIdOfUrlOrOfPreferredWorkspace";
import {useRetrieveWorkspaceMembersQuery} from "@/store/api/workspaceMemberApi";
import {showCurrentUsernamesInMentions} from "./Mention";

export const useCurrentUsernamesInMentions = (editor: Editor | null) => {
    const workspaceId = useWorkspaceIdOfUrlOrOfPreferredWorkspace() ?? "";
    const {currentData: workspaceMembersResponse} = useRetrieveWorkspaceMembersQuery({workspaceId}, {skip: !workspaceId});

    useEffect(() => {
        const workspaceMembers = workspaceMembersResponse?.data?.content;
        if (!editor || !workspaceMembers) {
            return;
        }
        const currentUsernamesByAccountId = Object.fromEntries(
            workspaceMembers.map(({accountId, account}) => [accountId, account?.username])
        );
        showCurrentUsernamesInMentions(editor, currentUsernamesByAccountId);
    }, [editor, workspaceMembersResponse]);
};

import type {Editor} from "@tiptap/core";
import {useEffect} from "react";
import {useAllWorkspaceMembers} from "@/hooks/useAllWorkspaceMembers";
import {useWorkspaceIdOfUrlOrOfPreferredWorkspace} from "@/hooks/useWorkspaceIdOfUrlOrOfPreferredWorkspace";
import {showCurrentUsernamesInMentions} from "./Mention";

export const useCurrentUsernamesInMentions = (editor: Editor | null) => {
    const workspaceId = useWorkspaceIdOfUrlOrOfPreferredWorkspace();
    const workspaceMembers = useAllWorkspaceMembers(workspaceId);

    useEffect(() => {
        if (!editor || !workspaceMembers) {
            return;
        }
        const currentUsernamesByAccountId = Object.fromEntries(
            workspaceMembers.map(({accountId, account}) => [accountId, account?.username])
        );
        showCurrentUsernamesInMentions(editor, currentUsernamesByAccountId);
    }, [editor, workspaceMembers]);
};

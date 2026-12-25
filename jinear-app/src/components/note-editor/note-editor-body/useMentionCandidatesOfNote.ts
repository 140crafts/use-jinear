import {useMemo} from "react";
import {useNoteEditorContext} from "@/components/note-editor/note-editor-context";
import {buildMentionCandidates} from "@/components/tiptap/mention/buildMentionCandidates";
import type {MentionCandidate} from "@/components/tiptap/mention/MentionCandidate";
import {useAllNotebookMembers} from "@/hooks/useAllNotebookMembers";
import {useAllWorkspaceMembers} from "@/hooks/useAllWorkspaceMembers";
import type {NotebookDto, NotebookMemberDto, WorkspaceMemberDto} from "@/model/be/jinear-core";
import {useTypedSelector} from "@/store";
import {selectCurrentAccountId} from "@/store/slice/accountSlice";

const canOpenNotebook = ({accountId, role}: WorkspaceMemberDto, notebook: NotebookDto, notebookMembers: NotebookMemberDto[]) =>
    notebook.visibility == "PUBLIC_WITHIN_WORKSPACE"
    || accountId == notebook.ownerId
    || role == "OWNER"
    || role == "ADMIN"
    || notebookMembers.some((notebookMember) => notebookMember.accountId == accountId);

export const useMentionCandidatesOfNote = (): MentionCandidate[] | undefined => {
    const {workspace, note, notebook} = useNoteEditorContext();
    const currentAccountId = useTypedSelector(selectCurrentAccountId);
    const isShared = notebook?.visibility == "SHARED";
    const workspaceMembers = useAllWorkspaceMembers(workspace?.workspaceId);
    const membersOfSharedNotebook = useAllNotebookMembers(isShared ? notebook.notebookId : undefined);
    const noteOwnerId = note?.ownerId;

    return useMemo(() => {
        if (!workspaceMembers || (isShared && !membersOfSharedNotebook)) {
            return undefined;
        }
        return buildMentionCandidates(workspaceMembers, currentAccountId, (workspaceMember) =>
            workspaceMember.accountId == noteOwnerId
            || (!!notebook && canOpenNotebook(workspaceMember, notebook, membersOfSharedNotebook ?? []))
        );
    }, [workspaceMembers, membersOfSharedNotebook, isShared, notebook, noteOwnerId, currentAccountId]);
};

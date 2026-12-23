import {useMemo} from "react";
import {skipToken} from "@reduxjs/toolkit/query";
import type {WorkspaceMemberDto} from "@/model/be/jinear-core";
import {retrieveWorkspaceMembers, useRetrieveWorkspaceMembersQuery} from "@/store/api/workspaceMemberApi";
import {useItemsOfAllPages} from "./useItemsOfAllPages";

export const useAllWorkspaceMembers = (workspaceId?: string | null): WorkspaceMemberDto[] | undefined => {
    const request = useMemo(() => workspaceId ? {workspaceId} : undefined, [workspaceId]);
    const {currentData: firstPageResponse} = useRetrieveWorkspaceMembersQuery(request ?? skipToken);
    return useItemsOfAllPages(retrieveWorkspaceMembers, request, firstPageResponse);
};

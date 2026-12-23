import {useMemo} from "react";
import {skipToken} from "@reduxjs/toolkit/query";
import type {NotebookMemberDto} from "@/model/be/jinear-core";
import {getNotebookMembers, useGetNotebookMembersQuery} from "@/store/api/notebookMemberApi";
import {useItemsOfAllPages} from "./useItemsOfAllPages";

export const useAllNotebookMembers = (notebookId?: string | null): NotebookMemberDto[] | undefined => {
    const request = useMemo(() => notebookId ? {notebookId} : undefined, [notebookId]);
    const {currentData: firstPageResponse} = useGetNotebookMembersQuery(request ?? skipToken);
    return useItemsOfAllPages(getNotebookMembers, request, firstPageResponse);
};

import {useMemo} from "react";
import {skipToken} from "@reduxjs/toolkit/query";
import type {ProjectMemberDto} from "@/model/be/jinear-core";
import {retrieveProjectMembers, useRetrieveProjectMembersQuery} from "@/store/api/projectMemberApi";
import {useItemsOfAllPages} from "./useItemsOfAllPages";

export const useAllProjectMembers = (projectId?: string | null): ProjectMemberDto[] | undefined => {
    const request = useMemo(() => projectId ? {projectId} : undefined, [projectId]);
    const {currentData: firstPageResponse} = useRetrieveProjectMembersQuery(request ?? skipToken);
    return useItemsOfAllPages(retrieveProjectMembers, request, firstPageResponse);
};

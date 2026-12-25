import {useMemo} from "react";
import {skipToken} from "@reduxjs/toolkit/query";
import type {TeamMemberDto} from "@/model/be/jinear-core";
import {retrieveTeamMembers, useRetrieveTeamMembersQuery} from "@/store/api/teamMemberApi";
import {useItemsOfAllPages} from "./useItemsOfAllPages";

export const useAllTeamMembers = (teamId?: string | null): TeamMemberDto[] | undefined => {
    const request = useMemo(() => teamId ? {teamId} : undefined, [teamId]);
    const {currentData: firstPageResponse} = useRetrieveTeamMembersQuery(request ?? skipToken);
    return useItemsOfAllPages(retrieveTeamMembers, request, firstPageResponse);
};

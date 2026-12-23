import {useEffect} from "react";
import {shallowEqual} from "react-redux";
import {skipToken} from "@reduxjs/toolkit/query";
import type {TeamMemberDto} from "@/model/be/jinear-core";
import {useAppDispatch, useAppSelector} from "@/store/hooks";
import {retrieveTeamMembers, useRetrieveTeamMembersQuery} from "@/store/api/teamMemberApi";

export const useAllTeamMembers = (teamId?: string | null): TeamMemberDto[] | undefined => {
    const dispatch = useAppDispatch();
    const {currentData: firstPageResponse} = useRetrieveTeamMembersQuery(teamId ? {teamId} : skipToken);
    const totalPages = firstPageResponse?.data.totalPages ?? 0;

    useEffect(() => {
        if (!teamId || totalPages <= 1) {
            return;
        }
        const subscriptionsOfOtherPages = Array.from({length: totalPages - 1}, (_, index) =>
            dispatch(retrieveTeamMembers.initiate({teamId, page: index + 1}))
        );
        return () => subscriptionsOfOtherPages.forEach((subscription) => subscription.unsubscribe());
    }, [dispatch, teamId, totalPages]);

    return useAppSelector((state) => {
        if (!teamId || !firstPageResponse) {
            return undefined;
        }
        const teamMembers = [...firstPageResponse.data.content];
        for (let page = 1; page < totalPages; page++) {
            const {data: pageResponse} = retrieveTeamMembers.select({teamId, page})(state);
            if (!pageResponse) {
                return undefined;
            }
            teamMembers.push(...pageResponse.data.content);
        }
        return teamMembers;
    }, shallowEqual);
};

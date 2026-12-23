import {useEffect} from "react";
import {shallowEqual} from "react-redux";
import {skipToken} from "@reduxjs/toolkit/query";
import type {WorkspaceMemberDto} from "@/model/be/jinear-core";
import {useAppDispatch, useAppSelector} from "@/store/hooks";
import {retrieveWorkspaceMembers, useRetrieveWorkspaceMembersQuery} from "@/store/api/workspaceMemberApi";

export const useAllWorkspaceMembers = (workspaceId?: string | null): WorkspaceMemberDto[] | undefined => {
    const dispatch = useAppDispatch();
    const {currentData: firstPageResponse} = useRetrieveWorkspaceMembersQuery(workspaceId ? {workspaceId} : skipToken);
    const totalPages = firstPageResponse?.data.totalPages ?? 0;

    useEffect(() => {
        if (!workspaceId || totalPages <= 1) {
            return;
        }
        const subscriptionsOfOtherPages = Array.from({length: totalPages - 1}, (_, index) =>
            dispatch(retrieveWorkspaceMembers.initiate({workspaceId, page: index + 1}))
        );
        return () => subscriptionsOfOtherPages.forEach((subscription) => subscription.unsubscribe());
    }, [dispatch, workspaceId, totalPages]);

    return useAppSelector((state) => {
        if (!workspaceId || !firstPageResponse) {
            return undefined;
        }
        const workspaceMembers = [...firstPageResponse.data.content];
        for (let page = 1; page < totalPages; page++) {
            const {data: pageResponse} = retrieveWorkspaceMembers.select({workspaceId, page})(state);
            if (!pageResponse) {
                return undefined;
            }
            workspaceMembers.push(...pageResponse.data.content);
        }
        return workspaceMembers;
    }, shallowEqual);
};

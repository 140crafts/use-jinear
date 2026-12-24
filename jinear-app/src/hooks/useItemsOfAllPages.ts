import {useEffect} from "react";
import {shallowEqual} from "react-redux";
import type {ThunkAction, UnknownAction} from "@reduxjs/toolkit";
import type {PageDto} from "@/model/be/jinear-core";
import type {RootState} from "@/store";
import {useAppDispatch, useAppSelector} from "@/store/hooks";

interface PageResponse<Item> {
    data: PageDto<Item>;
}

interface PaginatedEndpoint<Request, Item> {
    initiate: (request: Request & {page: number}) => ThunkAction<{unsubscribe: () => void}, RootState, any, UnknownAction>;
    select: (request: Request & {page: number}) => (state: RootState) => {data?: PageResponse<Item>};
}

export const useItemsOfAllPages = <Request, Item>(
    endpoint: PaginatedEndpoint<Request, Item>,
    request?: Request,
    firstPageResponse?: PageResponse<Item>
): Item[] | undefined => {
    const dispatch = useAppDispatch();
    const totalPages = firstPageResponse?.data.totalPages ?? 0;

    useEffect(() => {
        if (!request || totalPages <= 1) {
            return;
        }
        const subscriptionsOfOtherPages = Array.from({length: totalPages - 1}, (_, index) =>
            dispatch(endpoint.initiate({...request, page: index + 1}))
        );
        return () => subscriptionsOfOtherPages.forEach((subscription) => subscription.unsubscribe());
    }, [dispatch, endpoint, request, totalPages]);

    return useAppSelector((state) => {
        if (!request || !firstPageResponse) {
            return undefined;
        }
        const items = [...firstPageResponse.data.content];
        for (let page = 1; page < totalPages; page++) {
            const {data: pageResponse} = endpoint.select({...request, page})(state);
            if (!pageResponse) {
                return undefined;
            }
            items.push(...pageResponse.data.content);
        }
        return items;
    }, shallowEqual);
};

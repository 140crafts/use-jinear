import type {AccountSessionListingResponse, BaseResponse} from "@/model/be/jinear-core";
import {api} from "./api";

export const accountSessionApi = api.injectEndpoints({
    endpoints: (build) => ({
        retrieveAccountSessions: build.query<AccountSessionListingResponse, void>({
            query: () => `v1/account/session/list`,
            providesTags: ["v1/account/session/list"],
        }),
        //
        endAccountSession: build.mutation<BaseResponse, { sessionInfoId: string }>({
            query: (req: { sessionInfoId: string }) => ({
                url: `v1/account/session/${req.sessionInfoId}`,
                method: "DELETE",
            }),
            invalidatesTags: ["v1/account/session/list"],
        }),
        //
        endOtherAccountSessions: build.mutation<BaseResponse, void>({
            query: () => ({
                url: `v1/account/session/end-others`,
                method: "POST",
            }),
            invalidatesTags: ["v1/account/session/list"],
        }),
        //
    }),
});

export const {
    useRetrieveAccountSessionsQuery,
    useEndAccountSessionMutation,
    useEndOtherAccountSessionsMutation,
} = accountSessionApi;

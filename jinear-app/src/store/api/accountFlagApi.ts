import type {AccountTourStateUpdateRequest, BaseResponse} from "@/model/be/jinear-core";
import {api} from "./api";

export const accountFlagApi = api.injectEndpoints({
    endpoints: (build) => ({
        updateTourState: build.mutation<BaseResponse, AccountTourStateUpdateRequest>({
            query: (body: AccountTourStateUpdateRequest) => ({
                url: `v1/account/flag/tour-state`,
                method: "PUT",
                body,
            }),
            invalidatesTags: ["v1/account"],
        }),
        //
    }),
});

export const {useUpdateTourStateMutation} = accountFlagApi;

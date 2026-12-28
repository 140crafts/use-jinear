import type {BaseResponse, InstanceFlagOperationRequest} from "@/model/be/jinear-core";
import {api} from "./api";
import {instanceFlagApi} from "./instanceFlagApi";

export const adminInstanceFlagOperationApi = api.injectEndpoints({
    endpoints: (build) => ({
        //
        setInstanceFlag: build.mutation<BaseResponse, InstanceFlagOperationRequest>({
            query: (body: InstanceFlagOperationRequest) => ({
                url: `v1/admin/instance-flag/operation`,
                method: "POST",
                body
            }),
            onQueryStarted: async ({instanceFlagType, value}, {dispatch, queryFulfilled}) => {
                const patchResult = dispatch(
                    instanceFlagApi.util.updateQueryData("retrieveInstanceFlags", undefined, (draft) => {
                        draft.data[instanceFlagType] = value;
                    })
                );
                await queryFulfilled.catch(patchResult.undo);
            },
            invalidatesTags: ["v1/instance-flag/list"]
        })
        //
    })
});

export const {useSetInstanceFlagMutation} = adminInstanceFlagOperationApi;

export const {endpoints: {setInstanceFlag}} = adminInstanceFlagOperationApi;

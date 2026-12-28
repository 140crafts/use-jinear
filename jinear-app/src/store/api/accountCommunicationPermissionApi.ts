import type {
    AccountCommunicationPermissionsResponse,
    BaseResponse,
    SetCommunicationPermissionsRequest,
} from "@/model/be/jinear-core";
import {api} from "./api";

export const accountCommunicationPermissionApi = api.injectEndpoints({
    endpoints: (build) => ({
        //
        retrievePermissions: build.query<AccountCommunicationPermissionsResponse, void>({
            query: () => `v1/account/communication-permission`,
            providesTags: ["v1/account/communication-permission"],
        }),
        //
        setPermissions: build.mutation<BaseResponse, SetCommunicationPermissionsRequest>({
            query: (body: SetCommunicationPermissionsRequest) => ({
                url: `v1/account/communication-permission`,
                method: "POST",
                body,
            }),
            onQueryStarted: async ({email, pushNotification}, {dispatch, queryFulfilled}) => {
                const patchResult = dispatch(
                    accountCommunicationPermissionApi.util.updateQueryData("retrievePermissions", undefined, (draft) => {
                        draft.data.email = email ?? draft.data.email;
                        draft.data.pushNotification = pushNotification ?? draft.data.pushNotification;
                    })
                );
                await queryFulfilled.catch(patchResult.undo);
            },
            invalidatesTags: ["v1/account/communication-permission"],
        }),
        //
    }),
});

export const {useRetrievePermissionsQuery, useSetPermissionsMutation} = accountCommunicationPermissionApi;

export const {
    endpoints: {retrievePermissions, setPermissions},
} = accountCommunicationPermissionApi;

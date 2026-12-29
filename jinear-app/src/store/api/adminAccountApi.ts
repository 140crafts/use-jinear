import type {
    AccountRetrieveResponse,
    AccountWorkspacesResponse,
    AdminAccountCreateRequest,
    AdminAccountEmailUpdateRequest,
    AdminAccountListingResponse,
    AdminAccountPasswordUpdateRequest,
    BaseResponse,
    ProjectMembershipsResponse
} from "@/model/be/jinear-core";
import {api} from "./api";

export const adminAccountApi = api.injectEndpoints({
    endpoints: (build) => ({
        adminRetrieveAccounts: build.query<AdminAccountListingResponse, { page?: number }>({
            query: ({page = 0}) => `v1/admin/account/list?page=${page}`,
            providesTags: (_result, _err, {page = 0}) => [
                {
                    type: "v1/admin/account/list",
                    id: `${page}`,
                },
            ],
        }),
        //
        adminCreateAccount: build.mutation<AccountRetrieveResponse, AdminAccountCreateRequest>({
            query: (body: AdminAccountCreateRequest) => ({
                url: `v1/admin/account`,
                method: "POST",
                body
            }),
            invalidatesTags: ["v1/admin/account/list"]
        }),
        //
        adminUpdateAccountPassword: build.mutation<BaseResponse, {
            accountId: string;
            body: AdminAccountPasswordUpdateRequest
        }>({
            query: ({accountId, body}) => ({
                url: `v1/admin/account/${accountId}/password`,
                method: "PUT",
                body
            }),
        }),
        //
        adminUpdateAccountEmail: build.mutation<BaseResponse, {
            accountId: string;
            body: AdminAccountEmailUpdateRequest
        }>({
            query: ({accountId, body}) => ({
                url: `v1/admin/account/${accountId}/email`,
                method: "PUT",
                body
            }),
            invalidatesTags: ["v1/admin/account/list"]
        }),
        //
        adminRetrieveAccountWorkspaces: build.query<AccountWorkspacesResponse, { accountId: string }>({
            query: ({accountId}) => `v1/admin/account/${accountId}/workspaces`,
            providesTags: (_result, _err, {accountId}) => [
                {
                    type: "v1/admin/account/{accountId}/workspaces",
                    id: accountId,
                },
            ],
        }),
        //
        adminRetrieveAccountProjects: build.query<ProjectMembershipsResponse, { accountId: string }>({
            query: ({accountId}) => `v1/admin/account/${accountId}/projects`,
            providesTags: (_result, _err, {accountId}) => [
                {
                    type: "v1/admin/account/{accountId}/projects",
                    id: accountId,
                },
            ],
        }),
        //
    }),
});

export const {
    useAdminRetrieveAccountsQuery,
    useAdminCreateAccountMutation,
    useAdminUpdateAccountPasswordMutation,
    useAdminUpdateAccountEmailMutation,
    useAdminRetrieveAccountWorkspacesQuery,
    useAdminRetrieveAccountProjectsQuery
} = adminAccountApi;

export const {
    endpoints: {
        adminRetrieveAccounts,
        adminCreateAccount,
        adminUpdateAccountPassword,
        adminUpdateAccountEmail,
        adminRetrieveAccountWorkspaces,
        adminRetrieveAccountProjects
    },
} = adminAccountApi;

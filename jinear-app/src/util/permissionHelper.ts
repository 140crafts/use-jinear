import type {ProjectMemberRoleType, WorkspaceDto} from "@/model/be/jinear-core";

export const hasWorkspaceFilePermissions = (workspace?: WorkspaceDto | null) => {
    return workspace?.tier == "PRO";
};

export const hasWorkspaceProjectVisibilityTypeSelectAccess = (workspace?: WorkspaceDto | null) => {
    return workspace?.tier == "PRO";
};

export const isWorkspaceUpgradable = (workspace?: WorkspaceDto | null) => {
    return workspace?.tier == "BASIC";
};

export const isWorkspaceInPaidTier = (workspace?: WorkspaceDto | null) => {
    return workspace && workspace?.tier != "BASIC";
};

export const isProjectAdmin = (role: ProjectMemberRoleType) => {
    return "ADMIN" == role;
};

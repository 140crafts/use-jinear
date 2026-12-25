import type {WorkspaceDto} from "@/model/be/jinear-core";
import {selectCurrentAccountsWorkspaceRoleIsAdminOrOwnerWithPlainWorkspaceDto} from "@/store/slice/accountSlice";
import {popUpgradeWorkspacePlanModal} from "@/store/slice/modalSlice";
import {useAppDispatch, useTypedSelector} from "@/store";
import {isWorkspaceUpgradable} from "@/util/permissionHelper";
import {isWebView} from "@/util/webviewUtils";

export const useUpgradeWorkspacePlan = (workspace: WorkspaceDto) => {
    const dispatch = useAppDispatch();
    const isAdminOrOwner = useTypedSelector(selectCurrentAccountsWorkspaceRoleIsAdminOrOwnerWithPlainWorkspaceDto(workspace));
    const canUpgrade = !isWebView() && isWorkspaceUpgradable(workspace) && isAdminOrOwner;

    const popUpgradeModal = () => {
        dispatch(popUpgradeWorkspacePlanModal({workspaceId: workspace.workspaceId, visible: true}));
    };

    return {canUpgrade, popUpgradeModal};
};

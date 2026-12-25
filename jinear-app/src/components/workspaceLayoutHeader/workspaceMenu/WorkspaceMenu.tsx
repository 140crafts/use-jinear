import DropdownMenu from "@/components/dropdownMenu/DropdownMenu";
import DropdownMenuItem from "@/components/dropdownMenu/DropdownMenuItem";
import DropdownMenuSeparator from "@/components/dropdownMenu/DropdownMenuSeparator";
import {useInstanceFlag} from "@/hooks/useInstanceFlag";
import {useUpgradeWorkspacePlan} from "@/hooks/useUpgradeWorkspacePlan";
import useTranslation from "@/locales/useTranslation";
import type {WorkspaceDto} from "@/model/be/jinear-core";
import {selectCurrentAccountsWorkspaces} from "@/store/slice/accountSlice";
import {popNewWorkspaceModal} from "@/store/slice/modalSlice";
import {useAppDispatch, useTypedSelector} from "@/store";
import React from "react";
import {IoSparkles} from "react-icons/io5";
import {LuCheck, LuChevronDown, LuPlus, LuSettings, LuUsers} from "react-icons/lu";
import styles from "./WorkspaceMenu.module.scss";
import WorkspacePicture from "./WorkspacePicture";

interface WorkspaceMenuProps {
    workspace: WorkspaceDto;
    hasUpgradeItem: boolean;
}

const WorkspaceMenu: React.FC<WorkspaceMenuProps> = ({workspace: currentWorkspace, hasUpgradeItem}) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const workspaces = useTypedSelector(selectCurrentAccountsWorkspaces);
    const isWorkspaceInitEnabled = useInstanceFlag("WORKSPACE_INIT");
    const {canUpgrade, popUpgradeModal} = useUpgradeWorkspacePlan(currentWorkspace);

    const popNewWorkspace = () => {
        dispatch(popNewWorkspaceModal());
    };

    const trigger = (
        <>
            <WorkspacePicture workspace={currentWorkspace}/>
            <span className={styles.title}>{currentWorkspace.title}</span>
            <LuChevronDown className={styles.chevron}/>
        </>
    );

    return (
        <DropdownMenu
            label={currentWorkspace.title}
            trigger={trigger}
            triggerClassName={styles.trigger}
            shortcut="switchWorkspace"
        >
            <DropdownMenuItem
                icon={<LuSettings/>}
                label={t("workspaceSettingsMoreMenuButton")}
                href={`/${currentWorkspace.username}/settings`}
            />
            <DropdownMenuItem
                icon={<LuUsers/>}
                label={t("workspaceMembersMoreMenuButton")}
                href={`/${currentWorkspace.username}/members`}
            />
            {hasUpgradeItem && canUpgrade && (
                <DropdownMenuItem
                    icon={<IoSparkles/>}
                    label={t("workspaceTierUpgradeButton")}
                    onSelect={popUpgradeModal}
                />
            )}
            <DropdownMenuSeparator/>
            {workspaces?.map((workspace) => {
                const isCurrent = workspace.workspaceId == currentWorkspace.workspaceId;
                return (
                    <DropdownMenuItem
                        key={workspace.workspaceId}
                        icon={<WorkspacePicture workspace={workspace}/>}
                        label={workspace.title}
                        endIcon={isCurrent && <LuCheck/>}
                        href={isCurrent ? undefined : `/${workspace.username}`}
                        isCurrent={isCurrent}
                    />
                );
            })}
            {isWorkspaceInitEnabled && (
                <DropdownMenuItem
                    icon={<LuPlus/>}
                    label={t("newWorkspaceButtonTooltip")}
                    onSelect={popNewWorkspace}
                />
            )}
        </DropdownMenu>
    );
};

export default WorkspaceMenu;

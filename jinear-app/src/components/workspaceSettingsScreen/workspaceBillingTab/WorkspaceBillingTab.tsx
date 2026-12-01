import WorkspaceSubscriptionInfo from "@/components/workspaceSubscriptionInfo/WorkspaceSubscriptionInfo";
import WorkspaceUpgradeButton from "@/components/workspaceUpgradeButton/WorkspaceUpgradeButton";
import type {WorkspaceDto} from "@/model/be/jinear-core";
import {isWorkspaceInPaidTier} from "@/util/permissionHelper";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import styles from "./WorkspaceBillingTab.module.scss";

interface WorkspaceBillingTabProps {
    workspace: WorkspaceDto;
}

const WorkspaceBillingTab: React.FC<WorkspaceBillingTabProps> = ({workspace}) => {
    const {t} = useTranslation();
    const workspaceTier = workspace.tier;
    const workspaceTierLabel = t(`workspaceInfoTabWorkspaceType_Collaborative_${workspaceTier}`);
    const workspaceTierDetailLabel = t(`workspaceInfoTabWorkspaceType_Collaborative_${workspaceTier}_detail`);

    return (
        <div className={styles.container}>
            <div className={styles.workspaceTierContainer}>
                <div className={styles.workspaceTierLabelContainer}>
                    <h3>{workspaceTierLabel}</h3>
                    <span>{workspaceTierDetailLabel}</span>
                </div>
                <WorkspaceUpgradeButton workspace={workspace} variant={"FULL"} className={styles.upgradeButton}/>
            </div>
            {isWorkspaceInPaidTier(workspace) && <WorkspaceSubscriptionInfo workspaceId={workspace.workspaceId}/>}
        </div>
    );
};

export default WorkspaceBillingTab;

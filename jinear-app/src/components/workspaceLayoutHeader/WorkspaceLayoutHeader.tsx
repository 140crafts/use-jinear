import useWidthLimit from "@/hooks/useWidthLimit";
import {selectWorkspaceFromWorkspaceUsername} from "@/store/slice/accountSlice";
import {useTypedSelector} from "@/store";
import React from "react";
import SideMenuFooter from "../sideMenu/sideMenuFooter/SideMenuFooter";
import WorkspaceMoreActionsButton from "../sideMenu/workspaceMoreActionsButton/WorkspaceMoreActionsButton";
import WorkspaceChangeButton from "../workspaceChangeButton/WorkspaceChangeButton";
import WorkspaceUpgradeButton from "../workspaceUpgradeButton/WorkspaceUpgradeButton";
import styles from "./WorkspaceLayoutHeader.module.scss";
import isPwa from "@/util/pwaHelper";
import InstallPwaAppButton from "@/components/installPwaAppButton/InstallPwaAppButton";
import {useLocation, useParams} from "react-router-dom";
import Button from "@/components/button";
import {LuRss} from "react-icons/lu";
import InboxButton from "@/components/workspaceLayoutHeader/inboxButton/InboxButton.tsx";
import WhatsNewButton from "@/components/whatsNewButton/WhatsNewButton";
import RefreshButton from "@/components/workspaceLayoutHeader/refreshButton/RefreshButton.tsx";

interface WorkspaceLayoutHeaderProps {
}

// $tablet: 768px;
const MOBILE_LAYOUT_BREAKPOINT = 768;

const WorkspaceLayoutHeader: React.FC<WorkspaceLayoutHeaderProps> = ({}) => {
    const {workspaceName} = useParams();
    const {pathname} = useLocation();
    const isMobile = useWidthLimit({limit: MOBILE_LAYOUT_BREAKPOINT});
    const _isPwa = isPwa();
    const workspace = useTypedSelector(selectWorkspaceFromWorkspaceUsername(workspaceName));

    const upgradeButtonVariant = isMobile ? "ICON" : "FULL";
    const pwiButtonWithLabel = !isMobile;
    const inboxPath = `/${workspace?.username}/inbox`;
    return (
        <div className={styles.container}>
            <div className={styles.headerLeftContent}>
                {workspace && (
                    <>
                        <WorkspaceChangeButton currentWorkspace={workspace} className={styles.workspaceChangeButton}/>
                        <WorkspaceMoreActionsButton/>
                        {_isPwa && <RefreshButton/>}
                        <InboxButton isActive={inboxPath == pathname} workspace={workspace}/>
                        <WorkspaceUpgradeButton workspace={workspace} variant={upgradeButtonVariant}
                                                className={styles.upgradeButton}/>
                    </>
                )}
            </div>
            <div className={styles.headerRightContent}>
                {!isMobile && <WhatsNewButton/>}
                {!_isPwa &&
                    <InstallPwaAppButton
                        className={styles.pwiButton}
                        // withLabel={pwiButtonWithLabel}
                        withLabel={false}
                    />
                }
                <SideMenuFooter/>
            </div>
        </div>
    );
};

export default WorkspaceLayoutHeader;

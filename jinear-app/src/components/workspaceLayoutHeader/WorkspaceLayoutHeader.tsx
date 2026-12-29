import useWidthLimit, {MOBILE_LAYOUT_BREAKPOINT} from "@/hooks/useWidthLimit";
import {selectWorkspaceFromWorkspaceUsername} from "@/store/slice/accountSlice";
import {useTypedSelector} from "@/store";
import isPwa from "@/util/pwaHelper";
import React from "react";
import {useLocation, useParams} from "react-router-dom";
import WorkspaceUpgradeButton from "../workspaceUpgradeButton/WorkspaceUpgradeButton";
import AccountMenu from "./accountMenu/AccountMenu";
import BackButton from "./backButton/BackButton";
import InboxButton from "./inboxButton/InboxButton";
import RefreshButton from "./refreshButton/RefreshButton";
import SearchButton from "./searchButton/SearchButton";
import WorkspaceMenu from "./workspaceMenu/WorkspaceMenu";
import styles from "./WorkspaceLayoutHeader.module.scss";

// $laptop: 1024px;
const UPGRADE_BUTTON_BREAKPOINT = 1024;
const UPGRADE_BUTTON_PWA_BREAKPOINT = 1280;

const WorkspaceLayoutHeader: React.FC = () => {
    const {workspaceName} = useParams();
    const {pathname} = useLocation();
    const isMobile = useWidthLimit({limit: MOBILE_LAYOUT_BREAKPOINT});
    const isUpgradeInMenu = useWidthLimit({limit: isPwa() ? UPGRADE_BUTTON_PWA_BREAKPOINT : UPGRADE_BUTTON_BREAKPOINT});
    const workspace = useTypedSelector(selectWorkspaceFromWorkspaceUsername(workspaceName));
    const inboxPath = `/${workspace?.username}/inbox`;

    return (
        <div className={styles.container}>
            <div className={styles.leftContent}>
                {workspace && <WorkspaceMenu workspace={workspace} hasUpgradeItem={isUpgradeInMenu}/>}
                {workspace && isPwa() && <BackButton/>}
                {workspace && isPwa() && <RefreshButton/>}
                {workspace && !isUpgradeInMenu && (
                    <WorkspaceUpgradeButton workspace={workspace} variant="FULL" className={styles.upgradeButton}/>
                )}
            </div>
            {workspace && !isMobile && <SearchButton workspace={workspace}/>}
            <div className={styles.rightContent}>
                {workspace && <InboxButton isActive={inboxPath == pathname} workspace={workspace}/>}
                <AccountMenu/>
            </div>
        </div>
    );
};

export default WorkspaceLayoutHeader;

import type {AccountsWorkspacePerspectiveDto} from "@/model/be/jinear-core";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import {LuShieldCheck} from "react-icons/lu";
import cn from "classnames";
import Button, {ButtonVariants} from "../button";
import styles from "./MainFeaturesSideMenu.module.scss";
import Logger from "@/util/logger";
import {useLocation} from "react-router-dom";
import useIsInstanceAdmin from "@/hooks/useIsInstanceAdmin";
import useWidthLimit, {MOBILE_LAYOUT_BREAKPOINT} from "@/hooks/useWidthLimit";
import {useAppDispatch} from "@/store";
import {popGlobalSearchModal} from "@/slice/modalSlice";
import type {MainMenuItem} from "@/slice/displayPreferenceSlice";
import type {ShortcutId} from "@/keyboard/keymap";
import {useMainMenuOrder} from "@/hooks/useMainMenuOrder";
import {usePointerDragToReorder} from "@/hooks/usePointerDragToReorder";
import MainMenuItemContent from "./mainMenuItemContent/MainMenuItemContent";

interface MainFeaturesSideMenuProps {
    workspace: AccountsWorkspacePerspectiveDto;
}

interface MainMenuItemButtonProps {
    href?: string;
    shortcut: ShortcutId;
    onClick?: () => void;
}

const logger = Logger("MainFeaturesSideMenu");

const MainFeaturesSideMenu: React.FC<MainFeaturesSideMenuProps> = ({workspace}) => {
    const {t} = useTranslation();
    const {pathname} = useLocation();
    const dispatch = useAppDispatch();
    const calendarPath = `/${workspace?.username}/calendar`;
    const tasksPath = `/${workspace?.username}/tasks`;
    const filesPath = `/${workspace?.username}/files`;
    const notesPath = `/${workspace?.username}/notebook`;
    const instanceSettingsPath = `/admin/instance-settings`;

    const isInstanceAdmin = useIsInstanceAdmin();
    const isMobile = useWidthLimit({limit: MOBILE_LAYOUT_BREAKPOINT});

    const popSearch = () => {
        dispatch(popGlobalSearchModal({visible: true, workspaceId: workspace.workspaceId, workspaceUsername: workspace.username}));
    };

    const mainMenuItemButtonProps: Record<MainMenuItem, MainMenuItemButtonProps> = {
        calendar: {href: calendarPath, shortcut: "navCalendar"},
        tasks: {href: tasksPath, shortcut: "navTasks"},
        notes: {href: notesPath, shortcut: "navNotes"},
        files: {href: filesPath, shortcut: "navFiles"},
        search: {onClick: popSearch, shortcut: "search"}
    };

    const {mainMenuOrder, moveMainMenuItem} = useMainMenuOrder(isMobile ? undefined : "search");
    const {liftedIndex, pointerDragPropsOfItemAt} = usePointerDragToReorder(moveMainMenuItem);

    return (
        <div className={styles.container}>

            {mainMenuOrder.map((mainMenuItem, index) => {
                const buttonProps = mainMenuItemButtonProps[mainMenuItem];
                return (
                    <div
                        key={mainMenuItem}
                        className={cn(styles.reorderableItem, {
                            [styles.lifted]: liftedIndex === index,
                            [styles.makingRoomForLiftedItem]: liftedIndex !== null && liftedIndex !== index
                        })}
                        {...pointerDragPropsOfItemAt(index)}
                    >
                        <Button
                            className={styles.iconButton}
                            href={buttonProps.href}
                            onClick={buttonProps.onClick}
                            shortcut={buttonProps.shortcut}
                            draggable={false}
                            variant={buttonProps.href != null && pathname?.indexOf(buttonProps.href) != -1 ? ButtonVariants.filled2 : ButtonVariants.hoverFilled2}
                        >
                            <MainMenuItemContent mainMenuItem={mainMenuItem} iconClassName={styles.icon}/>
                        </Button>
                    </div>
                );
            })}

            {isInstanceAdmin && (
                <Button
                    className={styles.iconButton}
                    href={instanceSettingsPath}
                    shortcut="navInstanceSettings"
                    variant={pathname?.indexOf(instanceSettingsPath) != -1 ? ButtonVariants.filled2 : ButtonVariants.hoverFilled2}
                >
                    <LuShieldCheck className={styles.icon}/>
                    {t("mainFeaturesMenuLabelInstanceSettings")}
                </Button>
            )}
        </div>
    )
        ;
};

export default MainFeaturesSideMenu;

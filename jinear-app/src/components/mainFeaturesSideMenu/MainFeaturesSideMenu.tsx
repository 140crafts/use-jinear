import type {AccountsWorkspacePerspectiveDto} from "@/model/be/jinear-core";
import useTranslation from "@/locales/useTranslation";
import React, {useMemo, useRef} from "react";
import {LuCalendarDays, LuFolder, LuNotebook, LuSearch, LuShieldCheck, LuSquareCheckBig} from "react-icons/lu";
import {
    DragDropContext,
    Draggable,
    type DragStart,
    type DragUpdate,
    Droppable,
    type DropResult,
    type ResponderProvided
} from "@hello-pangea/dnd";
import cn from "classnames";
import Button, {ButtonVariants} from "../button";
import styles from "./MainFeaturesSideMenu.module.scss";
import {useLocation, useNavigate} from "react-router-dom";
import useIsInstanceAdmin from "@/hooks/useIsInstanceAdmin";
import useWindowSize from "@/hooks/useWindowSize";
import {persistor, useAppDispatch, useTypedSelector} from "@/store";
import {popGlobalSearchModal} from "@/slice/modalSlice";
import {saveMainMenuItemOrder, selectSavedMainMenuItemOrder} from "@/slice/displayPreferenceSlice";
import type {ShortcutId} from "@/keyboard/keymap";
import {type MainMenuItemKey, moveMainMenuItem, resolveMainMenuItemOrder} from "./mainMenuItemOrder";

interface MainFeaturesSideMenuProps {
    workspace: AccountsWorkspacePerspectiveDto;
}

interface MainMenuItem {
    label: string;
    icon: React.ReactNode;
    shortcut: ShortcutId;
    path?: string;
    open?: () => void;
}

const MainFeaturesSideMenu: React.FC<MainFeaturesSideMenuProps> = ({workspace}) => {
    const {t} = useTranslation();
    const {pathname} = useLocation();
    const navigate = useNavigate();
    const dispatch = useAppDispatch();
    const {isTablet} = useWindowSize();
    const instanceSettingsPath = `/admin/instance-settings`;
    const savedMainMenuItemOrder = useTypedSelector(selectSavedMainMenuItemOrder);
    const mainMenuItemOrder = useMemo(() => resolveMainMenuItemOrder(savedMainMenuItemOrder), [savedMainMenuItemOrder]);
    const pointerTypeOfLastPress = useRef<string>("");
    const dragStartedByTouch = useRef(false);

    const isInstanceAdmin = useIsInstanceAdmin();

    const popSearch = () => {
        dispatch(popGlobalSearchModal({visible: true, workspaceId: workspace.workspaceId, workspaceUsername: workspace.username}));
    };

    const mainMenuItems: Record<MainMenuItemKey, MainMenuItem> = {
        calendar: {
            label: t("mainFeaturesMenuLabelCalendar"),
            icon: <LuCalendarDays className={styles.icon}/>,
            shortcut: "navCalendar",
            path: `/${workspace?.username}/calendar`
        },
        tasks: {
            label: t("mainFeaturesMenuLabelTasks"),
            icon: <LuSquareCheckBig className={styles.icon}/>,
            shortcut: "navTasks",
            path: `/${workspace?.username}/tasks`
        },
        notes: {
            label: t("mainFeaturesMenuLabelNotes"),
            icon: <LuNotebook className={styles.icon}/>,
            shortcut: "navNotes",
            path: `/${workspace?.username}/notebook`
        },
        files: {
            label: t("mainFeaturesMenuLabelFiles"),
            icon: <LuFolder className={styles.icon}/>,
            shortcut: "navFiles",
            path: `/${workspace?.username}/files`
        },
        search: {
            label: t("mainFeaturesMenuLabelSearch"),
            icon: <LuSearch className={styles.icon}/>,
            shortcut: "search",
            open: popSearch
        }
    };

    const isActivePath = (path?: string) => path != null && pathname?.indexOf(path) != -1;

    const labelOfItemAt = (index: number) => mainMenuItems[mainMenuItemOrder[index]]?.label ?? "";

    const openItem = (key: MainMenuItemKey) => {
        const item = mainMenuItems[key];
        if (item.path) {
            navigate(item.path);
        }
        item.open?.();
    };

    const announceLiftAndRememberTouchStart = (start: DragStart, provided: ResponderProvided) => {
        dragStartedByTouch.current = start.mode == "FLUID" && pointerTypeOfLastPress.current == "touch";
        provided.announce(`${t("mainMenuOrderAnnounceLifted")}: ${labelOfItemAt(start.source.index)}. ${t("mainMenuOrderAnnouncePosition")} ${start.source.index + 1}.`);
    };

    const announceMove = (update: DragUpdate, provided: ResponderProvided) => {
        if (update.destination != null) {
            provided.announce(`${t("mainMenuOrderAnnounceMoved")}: ${labelOfItemAt(update.source.index)}. ${t("mainMenuOrderAnnouncePosition")} ${update.destination.index + 1}.`);
        }
    };

    const saveDroppedOrderOrOpenTouchTappedItem = (result: DropResult, provided: ResponderProvided) => {
        const key = result.draggableId as MainMenuItemKey;
        const label = mainMenuItems[key]?.label ?? "";
        if (result.reason == "CANCEL" || result.destination == null) {
            provided.announce(`${t("mainMenuOrderAnnounceCancelled")}: ${label}.`);
            return;
        }
        provided.announce(`${t("mainMenuOrderAnnounceDropped")}: ${label}. ${t("mainMenuOrderAnnouncePosition")} ${result.destination.index + 1}.`);
        if (result.destination.index == result.source.index) {
            if (dragStartedByTouch.current) {
                openItem(key);
            }
            return;
        }
        dispatch(saveMainMenuItemOrder(moveMainMenuItem(mainMenuItemOrder, result.source.index, result.destination.index)));
        void persistor.flush();
    };

    return (
        <DragDropContext
            dragHandleUsageInstructions={t("mainMenuOrderDragHandleUsageInstructions")}
            onDragStart={announceLiftAndRememberTouchStart}
            onDragUpdate={announceMove}
            onDragEnd={saveDroppedOrderOrOpenTouchTappedItem}
        >
            <Droppable droppableId="main-menu" direction={isTablet ? "horizontal" : "vertical"}>
                {(droppableProvided) => (
                    <div
                        ref={droppableProvided.innerRef}
                        {...droppableProvided.droppableProps}
                        className={styles.container}
                        onPointerDown={(event) => {
                            pointerTypeOfLastPress.current = event.pointerType;
                        }}
                    >
                        {mainMenuItemOrder.map((key, index) => (
                            <Draggable key={key} draggableId={key} index={index} disableInteractiveElementBlocking={true}>
                                {(draggableProvided, draggableSnapshot) => (
                                    <Button
                                        ref={draggableProvided.innerRef}
                                        {...draggableProvided.draggableProps}
                                        {...draggableProvided.dragHandleProps}
                                        className={cn(
                                            styles.iconButton,
                                            draggableSnapshot.isDragging && styles.dragging,
                                            draggableSnapshot.isDropAnimating && styles.dropAnimating
                                        )}
                                        href={mainMenuItems[key].path}
                                        onClick={mainMenuItems[key].open}
                                        shortcut={mainMenuItems[key].shortcut}
                                        variant={isActivePath(mainMenuItems[key].path) ? ButtonVariants.filled2 : ButtonVariants.hoverFilled2}
                                    >
                                        {mainMenuItems[key].icon}
                                        {mainMenuItems[key].label}
                                    </Button>
                                )}
                            </Draggable>
                        ))}
                        {droppableProvided.placeholder}

                        {isInstanceAdmin && (
                            <Button
                                className={styles.iconButton}
                                href={instanceSettingsPath}
                                shortcut="navInstanceSettings"
                                variant={isActivePath(instanceSettingsPath) ? ButtonVariants.filled2 : ButtonVariants.hoverFilled2}
                            >
                                <LuShieldCheck className={styles.icon}/>
                                {t("mainFeaturesMenuLabelInstanceSettings")}
                            </Button>
                        )}
                    </div>
                )}
            </Droppable>
        </DragDropContext>
    );
};

export default MainFeaturesSideMenu;

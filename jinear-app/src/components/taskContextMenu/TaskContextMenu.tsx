import React, {useEffect, useLayoutEffect, useRef, useState} from "react";
import {format} from "date-fns";
import toast from "react-hot-toast";
import {useNavigate} from "react-router-dom";
import {
    LuCalendar,
    LuCalendarClock,
    LuCircleDashed,
    LuCopy,
    LuExternalLink,
    LuFileText,
    LuFolderKanban,
    LuLink,
    LuTag,
    LuUser,
    LuUsers
} from "react-icons/lu";
import {useAppDispatch, useTypedSelector} from "@/store";
import {
    closeTaskContextMenu,
    popTaskActionMenu,
    popTaskOverviewModal,
    selectTaskContextMenu
} from "@/store/slice/modalSlice";
import useTranslation, {type StringKeys} from "@/locales/useTranslation";
import {useDuplicateTask} from "@/hooks/useDuplicateTask";
import useWindowSize from "@/hooks/useWindowSize";
import type {TaskActionMenuType} from "@/model/app/store/modal/modalState";
import type {TaskDto} from "@/model/be/jinear-core";
import {copyTextToClipboard} from "@/util/clipboard";
import {HOST} from "@/util/constants";
import WorkflowStatusIcon from "@/components/workflowStatusIcon/WorkflowStatusIcon";
import {DISMISS_ATTRIBUTE, SCOPE_ATTRIBUTE, SHORTCUT_ATTRIBUTE, type ShortcutId} from "@/keyboard/keymap";
import styles from "./TaskContextMenu.module.css";

interface MenuItem {
    shortcut: ShortcutId;
    label: StringKeys;
    icon: React.ReactNode;
    value?: string;
    reasonForDisabled?: string;
    onSelect: () => void;
}

const pathOfTask = (task: TaskDto) => `/${task.workspace?.username}/task/${task.project?.tag}-${task.projectTagNo}`;

const EDGE_GAP = 8;
const MENU_ICON_SIZE = 15;

const TaskContextMenu: React.FC = () => {
    const {t, dateFnsLocale} = useTranslation();
    const dispatch = useAppDispatch();
    const navigate = useNavigate();
    const {isMobile} = useWindowSize();
    const menu = useTypedSelector(selectTaskContextMenu);
    const tasks = menu?.visible ? menu.tasks : undefined;
    const {duplicateTaskAndShowToast} = useDuplicateTask();
    const menuRef = useRef<HTMLDivElement>(null);
    const [position, setPosition] = useState({top: 0, left: 0});

    useLayoutEffect(() => {
        if (!tasks || !menuRef.current) {
            return;
        }
        const {width, height} = menuRef.current.getBoundingClientRect();
        const x = menu?.x ?? 0;
        const y = menu?.y ?? 0;
        const left = x + width + EDGE_GAP > window.innerWidth ? Math.max(EDGE_GAP, x - width) : x;
        const top = y + height + EDGE_GAP > window.innerHeight ? Math.max(EDGE_GAP, window.innerHeight - height - EDGE_GAP) : y;
        setPosition({top, left});
    }, [tasks, menu?.x, menu?.y]);

    useEffect(() => {
        if (!tasks) {
            return;
        }
        const close = () => dispatch(closeTaskContextMenu());
        window.addEventListener("resize", close);
        return () => window.removeEventListener("resize", close);
    }, [tasks, dispatch]);

    if (!tasks || tasks.length == 0) {
        return null;
    }

    const [task] = tasks;
    const hasManyTasks = tasks.length > 1;
    const taskPath = pathOfTask(task);

    const close = () => dispatch(closeTaskContextMenu());

    const closeAnd = (action: () => void) => () => {
        close();
        action();
    };

    const openTask = () => {
        if (isMobile) {
            navigate(taskPath);
            return;
        }
        dispatch(popTaskOverviewModal({
            taskTag: `${task.project?.tag}-${task.projectTagNo}`,
            workspaceName: task.workspace?.username,
            task,
            visible: true
        }));
    };

    const openTaskActionMenu = (menuType: TaskActionMenuType) => () => {
        const {x = 0, y = 0} = menu ?? {};
        const anchor = {topOfMenuBelow: y, bottomOfMenuAbove: y, left: x};
        dispatch(popTaskActionMenu({visible: true, menuType, tasks, anchor}));
    };

    const copyLink = () => {
        copyTextToClipboard(tasks.map((selectedTask) => `${HOST}${pathOfTask(selectedTask)}`).join("\n"));
        toast(t("newTaskCreatedToastCopiedToClipboard"));
    };

    const none = t("taskContextMenuNone");
    const formatDate = (date?: Date | null) => date ? format(new Date(date), "d MMM", {locale: dateFnsLocale}) : none;
    const collaboratorCount = task.taskCollaborators?.length ?? 0;
    const boardCount = task.taskBoardEntries?.length ?? 0;
    const tasksHaveSameWorkflowStatus = tasks.every(({workflowStatusId}) => workflowStatusId == task.workflowStatusId);
    const tasksAreInSameProject = tasks.every(({projectId}) => projectId == task.projectId);
    const reasonForNeedingOneTask = hasManyTasks ? t("taskContextMenuOnlyForOneTask") : undefined;
    const reasonForNeedingSameProject = tasksAreInSameProject ? undefined : t("taskContextMenuTasksOfDifferentProjects");

    const valueSharedByTasks = (valueOfTask: (task: TaskDto) => string | undefined) => {
        const values = new Set(tasks.map(valueOfTask));
        return values.size == 1 ? valueOfTask(task) : t("taskContextMenuDifferentValues");
    };

    const groups: MenuItem[][] = [
        [
            {shortcut: "taskMenuOpen", label: "taskContextMenuOpen", icon: <LuFileText className={styles.icon} size={MENU_ICON_SIZE}/>, reasonForDisabled: reasonForNeedingOneTask, onSelect: openTask},
            {
                shortcut: "taskMenuOpenInNewTab",
                label: "taskContextMenuOpenInNewTab",
                icon: <LuExternalLink className={styles.icon} size={MENU_ICON_SIZE}/>,
                reasonForDisabled: reasonForNeedingOneTask,
                onSelect: () => window.open(taskPath, "_blank", "noopener")
            },
            {shortcut: "taskMenuCopyLink", label: "taskContextMenuCopyLink", icon: <LuLink className={styles.icon} size={MENU_ICON_SIZE}/>, onSelect: copyLink},
            {
                shortcut: "taskMenuDuplicate",
                label: "taskContextMenuDuplicate",
                icon: <LuCopy className={styles.icon} size={MENU_ICON_SIZE}/>,
                reasonForDisabled: reasonForNeedingOneTask,
                onSelect: () => duplicateTaskAndShowToast(task.taskId)
            },
        ],
        [
            {
                shortcut: "taskMenuStatus",
                label: "taskContextMenuStatus",
                icon: tasksHaveSameWorkflowStatus
                    ? <WorkflowStatusIcon workflowStatus={task.workflowStatus} className={styles.icon} size={MENU_ICON_SIZE}/>
                    : <LuCircleDashed className={styles.icon} size={MENU_ICON_SIZE}/>,
                value: valueSharedByTasks(({workflowStatus}) => workflowStatus?.name),
                reasonForDisabled: reasonForNeedingSameProject,
                onSelect: openTaskActionMenu("workflowStatus")
            },
            {
                shortcut: "taskMenuTopic",
                label: "taskContextMenuTopic",
                icon: <LuTag className={styles.icon} size={MENU_ICON_SIZE}/>,
                value: valueSharedByTasks(({topic}) => topic?.name ?? none),
                reasonForDisabled: reasonForNeedingSameProject,
                onSelect: openTaskActionMenu("topic")
            },
            {
                shortcut: "taskMenuAssignedDate",
                label: "taskDetailAssignedDate",
                icon: <LuCalendar className={styles.icon} size={MENU_ICON_SIZE}/>,
                value: valueSharedByTasks(({assignedDate}) => formatDate(assignedDate)),
                onSelect: openTaskActionMenu("assignedDate")
            },
            {
                shortcut: "taskMenuDueDate",
                label: "taskDetailDueDate",
                icon: <LuCalendarClock className={styles.icon} size={MENU_ICON_SIZE}/>,
                value: valueSharedByTasks(({dueDate}) => formatDate(dueDate)),
                onSelect: openTaskActionMenu("dueDate")
            },
            {
                shortcut: "taskMenuAssignee",
                label: "taskContextMenuAssignee",
                icon: <LuUser className={styles.icon} size={MENU_ICON_SIZE}/>,
                value: valueSharedByTasks(({assignedToAccount}) => assignedToAccount?.username ?? none),
                reasonForDisabled: reasonForNeedingSameProject,
                onSelect: openTaskActionMenu("assignee")
            },
            {
                shortcut: "taskMenuCollaborators",
                label: "taskContextMenuCollaborators",
                icon: <LuUsers className={styles.icon} size={MENU_ICON_SIZE}/>,
                value: hasManyTasks ? undefined : collaboratorCount == 0 ? none : `${collaboratorCount}`,
                reasonForDisabled: reasonForNeedingOneTask,
                onSelect: openTaskActionMenu("collaborators")
            },
            {
                shortcut: "taskMenuBoards",
                label: "taskContextMenuBoards",
                icon: <LuFolderKanban className={styles.icon} size={MENU_ICON_SIZE}/>,
                value: hasManyTasks ? undefined : boardCount == 0 ? none : `${boardCount}`,
                reasonForDisabled: reasonForNeedingOneTask,
                onSelect: openTaskActionMenu("boards")
            },
        ],
    ];

    const onBackdropContextMenu = (event: React.MouseEvent) => {
        event.preventDefault();
        close();
    };

    return (
        <div {...{[SCOPE_ATTRIBUTE]: true}} className={styles.container}>
            <div ref={menuRef} role="menu" className={styles.menu} style={position}>
                {hasManyTasks && (
                    <>
                        <div className={styles.taskCount}>
                            {t("taskContextMenuTaskCount").replace("${count}", `${tasks.length}`)}
                        </div>
                        <div className={styles.separator}/>
                    </>
                )}
                {groups.map((items, index) => (
                    <React.Fragment key={`task-context-menu-group-${index}`}>
                        {index != 0 && <div className={styles.separator}/>}
                        {items.map((item) => (
                            <button
                                key={item.shortcut}
                                type="button"
                                role="menuitem"
                                className={styles.item}
                                disabled={item.reasonForDisabled != null}
                                title={item.reasonForDisabled}
                                onClick={closeAnd(item.onSelect)}
                                {...{[SHORTCUT_ATTRIBUTE]: item.shortcut}}
                            >
                                {item.icon}
                                <span>{t(item.label)}</span>
                                {item.value && <span className={styles.value}>{item.value}</span>}
                            </button>
                        ))}
                    </React.Fragment>
                ))}
            </div>
            <div
                {...{[DISMISS_ATTRIBUTE]: true}}
                className={styles.backdrop}
                onClick={close}
                onContextMenu={onBackdropContextMenu}
            />
        </div>
    );
};

export default TaskContextMenu;

import type {TaskActionMenuType} from "@/model/app/store/modal/modalState";
import {useAppDispatch, useTypedSelector} from "@/store";
import {closeTaskActionMenu, selectTaskActionMenu} from "@/store/slice/modalSlice";
import React, {useCallback} from "react";
import type {TaskActionMenuProps} from "./taskActionMenuProps";
import TaskAssigneeMenu from "./taskAssigneeMenu/TaskAssigneeMenu";
import TaskBoardsMenu from "./taskBoardsMenu/TaskBoardsMenu";
import TaskCollaboratorsMenu from "./taskCollaboratorsMenu/TaskCollaboratorsMenu";
import TaskAssignedDateMenu from "./taskDateMenu/TaskAssignedDateMenu";
import TaskDueDateMenu from "./taskDateMenu/TaskDueDateMenu";
import TaskRemindersMenu from "./taskRemindersMenu/TaskRemindersMenu";
import TaskTopicMenu from "./taskTopicMenu/TaskTopicMenu";
import TaskWorkflowStatusMenu from "./taskWorkflowStatusMenu/TaskWorkflowStatusMenu";

const MENUS: Record<TaskActionMenuType, React.FC<TaskActionMenuProps>> = {
    workflowStatus: TaskWorkflowStatusMenu,
    topic: TaskTopicMenu,
    assignedDate: TaskAssignedDateMenu,
    dueDate: TaskDueDateMenu,
    assignee: TaskAssigneeMenu,
    collaborators: TaskCollaboratorsMenu,
    reminders: TaskRemindersMenu,
    boards: TaskBoardsMenu
};

const TaskActionMenu: React.FC = () => {
    const dispatch = useAppDispatch();
    const {visible, menuType, tasks, anchor} = useTypedSelector(selectTaskActionMenu) ?? {};

    const close = useCallback(() => {
        dispatch(closeTaskActionMenu());
    }, [dispatch]);

    if (!visible || !menuType || !tasks || !anchor) {
        return null;
    }

    const Menu = MENUS[menuType];
    return <Menu tasks={tasks} anchor={anchor} onClose={close}/>;
};

export default TaskActionMenu;

import DropdownMenuItem from "@/components/dropdownMenu/DropdownMenuItem";
import DropdownMenuPanel from "@/components/dropdownMenu/DropdownMenuPanel";
import DropdownMenuSeparator from "@/components/dropdownMenu/DropdownMenuSeparator";
import useTranslation from "@/locales/useTranslation";
import {useAppDispatch} from "@/store";
import {popNewReminderModal} from "@/store/slice/modalSlice";
import React from "react";
import {LuPlus} from "react-icons/lu";
import type {TaskActionMenuProps} from "../taskActionMenuProps";
import ReminderMenuRow from "./ReminderMenuRow";

const TaskRemindersMenu: React.FC<TaskActionMenuProps> = ({tasks: [task], anchor, onClose}) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const taskReminders = task.taskReminders ?? [];

    return (
        <DropdownMenuPanel label={t("taskReminderListModalTitle")} anchor={anchor} isWide={true} onClose={onClose}>
            {taskReminders.map((taskReminder) => (
                <ReminderMenuRow key={taskReminder.taskReminderId} task={task} taskReminder={taskReminder}/>
            ))}
            {taskReminders.length != 0 && <DropdownMenuSeparator/>}
            <DropdownMenuItem
                icon={<LuPlus/>}
                label={t("taskReminderListModalNewReminder")}
                onSelect={() => dispatch(popNewReminderModal({visible: true, task}))}
            />
        </DropdownMenuPanel>
    );
};

export default TaskRemindersMenu;

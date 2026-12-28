import useTranslation from "@/locales/useTranslation";
import React from "react";
import type {TaskActionMenuProps} from "../taskActionMenuProps";
import TaskDateMenu from "./TaskDateMenu";

const TaskDueDateMenu: React.FC<TaskActionMenuProps> = (props) => {
    const {t} = useTranslation();

    return (
        <TaskDateMenu
            {...props}
            label={t("changeTaskDateTitle_due")}
            dateOfTask={(task) => task.dueDate}
            taskHasPreciseDate={(task) => task.hasPreciseDueDate ?? false}
            datesOfTaskWithNewDate={(task, newDate, newDateIsPrecise) => ({
                dueDate: newDate,
                hasPreciseDueDate: newDateIsPrecise,
                assignedDate: task.assignedDate,
                hasPreciseAssignedDate: task.hasPreciseAssignedDate
            })}
        />
    );
};

export default TaskDueDateMenu;

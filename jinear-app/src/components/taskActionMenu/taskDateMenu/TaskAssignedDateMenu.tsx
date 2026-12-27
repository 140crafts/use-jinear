import useTranslation from "@/locales/useTranslation";
import React from "react";
import type {TaskActionMenuProps} from "../taskActionMenuProps";
import TaskDateMenu from "./TaskDateMenu";

const TaskAssignedDateMenu: React.FC<TaskActionMenuProps> = (props) => {
    const {t} = useTranslation();

    return (
        <TaskDateMenu
            {...props}
            label={t("changeTaskDateTitle_assigned")}
            dateOfTask={(task) => task.assignedDate}
            taskHasPreciseDate={(task) => task.hasPreciseAssignedDate ?? false}
            datesOfTaskWithNewDate={(task, newDate, newDateIsPrecise) => ({
                assignedDate: newDate,
                hasPreciseAssignedDate: newDateIsPrecise,
                dueDate: task.dueDate,
                hasPreciseDueDate: task.hasPreciseDueDate
            })}
        />
    );
};

export default TaskAssignedDateMenu;

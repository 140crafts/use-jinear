import useTranslation from "@/locales/useTranslation";
import React from "react";
import type {TaskActionMenuProps} from "../taskActionMenuProps";
import TaskDateMenu from "./TaskDateMenu";

const TaskDueDateMenu: React.FC<TaskActionMenuProps> = (props) => {
    const {t} = useTranslation();
    const {task} = props;

    return (
        <TaskDateMenu
            {...props}
            label={t("changeTaskDateTitle_due")}
            date={task.dueDate}
            hasPreciseDate={task.hasPreciseDueDate ?? false}
            datesOfTaskWithNewDate={(newDate, newDateIsPrecise) => ({
                dueDate: newDate,
                hasPreciseDueDate: newDateIsPrecise,
                assignedDate: task.assignedDate,
                hasPreciseAssignedDate: task.hasPreciseAssignedDate
            })}
        />
    );
};

export default TaskDueDateMenu;

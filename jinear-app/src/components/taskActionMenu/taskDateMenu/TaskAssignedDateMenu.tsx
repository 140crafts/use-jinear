import useTranslation from "@/locales/useTranslation";
import React from "react";
import type {TaskActionMenuProps} from "../taskActionMenuProps";
import TaskDateMenu from "./TaskDateMenu";

const TaskAssignedDateMenu: React.FC<TaskActionMenuProps> = (props) => {
    const {t} = useTranslation();
    const {task} = props;

    return (
        <TaskDateMenu
            {...props}
            label={t("changeTaskDateTitle_assigned")}
            date={task.assignedDate}
            hasPreciseDate={task.hasPreciseAssignedDate ?? false}
            datesOfTaskWithNewDate={(newDate, newDateIsPrecise) => ({
                assignedDate: newDate,
                hasPreciseAssignedDate: newDateIsPrecise,
                dueDate: task.dueDate,
                hasPreciseDueDate: task.hasPreciseDueDate
            })}
        />
    );
};

export default TaskAssignedDateMenu;

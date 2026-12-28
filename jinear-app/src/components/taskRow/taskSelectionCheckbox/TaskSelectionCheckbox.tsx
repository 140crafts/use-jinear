import {useTaskSelection} from "@/components/taskLists/taskSelection/TaskSelectionContext";
import useTranslation from "@/locales/useTranslation";
import type {TaskDto} from "@/model/be/jinear-core";
import cn from "classnames";
import React from "react";
import {LuSquare, LuSquareCheck} from "react-icons/lu";
import styles from "./TaskSelectionCheckbox.module.scss";

interface TaskSelectionCheckboxProps {
    task: TaskDto;
    isSelected: boolean;
    className?: string;
}

const TaskSelectionCheckbox: React.FC<TaskSelectionCheckboxProps> = ({task, isSelected, className}) => {
    const {t} = useTranslation();
    const taskSelection = useTaskSelection();
    const listHasSelectedTasks = taskSelection?.selectedTasks.length != 0;

    return (
        <button
            type="button"
            role="checkbox"
            aria-checked={isSelected}
            aria-label={t("taskSelectionSelectTask").replace("${title}", task.title)}
            className={cn(styles.checkbox, listHasSelectedTasks && styles.visibleWithoutHover, className)}
            onClick={() => taskSelection?.toggleSelected(task)}
        >
            {isSelected ? <LuSquareCheck size={16}/> : <LuSquare size={16}/>}
        </button>
    );
};

export default TaskSelectionCheckbox;

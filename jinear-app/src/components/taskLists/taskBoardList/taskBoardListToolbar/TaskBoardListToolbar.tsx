import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import Line from "@/components/line/Line";
import type {ProjectDto} from "@/be/jinear-core";
import useTranslation from "@/locals/useTranslation";
import type {
    TaskBoardQuickFilter,
    TaskBoardViewType
} from "@/components/taskLists/taskBoardList/useTaskBoardDisplayState";
import cn from "classnames";
import React from "react";
import {IoList, IoStatsChart} from "react-icons/io5";
import {LuSquarePlus} from "react-icons/lu";
import TaskBoardQuickFilterBar from "./taskBoardQuickFilterBar/TaskBoardQuickFilterBar";
import styles from "./TaskBoardListToolbar.module.css";

interface TaskBoardListToolbarProps {
    project: ProjectDto;
    viewType: TaskBoardViewType;
    onViewTypeChange: (nextViewType: TaskBoardViewType) => void;
    filter: TaskBoardQuickFilter;
    onFilterChange: (nextFilter: TaskBoardQuickFilter) => void;
    onNewBoardClick?: () => void;
}

const TaskBoardListToolbar: React.FC<TaskBoardListToolbarProps> = ({
                                                                       project,
                                                                       viewType,
                                                                       onViewTypeChange,
                                                                       filter,
                                                                       onFilterChange,
                                                                       onNewBoardClick
                                                                   }) => {
    const {t} = useTranslation();

    const variantOf = (buttonViewType: TaskBoardViewType) =>
        buttonViewType == viewType ? ButtonVariants.filled2 : ButtonVariants.filled;

    return (
        <div className={styles.container}>
            <div className={styles.topRow}>
                {onNewBoardClick &&
                    <Button
                        variant={ButtonVariants.filled}
                        heightVariant={ButtonHeight.short}
                        className={styles.newBoardButton}
                        onClick={onNewBoardClick}
                    >
                        <LuSquarePlus className={"icon"}/>
                        {t("taskBoardsListEmptyButton")}
                    </Button>}
                <div className={styles.viewTypeSwitch}>
                    <Button
                        variant={variantOf("list")}
                        heightVariant={ButtonHeight.short}
                        className={styles.viewTypeButton}
                        aria-pressed={viewType == "list"}
                        onClick={() => onViewTypeChange("list")}
                    >
                        <IoList className={"icon"}/>
                        {t("taskListTitleAndViewTypeListLabel")}
                    </Button>
                    <Button
                        variant={variantOf("column")}
                        heightVariant={ButtonHeight.short}
                        className={styles.viewTypeButton}
                        aria-pressed={viewType == "column"}
                        onClick={() => onViewTypeChange("column")}
                    >
                        <IoStatsChart className={cn("icon", styles.statusColumnsIcon)}/>
                        {t("taskListTitleAndViewTypeStatusColumnsLabel")}
                    </Button>
                </div>
            </div>
            <TaskBoardQuickFilterBar project={project} filter={filter} onFilterChange={onFilterChange}/>
            <Line/>
        </div>
    );
};

export default TaskBoardListToolbar;
